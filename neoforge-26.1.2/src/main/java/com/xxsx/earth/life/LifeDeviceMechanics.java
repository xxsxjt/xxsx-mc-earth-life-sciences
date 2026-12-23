package com.xxsx.earth.life;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure-Java gameplay mechanics, device differentiation telemetry, strict hopper filtering,
 * fault status codes, and complete [?] 16x16 visual guide catalog for all 12 devices and
 * all 43 packaged items in Earth: Life Sciences (v0.9.5).
 */
public final class LifeDeviceMechanics {

    public static final int DEVICE_INCUBATOR = 0;
    public static final int DEVICE_FERMENTER = 1;
    public static final int DEVICE_CENTRIFUGE = 2;
    public static final int DEVICE_GENE_SEQUENCER = 3;
    public static final int DEVICE_BREEDING_STATION = 4;
    public static final int DEVICE_SEED_BANK = 5;
    public static final int DEVICE_PCR_CYCLER = 6;
    public static final int DEVICE_GENE_EDITOR = 7;
    public static final int DEVICE_CLINIC_DESK = 8;
    public static final int DEVICE_XRAY_MACHINE = 9;
    public static final int DEVICE_IV_STAND = 10;
    public static final int DEVICE_ANESTHESIA_MACHINE = 11;

    public static final int FAULT_IDLE = 0;
    public static final int FAULT_RUNNING = 1;
    public static final int FAULT_NO_POWER = 2;
    public static final int FAULT_LORE_LOCKED = 3;
    public static final int FAULT_OUTPUT_FULL = 4;
    public static final int FAULT_NO_INPUT = 5;
    public static final int FAULT_NO_BROTH = 6;
    public static final int FAULT_TANK_FULL = 7;
    public static final int FAULT_SPECIES_MISMATCH = 8;
    public static final int FAULT_NOT_SEQUENCED = 9;
    public static final int FAULT_NO_BONE_MEAL = 10;
    public static final int FAULT_NO_AGENT = 11;
    public static final int FAULT_TEMP_RANGE = 12;
    public static final int FAULT_CONTAMINATED = 13;
    public static final int FAULT_STRAIN_EXHAUSTED = 14;
    public static final int FAULT_OFF_TARGET = 15;

    public static final int DATA_COUNT = 7;

    public static final List<String> PCR_TRAITS = List.of(
            "yield", "tolerance", "potency", "growth", "hardiness"
    );

    public record DeviceSpec(
            int id,
            String slug,
            String blockId,
            String telemetryUnit,
            String roleKey,
            String sneakActionKey
    ) {}

    public record GuideEntry(
            String id,
            String stationId,
            List<String> inputIds,
            String outputId,
            int outputCount,
            String tipKey
    ) {}

    private static final List<DeviceSpec> DEVICES = List.of(
            new DeviceSpec(DEVICE_INCUBATOR, "incubator", "earth_life_sciences:incubator",
                    "K", "gui.earth_life_sciences.role.incubator", "gui.earth_life_sciences.sneak.incubator"),
            new DeviceSpec(DEVICE_FERMENTER, "fermenter", "earth_life_sciences:fermenter",
                    "mB", "gui.earth_life_sciences.role.fermenter", "gui.earth_life_sciences.sneak.fermenter"),
            new DeviceSpec(DEVICE_CENTRIFUGE, "centrifuge", "earth_life_sciences:centrifuge",
                    "RPM", "gui.earth_life_sciences.role.centrifuge", "gui.earth_life_sciences.sneak.centrifuge"),
            new DeviceSpec(DEVICE_GENE_SEQUENCER, "gene_sequencer", "earth_life_sciences:gene_sequencer",
                    "x", "gui.earth_life_sciences.role.gene_sequencer", "gui.earth_life_sciences.sneak.gene_sequencer"),
            new DeviceSpec(DEVICE_BREEDING_STATION, "breeding_station", "earth_life_sciences:breeding_station",
                    "%", "gui.earth_life_sciences.role.breeding_station", "gui.earth_life_sciences.sneak.breeding_station"),
            new DeviceSpec(DEVICE_SEED_BANK, "seed_bank", "earth_life_sciences:seed_bank",
                    "/64", "gui.earth_life_sciences.role.seed_bank", "gui.earth_life_sciences.sneak.seed_bank"),
            new DeviceSpec(DEVICE_PCR_CYCLER, "pcr_cycler", "earth_life_sciences:pcr_cycler",
                    "trait", "gui.earth_life_sciences.role.pcr_cycler", "gui.earth_life_sciences.sneak.pcr_cycler"),
            new DeviceSpec(DEVICE_GENE_EDITOR, "gene_editor", "earth_life_sciences:gene_editor",
                    "%", "gui.earth_life_sciences.role.gene_editor", "gui.earth_life_sciences.sneak.gene_editor"),
            new DeviceSpec(DEVICE_CLINIC_DESK, "clinic_desk", "earth_life_sciences:clinic_desk",
                    "/6", "gui.earth_life_sciences.role.clinic_desk", "gui.earth_life_sciences.sneak.clinic_desk"),
            new DeviceSpec(DEVICE_XRAY_MACHINE, "xray_machine", "earth_life_sciences:xray_machine",
                    "kV", "gui.earth_life_sciences.role.xray_machine", "gui.earth_life_sciences.sneak.xray_machine"),
            new DeviceSpec(DEVICE_IV_STAND, "iv_stand", "earth_life_sciences:iv_stand",
                    "mL", "gui.earth_life_sciences.role.iv_stand", "gui.earth_life_sciences.sneak.iv_stand"),
            new DeviceSpec(DEVICE_ANESTHESIA_MACHINE, "anesthesia_machine", "earth_life_sciences:anesthesia_machine",
                    "s", "gui.earth_life_sciences.role.anesthesia_machine", "gui.earth_life_sciences.sneak.anesthesia_machine")
    );

