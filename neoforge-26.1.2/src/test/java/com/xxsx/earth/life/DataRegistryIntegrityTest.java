package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Regression test preventing Issue #1: ensures no recipe or earth_lore knowledge node
 * references non-existent earth_core items or leaves shapeless recipes empty.
 */
class DataRegistryIntegrityTest {
    private static final String MODID = "earth_life_sciences";
    private static final Set<String> EARTH_CORE_REAL_ITEMS = Set.of(
            "earth_core:anthracite_coal_seam", "earth_core:anthracite_deepslate_halo",
            "earth_core:auriferous_quartz_calcite_halo", "earth_core:auriferous_quartz_vein",
            "earth_core:bauxite_laterite_deposit", "earth_core:bituminous_coal_seam",
            "earth_core:bituminous_sandstone_halo", "earth_core:borate_deposit",
            "earth_core:cassiterite_placer_deposit", "earth_core:chalcopyrite_granite_halo",
            "earth_core:chalcopyrite_ore", "earth_core:chromite_ore",
            "earth_core:cinnabar_vein", "earth_core:diamondiferous_kimberlite",
            "earth_core:emerald_beryl_vein", "earth_core:evaporite_salt_bed",
            "earth_core:galena_ore", "earth_core:kimberlite",
            "earth_core:kimberlite_tuff_halo", "earth_core:lapis_lazuli_ore",
            "earth_core:limestone_calcite_bed", "earth_core:magnetite_ore",
            "earth_core:magnetite_tuff_halo", "earth_core:manganite_ore",
            "earth_core:phosphorite_bed", "earth_core:poor_magnetite_ore",
            "earth_core:rare_earth_carbonatite", "earth_core:redstone_mineral_ore",
            "earth_core:rich_magnetite_ore", "earth_core:sedimentary_sandstone_bed",
            "earth_core:sphalerite_ore", "earth_core:uraninite_ore"
    );

    private static Path resourcesRoot() {
        return Path.of("src/main/resources");
    }

