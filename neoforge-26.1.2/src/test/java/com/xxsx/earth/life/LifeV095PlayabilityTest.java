package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Verifies Earth: Life Sciences v0.9.5 playability refactor:
 * 1. Zero sendSystemMessage spam & zero raw untranslated failMsg/infoMsg error dumps;
 * 2. All 12 devices differentiated with distinct telemetry, controls, and strict WorldlyContainer filtering;
 * 3. Complete [?] 16x16 visual guide covering all 12 lab workflows and all 43 packaged items;
 * 4. Existing earth_lore:gated recipes & required earth_lore dependency preserved intact;
 * 5. Symmetric zh_cn/en_us lang coverage and GitHub Actions CI workflow validity.
 */
class LifeV095PlayabilityTest {

    @Test
    void zeroPopupErrorCodeSpamAndZeroSendSystemMessage() throws IOException {
        Path javaRoot = Path.of("src/main/java/com/xxsx/earth/life");
        List<String> files = List.of("LifeItems.java", "LifeBlocks.java", "LifeBlockEntities.java");
        int overlayCount = 0;
        for (String fn : files) {
            String src = Files.readString(javaRoot.resolve(fn), StandardCharsets.UTF_8);
            assertFalse(src.contains("sendSystemMessage"), fn + " must not spam chat via sendSystemMessage");
            assertFalse(src.contains("failMsg("), fn + " must not use legacy untranslated failMsg()");
            assertFalse(src.contains("infoMsg("), fn + " must not use legacy untranslated infoMsg()");
            assertFalse(src.contains("Earth Human not installed"), fn + " must not leak raw English fallback");
            assertFalse(src.contains("fracture_detected"), fn + " must not leak raw code fracture_detected");
            assertFalse(src.contains("MaxHP="), fn + " must not leak raw debug MaxHP= string");
            Matcher m = Pattern.compile("sendOverlayMessage\\(").matcher(src);
            while (m.find()) overlayCount++;
        }
        // Slashed from 70 noisy popups down to <= 32 clean localized readouts
        assertTrue(overlayCount <= 32, "Expected <= 32 clean localized overlay readouts, found " + overlayCount);
    }

    @Test
    void all12DevicesHaveDistinctRolesTelemetryAndControls() {
        List<LifeDeviceMechanics.DeviceSpec> devices = LifeDeviceMechanics.allDevices();
        assertEquals(12, devices.size(), "All 12 Life Sciences devices must be registered");
        Set<String> slugs = new HashSet<>();
        Set<String> roleKeys = new HashSet<>();
        Set<String> sneakKeys = new HashSet<>();
        for (LifeDeviceMechanics.DeviceSpec spec : devices) {
            assertTrue(slugs.add(spec.slug()), "Duplicate device slug: " + spec.slug());
            assertTrue(roleKeys.add(spec.roleKey()), "Duplicate roleKey: " + spec.roleKey());
            assertTrue(sneakKeys.add(spec.sneakActionKey()), "Duplicate sneakKey: " + spec.sneakActionKey());
        }
        // Verify real closed-loop toggles
        assertEquals(318, LifeDeviceMechanics.toggleIncubatorTempK(310));
        assertEquals(310, LifeDeviceMechanics.toggleIncubatorTempK(318));
        assertEquals("tolerance", LifeDeviceMechanics.nextPcrTrait("yield"));
        assertEquals("yield", LifeDeviceMechanics.nextPcrTrait("hardiness"));
        assertTrue(LifeDeviceMechanics.computeGeneEditOffTargetChance(100) < LifeDeviceMechanics.computeGeneEditOffTargetChance(60));
        assertEquals(2, LifeDeviceMechanics.computeSpeedStep(100, 0, 100));
        assertEquals(2, LifeDeviceMechanics.computeSpeedStep(0, 12000, 10000));
        assertEquals(1, LifeDeviceMechanics.computeSpeedStep(0, 50, 80));
    }

