package com.xxsx.earth.life;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.ContextualEnergyInteraction;
import com.xxsx.earth.core.energy.EnergyConservationPolicy;
import com.xxsx.earth.core.energy.EnergyDomain;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTypeSpec;
import com.xxsx.earth.core.matter.MiscibilityGroup;
import com.xxsx.earth.core.matter.SubstancePhase;
import com.xxsx.earth.core.matter.SubstanceSpec;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Registers biochemical fermentation energy and physiological saline buffer substance with {@code earth_core v0.7.0}.
 */
public final class LifeEnergyBridge {

    public static final String BIO_FERMENTATION_ID = "earth_life_sciences:bio_fermentation";
    public static final String SALINE_BUFFER_ID = "earth_life_sciences:saline_buffer";
    public static final String COMPOST_HEAT_ID = "earth_life_sciences:compost_fermentation_heat";
    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private LifeEnergyBridge() {}

    public static void register() {
        if (!REGISTERED.compareAndSet(false, true)) {
            return;
        }
        EarthCoreApi.energies().registerType(new EnergyTypeSpec(
                BIO_FERMENTATION_ID,
                EnergyDomain.CHEMICAL,
                "J(bio)",
                EnergyConservationPolicy.STRICT_CONSERVED,
                0x66BB6A,
                "energy.earth_life_sciences.bio_fermentation",
                Set.of("physical", "biochemical", "fermentation")
        ));
        EarthCoreApi.energyInteractions().register(new ContextualEnergyInteraction(
                COMPOST_HEAT_ID,
                BIO_FERMENTATION_ID,
                EnergyRegistry.THERMAL_HEAT_ID,
                "fermentation_vat",
                "energy_interaction.earth_life_sciences.compost_fermentation_heat",
                (consumed, ctx) -> Math.max(0L, Math.round(consumed * 0.65D * ctx.couplingEfficiency()))
        ));
        EarthCoreApi.substances().register(new SubstanceSpec(
                SALINE_BUFFER_ID,
                "substance.earth_life_sciences.saline_buffer",
                SubstancePhase.LIQUID,
                MiscibilityGroup.AQUEOUS,
                1009.0D,
                272.5D,
                373.5D,
                0.0D,
                0.59D,
                0.22D,
                0.05D,
                1000,
                0.24D,
                0xB2EBF2
        ));
    }
}