    private static Set<String> ownIds(String folder) throws IOException {
        Path dir = resourcesRoot().resolve("assets/" + MODID + "/" + folder);
        Set<String> ids = new HashSet<>();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                    String name = p.getFileName().toString();
                    ids.add(MODID + ":" + name.substring(0, name.length() - 5));
                });
            }
        }
        return ids;
    }

    @Test
    void allRecipesReferenceExistingEarthItemsAndHaveIngredients() throws IOException {
        Set<String> ownItems = ownIds("items");
        Path recipeDir = resourcesRoot().resolve("data/" + MODID + "/recipe");
        List<String> errors = new ArrayList<>();
        if (Files.isDirectory(recipeDir)) {
            try (Stream<Path> s = Files.walk(recipeDir)) {
                for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                    JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                    if (obj.has("type") && "minecraft:crafting_shapeless".equals(obj.get("type").getAsString())) {
                        JsonArray ings = obj.getAsJsonArray("ingredients");
                        if (ings == null || ings.isEmpty()) {
                            errors.add(p.getFileName() + ": empty shapeless ingredients");
                        }
                    }
                    checkElement(p.getFileName().toString(), "", obj, ownItems, errors);
                }
            }
        }
        assertTrue(errors.isEmpty(), "Invalid recipe references: " + errors);
    }

    @Test
    void allLoreNodesReferenceExistingItemsBlocksAndRecipes() throws IOException {
        Set<String> ownItems = ownIds("items");
        Set<String> ownBlocks = ownIds("blockstates");
        Set<String> ownRecipes = new HashSet<>();
        Path recipeDir = resourcesRoot().resolve("data/" + MODID + "/recipe");
        if (Files.isDirectory(recipeDir)) {
            try (Stream<Path> s = Files.walk(recipeDir)) {
                s.filter(f -> f.toString().endsWith(".json")).forEach(p -> {
                    String rel = recipeDir.relativize(p).toString().replace("\\", "/");
                    ownRecipes.add(MODID + ":" + rel.substring(0, rel.length() - 5));
                });
            }
        }
        Path knDir = resourcesRoot().resolve("data/" + MODID + "/earth_lore/knowledge_node");
        List<String> errors = new ArrayList<>();
        if (Files.isDirectory(knDir)) {
            try (Stream<Path> s = Files.walk(knDir)) {
                for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                    String label = knDir.relativize(p).toString();
                    JsonObject obj = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                    if (obj.has("unlocks")) {
                        for (JsonElement el : obj.getAsJsonArray("unlocks")) {
                            JsonObject u = el.getAsJsonObject();
                            checkId(label + " unlock.item", u, "item", ownItems, errors);
                            checkId(label + " unlock.readout", u, "readout", ownItems, errors);
                            checkId(label + " unlock.block", u, "block", ownBlocks, errors);
                            checkId(label + " unlock.yield", u, "yield", ownBlocks, errors);
                            if (u.has("recipe")) {
                                String r = u.get("recipe").getAsString();
                                if (r.startsWith(MODID + ":") && !ownRecipes.contains(r)) {
                                    errors.add(label + " unlock.recipe missing: " + r);
                                }
                            }
                        }
                    }
                    if (obj.has("research") && obj.getAsJsonObject("research").has("items")) {
                        for (JsonElement el : obj.getAsJsonObject("research").getAsJsonArray("items")) {
                            checkId(label + " research.ingredient", el.getAsJsonObject(), "ingredient", ownItems, errors);
                        }
                    }
                    if (obj.has("item_requires")) {
                        for (JsonElement el : obj.getAsJsonArray("item_requires")) {
                            JsonObject req = el.getAsJsonObject();
                            checkId(label + " item_requires.hold", req, "hold", ownItems, errors);
                            checkId(label + " item_requires.held", req, "held", ownItems, errors);
                            checkId(label + " item_requires.made", req, "made", ownItems, errors);
                        }
                    }
                }
            }
        }
        assertTrue(errors.isEmpty(), "Invalid lore node references: " + errors);
    }

    private static void checkId(String label, JsonObject obj, String field, Set<String> ownSet, List<String> errors) {
        if (!obj.has(field) || !obj.get(field).isJsonPrimitive()) {
            return;
        }
        String val = obj.get(field).getAsString();
        if (val.startsWith("#")) {
            return;
        }
        if (val.startsWith("earth_core:") && !EARTH_CORE_REAL_ITEMS.contains(val)) {
            errors.add(label + " missing earth_core item: " + val);
        } else if (val.startsWith(MODID + ":") && !val.contains("/") && !ownSet.contains(val)) {
            errors.add(label + " missing " + MODID + " id: " + val);
        }
    }

    private static void checkElement(String file, String key, JsonElement el, Set<String> ownItems, List<String> errors) {
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            String val = el.getAsString();
            if (!val.startsWith("#") && !val.contains("/") && !"type".equals(key) && !"group".equals(key) && !"category".equals(key)) {
                if (val.startsWith("earth_core:") && !EARTH_CORE_REAL_ITEMS.contains(val)) {
                    errors.add(file + " missing earth_core item: " + val);
                } else if (val.startsWith(MODID + ":") && !ownItems.contains(val)) {
                    errors.add(file + " missing " + MODID + " item: " + val);
                }
            }
        } else if (el.isJsonArray()) {
            for (JsonElement child : el.getAsJsonArray()) {
                checkElement(file, key, child, ownItems, errors);
            }
        } else if (el.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
                checkElement(file, e.getKey(), e.getValue(), ownItems, errors);
            }
        }
    }

    @Test
    void allNativeVillagerTradeSetsResolveToValidTrades() throws IOException {
        Set<String> ownItems = ownIds("items");
        Path tradeSetDir = resourcesRoot().resolve("data/" + MODID + "/trade_set");
        assertTrue(Files.isDirectory(tradeSetDir), "Missing native trade_set directory for " + MODID);
        List<String> errors = new ArrayList<>();
        int checkedSets = 0;
        try (Stream<Path> s = Files.walk(tradeSetDir)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                checkedSets++;
                JsonObject ts = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                String tagRef = ts.get("trades").getAsString();
                assertTrue(tagRef.startsWith("#" + MODID + ":"), "Unexpected trade tag ref: " + tagRef);
                String tagRel = tagRef.substring(MODID.length() + 2);
                Path tagFile = resourcesRoot().resolve("data/" + MODID + "/tags/villager_trade/" + tagRel + ".json");
                if (!Files.isRegularFile(tagFile)) {
                    errors.add("Missing trade tag file: " + tagFile);
                    continue;
                }
                JsonArray values = JsonParser.parseString(Files.readString(tagFile)).getAsJsonObject().getAsJsonArray("values");
                if (values == null || values.isEmpty()) {
                    errors.add("Empty trade tag: " + tagFile);
                    continue;
                }
                for (JsonElement v : values) {
                    String tradeId = v.getAsString();
                    String tradeRel = tradeId.substring(MODID.length() + 1);
                    Path vtFile = resourcesRoot().resolve("data/" + MODID + "/villager_trade/" + tradeRel + ".json");
                    if (!Files.isRegularFile(vtFile)) {
                        errors.add("Missing villager_trade file: " + vtFile);
                        continue;
                    }
                    JsonObject vt = JsonParser.parseString(Files.readString(vtFile)).getAsJsonObject();
                    checkElement(vtFile.getFileName().toString(), "", vt, ownItems, errors);
                }
            }
        }
        assertTrue(checkedSets >= 10, "Expected at least 10 profession level trade_sets, got " + checkedSets);
        assertTrue(errors.isEmpty(), "Invalid villager trade_set data: " + errors);
    }
}
