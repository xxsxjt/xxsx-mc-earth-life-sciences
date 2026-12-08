package com.xxsx.earth.life;

import java.util.List;

/**
 * Pure-Java recipe catalog mirroring the real server-side workflows implemented in
 * {@link LifeBlockEntities} so JEI and unit tests share a single source of truth.
 */
public final class LifeLabRecipeCatalog {
    public record IngredientSlot(String itemId, int count) {
    }

    public record LabRecipe(
            String id,
            String stationId,
            List<IngredientSlot> inputs,
            String outputId,
            int outputCount,
            int ticks,
            int energyPerTick
    ) {
    }

    private static final List<LabRecipe> RECIPES = List.of(
            // Incubator (310 K isolation / subculture & 318 K attenuation)
            new LabRecipe("inc_pure_culture", "earth_life_sciences:incubator",
                    List.of(new IngredientSlot("earth_life_sciences:petri_dish", 1),
                            new IngredientSlot("earth_life_sciences:culture_medium", 1),
                            new IngredientSlot("earth_life_sciences:microbe_sample", 1)),
                    "earth_life_sciences:pure_culture", 1, LifeScienceMath.INCUBATE_TICKS, 2),
            new LabRecipe("inc_subculture", "earth_life_sciences:incubator",
                    List.of(new IngredientSlot("earth_life_sciences:petri_dish", 1),
                            new IngredientSlot("earth_life_sciences:culture_medium", 1),
                            new IngredientSlot("earth_life_sciences:pure_culture", 1)),
                    "earth_life_sciences:pure_culture", 2, LifeScienceMath.INCUBATE_TICKS, 2),
            new LabRecipe("inc_attenuated_vaccine", "earth_life_sciences:incubator",
                    List.of(new IngredientSlot("earth_life_sciences:culture_medium", 1),
                            new IngredientSlot("earth_life_sciences:pure_culture", 1)),
                    "earth_life_sciences:attenuated_vaccine", 1, LifeScienceMath.INCUBATE_TICKS, 2),
            // Fermenter + adjacent Centrifuge extraction chains
            new LabRecipe("cent_penicillin", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:sugar", 4),
                            new IngredientSlot("minecraft:charcoal", 1)),
                    "earth_life_sciences:penicillin", 2, 400, 10),
            new LabRecipe("cent_streptomycin", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:sugar", 4),
                            new IngredientSlot("minecraft:charcoal", 1)),
                    "earth_life_sciences:streptomycin", 2, 400, 10),
            new LabRecipe("cent_tetracycline", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:sugar", 4),
                            new IngredientSlot("minecraft:charcoal", 1)),
                    "earth_life_sciences:tetracycline", 2, 400, 10),
            new LabRecipe("cent_chloramphenicol", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:sugar", 4),
                            new IngredientSlot("minecraft:charcoal", 1)),
                    "earth_life_sciences:chloramphenicol", 2, 400, 10),
            new LabRecipe("cent_vancomycin", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:sugar", 4),
                            new IngredientSlot("minecraft:charcoal", 1)),
                    "earth_life_sciences:vancomycin", 2, 400, 10),
            new LabRecipe("cent_enzyme_extract", "earth_life_sciences:centrifuge",
                    List.of(new IngredientSlot("earth_life_sciences:pure_culture", 1),
                            new IngredientSlot("minecraft:wheat", 4)),
                    "earth_life_sciences:enzyme_extract", 4, 400, 10),
            // Genetics & Molecular Biology workflow
            new LabRecipe("breed_cross_seed", "earth_life_sciences:breeding_station",
                    List.of(new IngredientSlot("minecraft:wheat_seeds", 1),
                            new IngredientSlot("minecraft:wheat_seeds", 1),
                            new IngredientSlot("minecraft:bone_meal", 1)),
                    "minecraft:wheat_seeds", 2, 2400, 4),
            new LabRecipe("pcr_dna_template", "earth_life_sciences:pcr_cycler",
                    List.of(new IngredientSlot("minecraft:wheat_seeds", 1),
                            new IngredientSlot("minecraft:sugar", 1)),
                    "earth_life_sciences:dna_template", 1, 600, 20),
            new LabRecipe("edit_target_seed", "earth_life_sciences:gene_editor",
                    List.of(new IngredientSlot("minecraft:wheat_seeds", 1),
                            new IngredientSlot("earth_life_sciences:dna_template", 1)),
                    "minecraft:wheat_seeds", 1, 2400, 80)
    );

    private LifeLabRecipeCatalog() {
    }

    public static List<LabRecipe> all() {
        return RECIPES;
    }
}
