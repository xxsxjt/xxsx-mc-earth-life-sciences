package com.xxsx.earth.life;

import java.util.Optional;

/**
 * Survival-playable item & block matchers for life sciences machines and clinical procedures.
 * Accepts both legacy earth_core IDs (if a companion module provides them) and real vanilla /
 * earth_life_sciences items so every machine and medical procedure works out-of-the-box in survival.
 */
public final class LifeSurvivalCompat {
    public record AnesthesiaFuel(String agentId, int ticks) {}

    private LifeSurvivalCompat() {
    }

    public static boolean isCarbonPurifier(String itemId) {
        return "earth_core:activated_carbon".equals(itemId)
                || "minecraft:charcoal".equals(itemId);
    }

    public static Optional<AnesthesiaFuel> resolveAnesthesiaFuel(String itemId) {
        if ("earth_core:nitrous_oxide".equals(itemId) || "minecraft:ghast_tear".equals(itemId)) {
            return Optional.of(new AnesthesiaFuel("nitrous_oxide", 1200));
        }
        if ("earth_core:diethyl_ether".equals(itemId)
                || "minecraft:fermented_spider_eye".equals(itemId)
                || "earth_life_sciences:lidocaine".equals(itemId)) {
            return Optional.of(new AnesthesiaFuel("diethyl_ether", 2400));
        }
        return Optional.empty();
    }

    public static String resolveMicrobeSampleSource(String itemId) {
        if ("earth_core:milk".equals(itemId) || "minecraft:milk_bucket".equals(itemId)) {
            return "milk";
        }
        if ("earth_core:yeast".equals(itemId)
                || "minecraft:brown_mushroom".equals(itemId)
                || "minecraft:red_mushroom".equals(itemId)
                || "minecraft:sugar".equals(itemId)) {
            return "yeast";
        }
        return "";
    }

    public static boolean isSyringeDeliveryItem(String itemId) {
        return "earth_core:syringe".equals(itemId)
                || "minecraft:glass_bottle".equals(itemId)
                || "earth_life_sciences:blood_test_kit".equals(itemId)
                || "earth_life_sciences:iv_bag".equals(itemId);
    }

    public static boolean isClinicalStationBlock(String blockId, boolean isVanillaBed) {
        return isVanillaBed
                || "earth_core:sickbed".equals(blockId)
                || "earth_core:operating_table".equals(blockId)
                || "earth_life_sciences:clinic_desk".equals(blockId)
                || "earth_life_sciences:anesthesia_machine".equals(blockId);
    }
}