    private static final List<GuideEntry> GUIDE_ENTRIES = buildGuideEntries();

    private LifeDeviceMechanics() {}

    public static List<DeviceSpec> allDevices() {
        return DEVICES;
    }

    public static DeviceSpec deviceById(int id) {
        if (id >= 0 && id < DEVICES.size()) {
            return DEVICES.get(id);
        }
        return DEVICES.get(0);
    }

    public static DeviceSpec deviceBySlug(String slug) {
        for (DeviceSpec spec : DEVICES) {
            if (spec.slug().equals(slug)) {
                return spec;
            }
        }
        return DEVICES.get(0);
    }

    public static int toggleIncubatorTempK(int currentK) {
        return currentK >= 315 ? 310 : 318;
    }

    public static String nextPcrTrait(String currentTrait) {
        int idx = PCR_TRAITS.indexOf(currentTrait);
        return PCR_TRAITS.get((idx + 1) % PCR_TRAITS.size());
    }

    public static int pcrTraitIndex(String trait) {
        int idx = PCR_TRAITS.indexOf(trait);
        return idx < 0 ? 0 : idx;
    }

    public static String pcrTraitByIndex(int index) {
        if (index < 0 || index >= PCR_TRAITS.size()) {
            return PCR_TRAITS.get(0);
        }
        return PCR_TRAITS.get(index);
    }

    public static int computeSpeedStep(int boostTicks, int envScore, int threshold) {
        int step = 1;
        if (boostTicks > 0 || envScore >= threshold) {
            step = 2;
        }
        return step;
    }

    public static double computeGeneEditOffTargetChance(int alignmentPct) {
        int clamped = Math.max(50, Math.min(100, alignmentPct));
        // 100% alignment halves base 0.05 off-target risk to 0.025
        return 0.05D - ((clamped - 50) / 50.0D) * 0.025D;
    }

    public static int encodeFault(String faultCode, boolean active) {
        if (faultCode == null || faultCode.isEmpty()) {
            return active ? FAULT_RUNNING : FAULT_IDLE;
        }
        return switch (faultCode) {
            case "no_power" -> FAULT_NO_POWER;
            case "lore_locked" -> FAULT_LORE_LOCKED;
            case "output_full" -> FAULT_OUTPUT_FULL;
            case "no_input", "no_seed" -> FAULT_NO_INPUT;
            case "no_broth" -> FAULT_NO_BROTH;
            case "tank_full" -> FAULT_TANK_FULL;
            case "species_mismatch" -> FAULT_SPECIES_MISMATCH;
            case "not_sequenced" -> FAULT_NOT_SEQUENCED;
            case "no_bone_meal" -> FAULT_NO_BONE_MEAL;
            case "no_agent" -> FAULT_NO_AGENT;
            case "temperature_out_of_range" -> FAULT_TEMP_RANGE;
            case "contaminated" -> FAULT_CONTAMINATED;
            case "strain_exhausted" -> FAULT_STRAIN_EXHAUSTED;
            case "off_target" -> FAULT_OFF_TARGET;
            default -> active ? FAULT_RUNNING : FAULT_IDLE;
        };
    }

