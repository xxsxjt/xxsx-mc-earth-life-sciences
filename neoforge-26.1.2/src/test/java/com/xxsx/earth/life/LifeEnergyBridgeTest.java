package com.xxsx.earth.life;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.EnergyInteractionContext;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTransferResult;
import com.xxsx.earth.core.energy.SimpleEnergyStorage;
import com.xxsx.earth.life.client.EarthLifeSciencesClient;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LifeEnergyBridgeTest {
    @Test
    void registersBioFermentationAndSalineBuffer() {
        LifeEnergyBridge.register();

        assertTrue(EarthCoreApi.energies().findType(LifeEnergyBridge.BIO_FERMENTATION_ID).isPresent());
        assertTrue(EarthCoreApi.substances().find(LifeEnergyBridge.SALINE_BUFFER_ID).isPresent());

        SimpleEnergyStorage vat = new SimpleEnergyStorage(LifeEnergyBridge.BIO_FERMENTATION_ID, 400, 400, 400, 200);
        SimpleEnergyStorage heat = new SimpleEnergyStorage(EnergyRegistry.THERMAL_HEAT_ID, 400, 400, 400, 0);

        EnergyTransferResult res = EarthCoreApi.energyTransfer().interactContextually(
                vat, heat, 100, EnergyInteractionContext.simple("fermentation_vat", 1.0D), false);
        assertTrue(res.allowed());
        assertEquals(65, res.targetInserted());
    }

    @Test
    void registersBiologicalDissolutionAndIsotonicThreshold() {
        LifeEnergyBridge.register();

        assertTrue(EarthCoreApi.itemSubstances().find("earth_life_sciences:culture_medium").orElseThrow().isWaterSoluble());
        assertTrue(EarthCoreApi.itemSubstances().find("earth_life_sciences:enzyme_extract").orElseThrow().isWaterSoluble());
        assertTrue(EarthCoreApi.itemSubstances().find("earth_life_sciences:dried_specimen").orElseThrow().isWaterSoluble());
        assertEquals(
                "earth_life_sciences:culture_medium",
                EarthCoreApi.itemSubstances().precipitateItemFor(LifeEnergyBridge.SALINE_BUFFER_ID).orElseThrow()
        );
        assertFalse(LifeEnergyBridge.isIsotonicSoothingConcentration(15));
        assertTrue(LifeEnergyBridge.isIsotonicSoothingConcentration(25));
    }

    @Test
    void machineMenuAndScreenCarryCompileOnlyIpnPlayerSideOnly() {
        assertTrue(LifeMenus.class.isAnnotationPresent(IPNPlayerSideOnly.class));
        assertTrue(EarthLifeSciencesClient.LifeMachineScreen.class.isAnnotationPresent(IPNPlayerSideOnly.class));
    }
}
