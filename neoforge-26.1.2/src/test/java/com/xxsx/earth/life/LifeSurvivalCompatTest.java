package com.xxsx.earth.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LifeSurvivalCompatTest {
    @Test
    void carbonPurifierAcceptsCharcoalAndLegacyId() {
        assertTrue(LifeSurvivalCompat.isCarbonPurifier("minecraft:charcoal"));
        assertTrue(LifeSurvivalCompat.isCarbonPurifier("earth_core:activated_carbon"));
        assertFalse(LifeSurvivalCompat.isCarbonPurifier("minecraft:dirt"));
    }

    @Test
    void anesthesiaFuelAcceptsSurvivalItemsAndLegacyIds() {
        var n2o = LifeSurvivalCompat.resolveAnesthesiaFuel("minecraft:ghast_tear").orElseThrow();
        assertEquals("nitrous_oxide", n2o.agentId());
        assertEquals(1200, n2o.ticks());

        var ether = LifeSurvivalCompat.resolveAnesthesiaFuel("earth_life_sciences:lidocaine").orElseThrow();
        assertEquals("diethyl_ether", ether.agentId());
        assertEquals(2400, ether.ticks());
        assertTrue(LifeSurvivalCompat.resolveAnesthesiaFuel("minecraft:fermented_spider_eye").isPresent());
        assertTrue(LifeSurvivalCompat.resolveAnesthesiaFuel("minecraft:stick").isEmpty());
    }

    @Test
    void microbeSamplingAndSyringeDeliveryWorkInSurvival() {
        assertEquals("milk", LifeSurvivalCompat.resolveMicrobeSampleSource("minecraft:milk_bucket"));
        assertEquals("yeast", LifeSurvivalCompat.resolveMicrobeSampleSource("minecraft:brown_mushroom"));
        assertEquals("yeast", LifeSurvivalCompat.resolveMicrobeSampleSource("minecraft:sugar"));
        assertEquals("", LifeSurvivalCompat.resolveMicrobeSampleSource("minecraft:stone"));

        assertTrue(LifeSurvivalCompat.isSyringeDeliveryItem("minecraft:glass_bottle"));
        assertTrue(LifeSurvivalCompat.isSyringeDeliveryItem("earth_life_sciences:blood_test_kit"));
        assertTrue(LifeSurvivalCompat.isSyringeDeliveryItem("earth_life_sciences:iv_bag"));
        assertFalse(LifeSurvivalCompat.isSyringeDeliveryItem("minecraft:apple"));
    }

    @Test
    void clinicalStationAcceptsVanillaBedsAndClinicDesk() {
        assertTrue(LifeSurvivalCompat.isClinicalStationBlock("minecraft:red_bed", true));
        assertTrue(LifeSurvivalCompat.isClinicalStationBlock("earth_life_sciences:clinic_desk", false));
        assertTrue(LifeSurvivalCompat.isClinicalStationBlock("earth_life_sciences:anesthesia_machine", false));
        assertFalse(LifeSurvivalCompat.isClinicalStationBlock("minecraft:stone", false));
    }
}