    public static String faultLangKey(int faultId) {
        return switch (faultId) {
            case FAULT_RUNNING -> "gui.earth_life_sciences.status.running";
            case FAULT_NO_POWER -> "gui.earth_life_sciences.status.no_power";
            case FAULT_LORE_LOCKED -> "gui.earth_life_sciences.status.lore_locked";
            case FAULT_OUTPUT_FULL -> "gui.earth_life_sciences.status.output_full";
            case FAULT_NO_INPUT -> "gui.earth_life_sciences.status.no_input";
            case FAULT_NO_BROTH -> "gui.earth_life_sciences.status.no_broth";
            case FAULT_TANK_FULL -> "gui.earth_life_sciences.status.tank_full";
            case FAULT_SPECIES_MISMATCH -> "gui.earth_life_sciences.status.species_mismatch";
            case FAULT_NOT_SEQUENCED -> "gui.earth_life_sciences.status.not_sequenced";
            case FAULT_NO_BONE_MEAL -> "gui.earth_life_sciences.status.no_bone_meal";
            case FAULT_NO_AGENT -> "gui.earth_life_sciences.status.no_agent";
            case FAULT_TEMP_RANGE -> "gui.earth_life_sciences.status.temp_range";
            case FAULT_CONTAMINATED -> "gui.earth_life_sciences.status.contaminated";
            case FAULT_STRAIN_EXHAUSTED -> "gui.earth_life_sciences.status.strain_exhausted";
            case FAULT_OFF_TARGET -> "gui.earth_life_sciences.status.off_target";
            default -> "gui.earth_life_sciences.status.idle";
        };
    }