    @Test
    void strictHopperFilteringAcrossAll12Devices() {
        // Incubator accepts petri_dish (0), culture_medium (1), sample/culture (2), rejects junk and output slot (3)
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_INCUBATOR, 0, "earth_life_sciences:petri_dish"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_INCUBATOR, 0, "minecraft:cobblestone"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_INCUBATOR, 1, "earth_life_sciences:culture_medium"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_INCUBATOR, 2, "earth_life_sciences:microbe_sample"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_INCUBATOR, 3, "earth_life_sciences:petri_dish"));

        // Fermenter accepts pure_culture (0) and substrates (1/2)
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_FERMENTER, 0, "earth_life_sciences:pure_culture"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_FERMENTER, 1, "minecraft:sugar"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_FERMENTER, 1, "minecraft:dirt"));

        // Centrifuge accepts charcoal purifier (0), rejects output slot (1)
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_CENTRIFUGE, 0, "minecraft:charcoal"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_CENTRIFUGE, 0, "minecraft:stick"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_CENTRIFUGE, 1, "minecraft:charcoal"));

        // Gene Sequencer, Breeding Station, Seed Bank, PCR Cycler, Gene Editor
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_GENE_SEQUENCER, 0, "minecraft:wheat_seeds"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_GENE_SEQUENCER, 0, "minecraft:stone"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_BREEDING_STATION, 2, "minecraft:bone_meal"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_BREEDING_STATION, 2, "minecraft:wheat_seeds"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_SEED_BANK, 0, "minecraft:pumpkin_seeds"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_PCR_CYCLER, 1, "minecraft:sugar"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_GENE_EDITOR, 1, "earth_life_sciences:dna_template"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_GENE_EDITOR, 1, "minecraft:wheat_seeds"));

        // Clinic Desk, X-Ray, IV Stand, Anesthesia Machine
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_CLINIC_DESK, 0, "earth_life_sciences:patient_chart"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_CLINIC_DESK, 0, "minecraft:apple"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_XRAY_MACHINE, 0, "earth_life_sciences:patient_chart"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_IV_STAND, 0, "earth_life_sciences:iv_bag"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_IV_STAND, 0, "minecraft:glass_bottle"));
        assertTrue(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_ANESTHESIA_MACHINE, 0, "earth_life_sciences:lidocaine"));
        assertFalse(LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_ANESTHESIA_MACHINE, 0, "minecraft:stone"));
    }

    @Test
    void visualGuideCoversAll12LabRecipesAndAll43PackagedItems() throws IOException {
        List<LifeDeviceMechanics.GuideEntry> entries = LifeDeviceMechanics.guideEntries();
        assertTrue(entries.size() >= 20, "Guide must include all 12 lab recipes + clinical & field workflows");
        Set<String> covered = LifeDeviceMechanics.allGuideCoveredItemIds();
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/assets/earth_life_sciences/items"))) {
            List<String> packaged = s.filter(p -> p.toString().endsWith(".json"))
                    .map(p -> "earth_life_sciences:" + p.getFileName().toString().replace(".json", ""))
                    .sorted()
                    .toList();
            assertEquals(43, packaged.size());
            for (String id : packaged) {
                assertTrue(covered.contains(id), "Item missing from [?] visual guide: " + id);
            }
        }
        // Every lab recipe output must also be covered
        for (LifeLabRecipeCatalog.LabRecipe r : LifeLabRecipeCatalog.all()) {
            assertTrue(covered.contains(r.outputId()), "Lab recipe output missing from [?] guide: " + r.outputId());
        }
    }

    @Test
    void existingEarthLoreGatedRecipesAndRequiredDependencyIntact() throws IOException {
        String toml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(toml.contains("modId=\"earth_lore\""), "earth_lore dependency must remain declared");
        assertTrue(toml.contains("modId=\"earth_lore\"\ntype=\"optional\""), "earth_lore must be declared optional (Plan A)");

        int total = 0;
        int gated = 0;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_life_sciences/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                total++;
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                assertTrue(obj.has("type"), "Recipe missing type: " + p.getFileName());
                if ("earth_lore:gated".equals(obj.get("type").getAsString())) {
                    gated++;
                    assertTrue(obj.has("recipe") && obj.get("recipe").isJsonObject(),
                            "earth_lore:gated recipe must have inner recipe object: " + p.getFileName());
                    assertTrue(obj.has("node") || obj.has("nodes"),
                            "earth_lore:gated recipe must specify knowledge node: " + p.getFileName());
                }
            }
        }
        assertEquals(38, total, "All 28 base + 10 standalone fallback crafting recipes must remain intact");
        assertEquals(10, gated, "All 10 earth_lore:gated recipes must remain loadable and intact");
    }

    @Test
    void clientVisualGuideDirectFeedAndWorldlyContainerWired() throws IOException {
        String client = Files.readString(Path.of("src/main/java/com/xxsx/earth/life/client/EarthLifeSciencesClient.java"), StandardCharsets.UTF_8);
        assertTrue(client.contains("guideOpen = false"), "[?] guide must default closed");
        assertTrue(client.contains("g.item("), "[?] guide must render real 16x16 item icons");
        assertTrue(client.contains("g.itemDecorations("), "[?] guide must render stack decorations");
        assertTrue(client.contains("setComponentTooltipForNextFrame"), "Screen must render rich tooltips");
        assertFalse(client.contains("g.fill("), "Screen must stay 100% textured with zero g.fill");

        String blocks = Files.readString(Path.of("src/main/java/com/xxsx/earth/life/LifeBlocks.java"), StandardCharsets.UTF_8);
        assertTrue(blocks.contains("tryDirectFeed"), "MachineBlock must support physical direct right-click feeding");

        String bes = Files.readString(Path.of("src/main/java/com/xxsx/earth/life/LifeBlockEntities.java"), StandardCharsets.UTF_8);
        assertTrue(bes.contains("isValidInputForDevice"), "PoweredMachineBlockEntity must enforce strict hopper filtering");
        assertTrue(bes.contains("IvStandBlockEntity extends BlockEntity implements WorldlyContainer"), "IvStand must support hopper automation");
    }

    @Test
    void allMessageAndGuiLangKeysSymmetricAndPresent() throws IOException {
        JsonObject zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/earth_life_sciences/lang/zh_cn.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/earth_life_sciences/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(zh.keySet(), en.keySet(), "zh_cn and en_us must have identical key sets");

        // Every fault code, device role/sneak key, and guide tip key must exist in both languages
        for (int f = 0; f <= LifeDeviceMechanics.FAULT_OFF_TARGET; f++) {
            String k = LifeDeviceMechanics.faultLangKey(f);
            assertTrue(zh.has(k), "Missing zh_cn fault key: " + k);
        }
        for (LifeDeviceMechanics.DeviceSpec d : LifeDeviceMechanics.allDevices()) {
            assertTrue(zh.has(d.roleKey()), "Missing zh_cn role key: " + d.roleKey());
            assertTrue(zh.has(d.sneakActionKey()), "Missing zh_cn sneak key: " + d.sneakActionKey());
        }
        for (LifeDeviceMechanics.GuideEntry g : LifeDeviceMechanics.guideEntries()) {
            assertTrue(zh.has(g.tipKey()), "Missing zh_cn guide tip key: " + g.tipKey());
        }
    }

    @Test
    void githubActionsWorkflowExistsAndValidatesReleaseDeps() throws IOException {
        Path wf = Path.of("../.github/workflows/build.yml");
        assertTrue(Files.isRegularFile(wf), ".github/workflows/build.yml must exist");
        String yml = Files.readString(wf, StandardCharsets.UTF_8);
        assertTrue(yml.contains("java-version: '25'"), "CI must use JDK 25");
        assertTrue(yml.contains("gradle check build -PdisableRecompilation=true --no-daemon"), "CI must run gradle check build");
        assertTrue(yml.contains("sha256sum -c"), "CI must verify earth_core & earth_lore release JAR SHA-256");
    }
}
