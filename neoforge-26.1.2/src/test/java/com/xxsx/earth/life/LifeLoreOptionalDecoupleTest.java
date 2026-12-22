package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Verifies Plan A (earth_lore optional decoupling) for earth_life_sciences v0.9.7:
 * 1) neoforge.mods.toml declares earth_lore optional & earth_core required
 * 2) ONLY compat/LifeLoreCompat.java imports com.xxsx.earth.lore.*
 * 3) All 10 earth_lore:gated recipes declare neoforge:mod_loaded + matching *_standalone.json fallback recipes
 * 4) Safe standalone degradation when earth_lore is absent
 */
class LifeLoreOptionalDecoupleTest {

    private static final List<String> GATED_RECIPES = List.of(
            "anesthesia_machine",
            "blood_test_kit",
            "breeding_station",
            "diagnostic_kit",
            "ecology_survey_kit",
            "gene_editor",
            "gene_sequencer",
            "pcr_cycler",
            "seed_bank",
            "surgical_kit"
    );

    @AfterEach
    void resetOverride() {
        LifeLoreIntegration.setTestLoreLoadedOverride(null);
    }

    @Test
    void modsTomlDeclaresEarthLoreOptionalAndCoreRequired() throws IOException {
        String toml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(toml.contains("version=\"0.9.7\""));
        assertTrue(toml.contains("modId=\"earth_lore\"\ntype=\"optional\""));
        assertTrue(toml.contains("modId=\"earth_core\"\ntype=\"required\""));
    }

    @Test
    void onlyIsolatedCompatClassImportsEarthLore() throws IOException {
        Path srcRoot = Path.of("src/main/java/com/xxsx/earth/life");
        List<String> importers;
        try (Stream<Path> s = Files.walk(srcRoot)) {
            importers = s.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> {
                        try {
                            String txt = Files.readString(p, StandardCharsets.UTF_8);
                            return txt.lines().anyMatch(l -> l.trim().startsWith("import com.xxsx.earth.lore."))
                                    || txt.contains("com.xxsx.earth.lore.api.");
                        } catch (IOException e) {
                            return false;
                        }
                    })
                    .map(p -> srcRoot.relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
        assertEquals(List.of("compat/LifeLoreCompat.java"), importers,
                "All com.xxsx.earth.lore.* references must be isolated strictly in compat/LifeLoreCompat.java");
    }

    @Test
    void dualTrackConditionsPresentOnAll10GatedAndStandaloneFallbackRecipes() throws IOException {
        Path recDir = Path.of("src/main/resources/data/earth_life_sciences/recipe");
        for (String name : GATED_RECIPES) {
            JsonObject gated = JsonParser.parseString(
                    Files.readString(recDir.resolve(name + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("earth_lore:gated", gated.get("type").getAsString());
            JsonArray gConds = gated.getAsJsonArray("neoforge:conditions");
            assertNotNull(gConds, name + ".json must declare neoforge:conditions");
            assertEquals("neoforge:mod_loaded", gConds.get(0).getAsJsonObject().get("type").getAsString());
            assertEquals("earth_lore", gConds.get(0).getAsJsonObject().get("modid").getAsString());

            Path fallbackPath = recDir.resolve(name + "_standalone.json");
            assertTrue(Files.exists(fallbackPath), "Missing standalone fallback recipe: " + fallbackPath.getFileName());
            JsonObject fallback = JsonParser.parseString(
                    Files.readString(fallbackPath, StandardCharsets.UTF_8)).getAsJsonObject();
            assertNotEquals("earth_lore:gated", fallback.get("type").getAsString());
            JsonArray fConds = fallback.getAsJsonArray("neoforge:conditions");
            assertNotNull(fConds);
            JsonObject notCond = fConds.get(0).getAsJsonObject();
            assertEquals("neoforge:not", notCond.get("type").getAsString());
            assertEquals("earth_lore", notCond.getAsJsonObject("value").get("modid").getAsString());
        }
    }

    @Test
    void gracefulDegradationWhenEarthLoreAbsent() {
        LifeLoreIntegration.setTestLoreLoadedOverride(false);
        assertFalse(LifeLoreIntegration.isLoreLoaded());
        assertTrue(LifeLoreIntegration.knows((UUID) null, LifeLoreIntegration.NODE_ANTIBIOTICS));
        assertTrue(LifeLoreIntegration.knows(UUID.randomUUID(), LifeLoreIntegration.NODE_GENETIC_ENGINEERING));
        assertTrue(LifeLoreIntegration.ownerKnows(null, LifeLoreIntegration.NODE_ANESTHESIOLOGY));
        assertFalse(LifeLoreIntegration.isMachineLocked(null, null));
        assertEquals(LifeGrade.FINE, LifeScienceMath.resolveCentrifugeDrugGrade(0.90D, true, false));
        assertEquals(LifeGrade.COMMON, LifeGrade.COMMON.min(LifeGrade.HEIRLOOM));
    }
}