    public static boolean isSeedLikeItem(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return false;
        }
        return itemId.endsWith("_seeds")
                || "minecraft:wheat_seeds".equals(itemId)
                || "minecraft:pumpkin_seeds".equals(itemId)
                || "minecraft:melon_seeds".equals(itemId)
                || "minecraft:beetroot_seeds".equals(itemId)
                || "minecraft:torchflower_seeds".equals(itemId)
                || "minecraft:pitcher_pod".equals(itemId)
                || "minecraft:carrot".equals(itemId)
                || "minecraft:potato".equals(itemId)
                || "minecraft:nether_wart".equals(itemId)
                || "minecraft:cocoa_beans".equals(itemId)
                || "minecraft:sweet_berries".equals(itemId)
                || "minecraft:sugar_cane".equals(itemId)
                || itemId.contains("sapling");
    }

    public static boolean isFermentSubstrate(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return false;
        }
        return "minecraft:sugar".equals(itemId)
                || "minecraft:wheat".equals(itemId)
                || "minecraft:potato".equals(itemId)
                || "minecraft:beetroot".equals(itemId)
                || "minecraft:sweet_berries".equals(itemId)
                || "minecraft:honey_bottle".equals(itemId)
                || "minecraft:milk_bucket".equals(itemId)
                || "earth_life_sciences:culture_medium".equals(itemId);
    }

    /**
     * Strict slot-level input filter used by WorldlyContainer hoppers, menu slots, and
     * physical direct feeding across all 12 devices.
     */
    public static boolean isValidInputForDevice(int deviceId, int slotIndex, String itemId) {
        if (itemId == null || itemId.isEmpty() || "minecraft:air".equals(itemId)) {
            return false;
        }
        return switch (deviceId) {
            case DEVICE_INCUBATOR -> switch (slotIndex) {
                case 0 -> "earth_life_sciences:petri_dish".equals(itemId);
                case 1 -> "earth_life_sciences:culture_medium".equals(itemId);
                case 2 -> "earth_life_sciences:microbe_sample".equals(itemId)
                        || "earth_life_sciences:pure_culture".equals(itemId);
                default -> false; // slot 3 is output
            };
            case DEVICE_FERMENTER -> switch (slotIndex) {
                case 0 -> "earth_life_sciences:pure_culture".equals(itemId);
                case 1, 2 -> isFermentSubstrate(itemId);
                default -> false;
            };
            case DEVICE_CENTRIFUGE -> slotIndex == 0 && LifeSurvivalCompat.isCarbonPurifier(itemId);
            case DEVICE_GENE_SEQUENCER -> slotIndex == 0 && (
                    "earth_life_sciences:pure_culture".equals(itemId)
                            || "earth_life_sciences:microbe_sample".equals(itemId)
                            || "earth_life_sciences:tissue_sample".equals(itemId)
                            || isSeedLikeItem(itemId)
            );
            case DEVICE_BREEDING_STATION -> switch (slotIndex) {
                case 0, 1 -> isSeedLikeItem(itemId);
                case 2 -> "minecraft:bone_meal".equals(itemId);
                default -> false; // slot 3 is output
            };
            case DEVICE_SEED_BANK -> (slotIndex == 0 || slotIndex == 1) && isSeedLikeItem(itemId);
            case DEVICE_PCR_CYCLER -> switch (slotIndex) {
                case 0 -> isSeedLikeItem(itemId);
                case 1 -> "minecraft:sugar".equals(itemId)
                        || "earth_life_sciences:culture_medium".equals(itemId)
                        || "earth_life_sciences:enzyme_extract".equals(itemId);
                default -> false; // slot 2 is dna_template output
            };
            case DEVICE_GENE_EDITOR -> switch (slotIndex) {
                case 0 -> isSeedLikeItem(itemId);
                case 1 -> "earth_life_sciences:dna_template".equals(itemId);
                default -> false;
            };
            case DEVICE_CLINIC_DESK -> slotIndex >= 0 && slotIndex < 6
                    && "earth_life_sciences:patient_chart".equals(itemId);
            case DEVICE_XRAY_MACHINE -> slotIndex == 0
                    && "earth_life_sciences:patient_chart".equals(itemId);
            case DEVICE_IV_STAND -> slotIndex == 0
                    && "earth_life_sciences:iv_bag".equals(itemId);
            case DEVICE_ANESTHESIA_MACHINE -> slotIndex == 0
                    && LifeSurvivalCompat.resolveAnesthesiaFuel(itemId).isPresent();
            default -> false;
        };
    }

    public static List<GuideEntry> guideEntries() {
        return GUIDE_ENTRIES;
    }

    public static List<GuideEntry> guideEntriesForStation(String stationBlockId) {
        if (stationBlockId == null || stationBlockId.isEmpty()) {
            return GUIDE_ENTRIES;
        }
        List<GuideEntry> filtered = new ArrayList<>();
        for (GuideEntry e : GUIDE_ENTRIES) {
            if (e.stationId().equals(stationBlockId)) {
                filtered.add(e);
            }
        }
        return filtered.isEmpty() ? GUIDE_ENTRIES : filtered;
    }

    public static Set<String> allGuideCoveredItemIds() {
        Set<String> covered = new LinkedHashSet<>();
        for (GuideEntry e : GUIDE_ENTRIES) {
            covered.add(e.stationId());
            covered.add(e.outputId());
            covered.addAll(e.inputIds());
        }
        return covered;
    }

    private static List<GuideEntry> buildGuideEntries() {
        List<GuideEntry> list = new ArrayList<>();
        // 1. All 12 real lab recipes from LifeLabRecipeCatalog
        for (LifeLabRecipeCatalog.LabRecipe r : LifeLabRecipeCatalog.all()) {
            List<String> ins = r.inputs().stream().map(LifeLabRecipeCatalog.IngredientSlot::itemId).toList();
            list.add(new GuideEntry(
                    r.id(),
                    r.stationId(),
                    ins,
                    r.outputId(),
                    r.outputCount(),
                    "gui.earth_life_sciences.guide." + r.id()
            ));
        }
        // 2. Fermenter broth production entry
        list.add(new GuideEntry("ferm_broth", "earth_life_sciences:fermenter",
                List.of("earth_life_sciences:pure_culture", "minecraft:sugar"),
                "earth_life_sciences:fermenter", 1, "gui.earth_life_sciences.guide.ferm_broth"));
        // 3. Gene Sequencer sequencing entry
        list.add(new GuideEntry("seq_analyze", "earth_life_sciences:gene_sequencer",
                List.of("earth_life_sciences:tissue_sample", "minecraft:wheat_seeds"),
                "earth_life_sciences:gene_sequencer", 1, "gui.earth_life_sciences.guide.seq_analyze"));
        // 4. Seed Bank cryo archival & transcription
        list.add(new GuideEntry("seed_bank_archive", "earth_life_sciences:seed_bank",
                List.of("minecraft:wheat_seeds"),
                "earth_life_sciences:seed_bank", 1, "gui.earth_life_sciences.guide.seed_bank_archive"));
        // 5. Clinical workstation & bedside care devices
        list.add(new GuideEntry("clinic_triage", "earth_life_sciences:clinic_desk",
                List.of("earth_life_sciences:patient_chart", "earth_life_sciences:stethoscope", "earth_life_sciences:clinical_thermometer"),
                "earth_life_sciences:clinic_desk", 1, "gui.earth_life_sciences.guide.clinic_triage"));
        list.add(new GuideEntry("clinic_lab_diag", "earth_life_sciences:clinic_desk",
                List.of("earth_life_sciences:diagnostic_kit", "earth_life_sciences:blood_test_kit", "earth_life_sciences:microscope"),
                "earth_life_sciences:patient_chart", 1, "gui.earth_life_sciences.guide.clinic_lab_diag"));
        list.add(new GuideEntry("xray_scan", "earth_life_sciences:xray_machine",
                List.of("earth_life_sciences:patient_chart"),
                "earth_life_sciences:xray_machine", 1, "gui.earth_life_sciences.guide.xray_scan"));
        list.add(new GuideEntry("iv_infusion", "earth_life_sciences:iv_stand",
                List.of("earth_life_sciences:iv_bag"),
                "earth_life_sciences:iv_stand", 1, "gui.earth_life_sciences.guide.iv_infusion"));
        list.add(new GuideEntry("anesthesia_surgery", "earth_life_sciences:anesthesia_machine",
                List.of("earth_life_sciences:lidocaine", "earth_life_sciences:surgical_kit"),
                "earth_life_sciences:anesthesia_machine", 1, "gui.earth_life_sciences.guide.anesthesia_surgery"));
        // 6. Field sampling & natural history tools
        list.add(new GuideEntry("field_sampling", "earth_life_sciences:incubator",
                List.of("earth_life_sciences:sampling_kit", "earth_life_sciences:slide_kit", "earth_life_sciences:microscope"),
                "earth_life_sciences:microbe_sample", 1, "gui.earth_life_sciences.guide.field_sampling"));
        list.add(new GuideEntry("field_ecology", "earth_life_sciences:seed_bank",
                List.of("earth_life_sciences:herbarium_press", "earth_life_sciences:specimen_jar", "earth_life_sciences:ecology_survey_kit"),
                "earth_life_sciences:dried_specimen", 1, "gui.earth_life_sciences.guide.field_ecology"));
        list.add(new GuideEntry("field_journal", "earth_life_sciences:clinic_desk",
                List.of("earth_life_sciences:field_guide", "earth_life_sciences:insulin", "earth_life_sciences:naloxone"),
                "earth_life_sciences:field_guide", 1, "gui.earth_life_sciences.guide.field_journal"));
        return List.copyOf(list);
    }

    /**
     * Source eligibility check for {@code pullNetworkEnergy}:
     * requires {@code srcCanExtract} and matching electrical charge type so consumer buffers cannot be drained.
     */
    public static boolean canPullElectricalSource(
            boolean srcCanExtract,
            String srcEnergyTypeId,
            String electricalChargeId) {
        return srcCanExtract && electricalChargeId != null && electricalChargeId.equals(srcEnergyTypeId);
    }

    /**
     * Returns true iff persisted progress or auxiliary metric (e.g. rotorRpm / sterileBoostTicks) changed,
     * allowing early-return tick paths to call {@code setChanged()} only on real state mutations.
     */
    public static boolean didProgressOrAuxChange(int prevProgress, int currProgress, int prevAux, int currAux) {
        return prevProgress != currProgress || prevAux != currAux;
    }

    /**
     * Computes viewport-safe X coordinate for the side-docked [?] visual guide panel:
     * prefers docking right of the machine screen, flips left if right overflows, and clamps within {@code [4, screenWidth - panelWidth - 4]}.
     */
    public static int computeGuidePanelX(int leftPos, int imageWidth, int panelWidth, int screenWidth) {
        int rightX = leftPos + imageWidth + 4;
        if (rightX + panelWidth + 4 <= screenWidth) {
            return rightX;
        }
        int leftX = leftPos - panelWidth - 4;
        if (leftX >= 4) {
            return leftX;
        }
        int maxX = Math.max(4, screenWidth - panelWidth - 4);
        return Math.max(4, Math.min(rightX, maxX));
    }
}
