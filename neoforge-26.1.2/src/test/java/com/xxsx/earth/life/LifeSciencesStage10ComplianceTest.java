package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Enforces Earth Series §7.1–§7.5 release purity, GUI, JEI, BadMat, lang, and obtainability gates for v0.4.0.
 */
class LifeSciencesStage10ComplianceTest {

    @Test
    void versionSyncedTo024() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        String toml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("version = '0.4.2'"), "build.gradle must be 0.4.0");
        assertTrue(toml.contains("version=\"0.4.2\""), "neoforge.mods.toml must be 0.4.0");
    }

    @Test
    void section71GuiPngAndIpnGuard() throws IOException {
        Path png = Path.of("src/main/resources/assets/earth_life_sciences/textures/gui/life_machine_gui.png");
        assertTrue(Files.isRegularFile(png), "life_machine_gui.png must exist");
        byte[] bytes = Files.readAllBytes(png);
        assertTrue(bytes.length > 24);
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals((byte) 'P', bytes[1]);
        int w = ByteBuffer.wrap(bytes, 16, 4).getInt();
        int h = ByteBuffer.wrap(bytes, 20, 4).getInt();
        assertEquals(256, w);
        assertEquals(256, h);

        String clientSrc = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/life/client/EarthLifeSciencesClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(clientSrc.contains("@IPNPlayerSideOnly"), "LifeMachineScreen must carry @IPNPlayerSideOnly");
        assertTrue(clientSrc.contains("RenderPipelines.GUI_TEXTURED"), "Screen must render PNG via GUI_TEXTURED");
        assertFalse(clientSrc.contains("g.fill("), "Screen must not use flat g.fill placeholders");
        assertFalse(clientSrc.contains("NoopRenderer"), "Zero NoopRenderer allowed");
    }

    @Test
    void section73ZeroBadMatRecipes() throws IOException {
        List<String> forbidden = List.of(
                "minecraft:redstone", "minecraft:diamond", "minecraft:netherite",
                "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:nether_star", "minecraft:ender_pearl"
        );
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_life_sciences/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                for (String bad : forbidden) {
                    assertFalse(txt.contains(bad), "Forbidden shortcut " + bad + " found in " + p.getFileName());
                }
            }
        }
    }

    @Test
    void section74LangNoDuplicateBlockItemKeysAndJeiKeysPresent() throws IOException {
        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/assets/earth_life_sciences/lang/" + lang + ".json"),
                            StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : obj.keySet()) {
                if (key.startsWith("item.earth_life_sciences.")) {
                    String blockKey = "block." + key.substring("item.".length());
                    assertFalse(obj.has(blockKey), "[LANG-DUP-NAME] duplicate key in " + lang + ": " + key);
                }
            }
            assertTrue(obj.has("jei.earth_life_sciences.category.lab"));
            assertTrue(obj.has("jei.earth_life_sciences.info.microbiology"));
            assertTrue(obj.has("jei.earth_life_sciences.info.genetics"));
            assertTrue(obj.has("jei.earth_life_sciences.info.clinical"));
        }
    }

    @Test
    void section75ZeroUnobtainableShellItemsInPackage() throws IOException {
        Set<String> obtainable = new HashSet<>();
        // 1. Crafting recipes (both vanilla shaped/shapeless and earth_lore:gated inner recipes)
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_life_sciences/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject inner = obj.has("recipe") && obj.get("recipe").isJsonObject()
                        ? obj.getAsJsonObject("recipe") : obj;
                if (inner.has("result") && inner.get("result").isJsonObject()) {
                    JsonElement idEl = inner.getAsJsonObject("result").get("id");
                    if (idEl != null) obtainable.add(idEl.getAsString());
                }
            }
        }
        // 2. Machine lab catalog outputs
        for (LifeLabRecipeCatalog.LabRecipe r : LifeLabRecipeCatalog.all()) {
            obtainable.add(r.outputId());
        }
        // 3. Villager trades
        try (Stream<Path> s = Files.walk(Path.of("src/main/resources/data/earth_life_sciences/villager_trade"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                int idx = 0;
                while ((idx = txt.indexOf("earth_life_sciences:", idx)) != -1) {
                    int end = txt.indexOf('"', idx);
                    if (end > idx) obtainable.add(txt.substring(idx, end));
                    idx = end > idx ? end : idx + 20;
                }
            }
        }
        // 4. Field collection items produced by LifeItems/LifeEvents gameplay (dried_specimen, tissue_sample, microbe_sample)
        obtainable.add("earth_life_sciences:dried_specimen");
        obtainable.add("earth_life_sciences:tissue_sample");
        obtainable.add("earth_life_sciences:microbe_sample");

        // Verify EVERY item packaged in assets/earth_life_sciences/items/ is genuinely obtainable
        List<String> packagedItems;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/assets/earth_life_sciences/items"))) {
            packagedItems = s.filter(f -> f.toString().endsWith(".json"))
                    .map(p -> p.getFileName().toString().replace(".json", ""))
                    .sorted()
                    .toList();
        }
        assertEquals(43, packagedItems.size(), "Expected 12 blocks + 31 playable items = 43 packaged items");
        for (String iid : packagedItems) {
            String full = "earth_life_sciences:" + iid;
            assertTrue(obtainable.contains(full), "Unobtainable Creative-only shell item packaged: " + full);
        }
        assertEquals(12, LifeLabRecipeCatalog.all().size(), "Expected 12 real lab recipes in JEI catalog");
    }
}
