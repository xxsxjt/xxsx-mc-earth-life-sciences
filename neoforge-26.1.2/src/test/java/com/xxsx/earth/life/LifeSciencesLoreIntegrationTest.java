package com.xxsx.earth.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xxsx.earth.lore.api.Grade;
import com.xxsx.earth.lore.core.Gate;
import com.xxsx.earth.lore.core.GraphValidator;
import com.xxsx.earth.lore.core.NodeDef;
import com.xxsx.earth.lore.core.Prereq;
import com.xxsx.earth.lore.core.Reachability;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Enumeration;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LifeSciencesLoreIntegrationTest {
    private static final Set<String> DISCIPLINES = Set.of(
            "earth_lore:geo", "earth_lore:che", "earth_lore:mat",
            "earth_lore:eng", "earth_lore:agr", "earth_lore:med",
            "earth_lore:bio", "earth_lore:phy", "earth_lore:cmp", "earth_lore:som"
    );
    private static final GraphValidator.DependencyRule DEPS = (owner, other) ->
            owner.equals(other) || "earth_lore".equals(other)
                    || ("earth_life_sciences".equals(owner) && "earth_core".equals(other));

    @Test
    void allThirtyEightLifeScienceNodesAndEomNodesValidateAndAreReachableWithoutPhysicalSciences() throws IOException {
        List<NodeDef> lifeNodes = loadNodes(
                Path.of("src/main/resources/data/earth_life_sciences/earth_lore/knowledge_node"),
                "earth_life_sciences"
        );
        assertEquals(38, lifeNodes.size(), "Expected 17 BIO + 21 MED = 38 nodes");

        Path coreNodesDir = resolveSibling("xxsx-mc-earth-core", "earth_core", "earth_core");
        List<NodeDef> eomNodes = Files.isDirectory(coreNodesDir)
                ? loadNodes(coreNodesDir, "earth_core")
                : loadNodesFromJar(Path.of("libs/earth-core-neoforge-26.1.2-beta.jar"), "earth_core");
        List<NodeDef> combined = new ArrayList<>();
        combined.addAll(eomNodes);
        combined.addAll(lifeNodes);

        GraphValidator.Result validated = GraphValidator.validate(combined, DISCIPLINES, DEPS);
        assertTrue(validated.rejected().isEmpty(), () -> "Rejected nodes: " + validated.rejected());
        assertEquals(combined.size(), validated.accepted().size());

        Reachability.Report reach = Reachability.compute(validated.accepted());
        assertTrue(reach.unreachable().isEmpty(), () -> "Unreachable nodes: " + reach.unreachable());
        assertEquals(combined.size(), reach.learnable().size());
        assertTrue(reach.altUsed() >= 3, "K-BIO-13, K-MED-30, K-MED-32 should use self-taught fallbacks without earth_physical_sciences");
    }

    @Test
    void microscopeCultureFermenterCentrifugeBreedingGeneEditAndSurgeryMatchSpec() {
        // earth_life_microscope_readout
        assertEquals("has_microbe", LifeScienceMath.formatMicroscopeReadout("penicillium", 0.85D, false));
        assertEquals("penicillium:0.85", LifeScienceMath.formatMicroscopeReadout("penicillium", 0.85D, true));

        // earth_life_culture_pure: sterile dish (+0.10) + fine medium (+0.10) + 0.05 = 0.80 >= 0.80
        double pureVal = LifeScienceMath.computeCulturePurity(true, Grade.FINE, 0.05D);
        assertTrue(pureVal >= 0.80D);
        assertTrue(LifeScienceMath.isCulturePure(pureVal));

        // earth_life_culture_contaminated: unsterile dish + crude medium + 0.02 = 0.57 < 0.80
        double contamVal = LifeScienceMath.computeCulturePurity(false, Grade.CRUDE, 0.02D);
        assertFalse(LifeScienceMath.isCulturePure(contamVal));

        // Subculture exhaustion at generation 32
        assertEquals("strain_exhausted", LifeScienceMath.computeSubculture(0.90D, 32, true).fault());

        // earth_life_fermenter_penicillin & earth_life_soft_cap_penicillin
        LifeScienceMath.FermentBatchResult pureBatch = LifeScienceMath.computeFermentBatch(0.85D);
        assertEquals(4000, pureBatch.brothMb());
        assertFalse(pureBatch.contaminated());
        LifeScienceMath.FermentBatchResult impureBatch = LifeScienceMath.computeFermentBatch(0.65D);
        assertEquals(1200, impureBatch.brothMb());
        assertTrue(impureBatch.contaminated());

        double drugPurity = LifeScienceMath.computeCentrifugeDrugPurity(0.90D, true);
        assertTrue(drugPurity >= 0.83D);
        assertEquals(Grade.COMMON, LifeScienceMath.resolveCentrifugeDrugGrade(0.90D, false, false));
        assertEquals(Grade.FINE, LifeScienceMath.resolveCentrifugeDrugGrade(0.90D, true, false));

        // earth_life_breeding_cross
        LifeComponents.GenotypeComponent parentA = new LifeComponents.GenotypeComponent(true, 4, 6, 8, 2, 10, 1);
        LifeComponents.GenotypeComponent parentB = new LifeComponents.GenotypeComponent(true, 8, 2, 4, 6, 10, 2);
        LifeComponents.GenotypeComponent child = LifeScienceMath.crossGenotypes(
                parentA, parentB, new int[]{0, 1, 2, 2, 0}, 0.01D, 4, 1);
        assertEquals(4, child.yield());
        assertEquals(2, child.tolerance());
        assertEquals(6, child.potency());
        assertEquals(4, child.growth());
        assertEquals(10, child.hardiness(), "Mutation at 10 + 1 must clamp to 10");
        assertEquals(3, child.generation());

        // Gene edit with off-target
        LifeScienceMath.GeneEditResult edited = LifeScienceMath.applyGeneEdit(parentA, "yield", 9, 0.02D, 1);
        assertEquals(9, edited.genotype().yield());
        assertEquals(5, edited.genotype().tolerance(), "Off-target should reduce trait 1 by 1");
        assertTrue(edited.offTarget());
        assertEquals("off_target", edited.fault());

        // earth_life_surgery_sterile & earth_life_surgery_unsterile
        assertEquals("lore_locked", LifeScienceMath.evaluateSurgery(false, false, true, true, true, true, "torso").failCode());
        assertEquals("self_surgery", LifeScienceMath.evaluateSurgery(true, true, true, true, true, true, "torso").failCode());
        LifeScienceMath.SurgeryOutcome sterileSurg = LifeScienceMath.evaluateSurgery(true, false, true, true, true, true, "torso");
        assertTrue(sterileSurg.success());
        assertFalse(sterileSurg.infected());
        LifeScienceMath.SurgeryOutcome unsterileSurg = LifeScienceMath.evaluateSurgery(true, false, true, true, true, false, "torso");
        assertTrue(unsterileSurg.success());
        assertTrue(unsterileSurg.infected());
    }

    private static Path resolveSibling(String repoDir, String legacyDir, String modId) {
        Path repoPath = Path.of("../../" + repoDir + "/neoforge-26.1.2/src/main/resources/data/" + modId + "/earth_lore/knowledge_node");
        if (Files.isDirectory(repoPath)) return repoPath;
        return Path.of("../../" + legacyDir + "/neoforge-26.1.2/src/main/resources/data/" + modId + "/earth_lore/knowledge_node");
    }

    private static List<NodeDef> loadNodes(Path root, String ownerNamespace) throws IOException {
        List<NodeDef> list = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String rel = root.relativize(file).toString().replace('\\', '/').replaceAll("\\.json$", "");
                String id = ownerNamespace + ":" + rel;
                JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                String discipline = obj.get("discipline").getAsString();
                int tier = obj.get("tier").getAsInt();
                Gate gate = Gate.parse(obj.get("gate").getAsString()).orElseThrow();
                List<Prereq> requires = new ArrayList<>();
                if (obj.has("requires") && obj.get("requires").isJsonArray()) {
                    for (JsonElement reqEl : obj.getAsJsonArray("requires")) {
                        if (reqEl.isJsonPrimitive()) {
                            requires.add(new Prereq.All(reqEl.getAsString()));
                        } else if (reqEl.isJsonObject()) {
                            JsonObject reqObj = reqEl.getAsJsonObject();
                            if (reqObj.has("all")) {
                                requires.add(new Prereq.All(reqObj.get("all").getAsString()));
                            } else if (reqObj.has("any")) {
                                List<String> members = new ArrayList<>();
                                JsonArray arr = reqObj.getAsJsonArray("any");
                                arr.forEach(m -> members.add(m.getAsString()));
                                requires.add(new Prereq.Any(members));
                            }
                        }
                    }
                }
                List<String> unlockKeys = new ArrayList<>();
                if (obj.has("unlocks") && obj.get("unlocks").isJsonArray()) {
                    for (JsonElement uEl : obj.getAsJsonArray("unlocks")) {
                        if (uEl.isJsonPrimitive()) {
                            unlockKeys.add(uEl.getAsString());
                        } else if (uEl.isJsonObject()) {
                            JsonObject uObj = uEl.getAsJsonObject();
                            Map.Entry<String, JsonElement> entry = uObj.entrySet().iterator().next();
                            String kind = entry.getKey();
                            String val = entry.getValue().getAsString();
                            unlockKeys.add("capstone".equals(kind) ? ("capstone:" + val + "@" + ownerNamespace) : (kind + ":" + val));
                        }
                    }
                }
                list.add(new NodeDef(id, discipline, tier, gate, requires, unlockKeys, false));
            }
        }
        return list;
    }

    private static List<NodeDef> loadNodesFromJar(Path jarPath, String ownerNamespace) throws IOException {
        List<NodeDef> list = new ArrayList<>();
        String prefix = "data/" + ownerNamespace + "/earth_lore/knowledge_node/";
        try (ZipFile zip = new ZipFile(jarPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!entry.isDirectory() && name.startsWith(prefix) && name.endsWith(".json")) {
                    String rel = name.substring(prefix.length(), name.length() - 5);
                    String id = ownerNamespace + ":" + rel;
                    String content = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
                    list.add(parseNodeJson(id, ownerNamespace, content));
                }
            }
        }
        return list;
    }

    private static NodeDef parseNodeJson(String id, String ownerNamespace, String content) {
        JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
        String discipline = obj.get("discipline").getAsString();
        int tier = obj.get("tier").getAsInt();
        Gate gate = Gate.parse(obj.get("gate").getAsString()).orElseThrow();
        List<Prereq> requires = new ArrayList<>();
        if (obj.has("requires") && obj.get("requires").isJsonArray()) {
            for (JsonElement reqEl : obj.getAsJsonArray("requires")) {
                if (reqEl.isJsonPrimitive()) {
                    requires.add(new Prereq.All(reqEl.getAsString()));
                } else if (reqEl.isJsonObject()) {
                    JsonObject reqObj = reqEl.getAsJsonObject();
                    if (reqObj.has("all")) {
                        requires.add(new Prereq.All(reqObj.get("all").getAsString()));
                    } else if (reqObj.has("any")) {
                        List<String> members = new ArrayList<>();
                        reqObj.getAsJsonArray("any").forEach(m -> members.add(m.getAsString()));
                        requires.add(new Prereq.Any(members));
                    }
                }
            }
        }
        List<String> unlockKeys = new ArrayList<>();
        if (obj.has("unlocks") && obj.get("unlocks").isJsonArray()) {
            for (JsonElement uEl : obj.getAsJsonArray("unlocks")) {
                if (uEl.isJsonPrimitive()) {
                    unlockKeys.add(uEl.getAsString());
                } else if (uEl.isJsonObject()) {
                    JsonObject uObj = uEl.getAsJsonObject();
                    Map.Entry<String, JsonElement> e = uObj.entrySet().iterator().next();
                    String kind = e.getKey();
                    String val = e.getValue().getAsString();
                    unlockKeys.add("capstone".equals(kind) ? ("capstone:" + val + "@" + ownerNamespace) : (kind + ":" + val));
                }
            }
        }
        return new NodeDef(id, discipline, tier, gate, requires, unlockKeys, false);
    }
}
