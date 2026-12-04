package com.xxsx.earth.life;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.ContextualEnergyInteraction;
import com.xxsx.earth.core.energy.EnergyConservationPolicy;
import com.xxsx.earth.core.energy.EnergyDomain;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTypeSpec;
import com.xxsx.earth.core.matter.ItemSubstanceRegistry;
import com.xxsx.earth.core.matter.MatterMixture;
import com.xxsx.earth.core.matter.MiscibilityGroup;
import com.xxsx.earth.core.matter.SubstancePhase;
import com.xxsx.earth.core.matter.SubstanceSpec;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.effect.MobEffects;

/**
 * Registers biochemical fermentation energy, physiological saline buffer substance,
 * world-water biological reagent dissolution, and isotonic soothing immersion hooks
 * with {@code earth_core v0.7.1+}.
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

        // Biological reagents dissolve cleanly into world water pools as isotonic saline buffer
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_life_sciences:culture_medium",
                MatterMixture.single(SALINE_BUFFER_ID, SubstancePhase.SOLID, 220_000L, 293),
                SALINE_BUFFER_ID,
                110_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_life_sciences:enzyme_extract",
                MatterMixture.single(SALINE_BUFFER_ID, SubstancePhase.POWDER, 160_000L, 293),
                SALINE_BUFFER_ID,
                85_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().register(new ItemSubstanceRegistry.ItemSubstanceProfile(
                "earth_life_sciences:dried_specimen",
                MatterMixture.single(SALINE_BUFFER_ID, SubstancePhase.SOLID, 90_000L, 293),
                SALINE_BUFFER_ID,
                40_000,
                false,
                0,
                false
        ));
        EarthCoreApi.itemSubstances().registerPrecipitate(
                SALINE_BUFFER_ID,
                "earth_life_sciences:culture_medium"
        );

        // Isotonic bath hook: mild saline buffer pools relieve nausea & digestive hunger distress
        EarthCoreApi.fluids().registerImmersionHook((level, player, pos, sparseCell, effectiveComposition) -> {
            if (level == null || player == null || effectiveComposition == null) {
                return;
            }
            if (level.getGameTime() % 40L != 0L) {
                return;
            }
            int salinePermille = effectiveComposition.concentrationOf(SALINE_BUFFER_ID);
            if (isIsotonicSoothingConcentration(salinePermille)) {
                player.removeEffect(MobEffects.NAUSEA);
                player.removeEffect(MobEffects.HUNGER);
            }
        });
    }

    public static boolean isIsotonicSoothingConcentration(int salinePermille) {
        return salinePermille >= 25;
    }
}
