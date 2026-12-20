package com.xxsx.earth.life;

import com.xxsx.earth.core.component.Grade;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/**
 * Optional Earth: Lore facade and pharmaceutical builders for Earth: Life Sciences (Plan A v0.9.6).
 * Zero direct lore-mod imports; degrades safely to unlocked standalone play when earth_lore is absent.
 */
public final class LifeLoreIntegration {

    public interface LoreHooks {
        boolean knows(ServerPlayer player, Identifier node);
        boolean knows(UUID playerUuid, Identifier node);
        void setMachineOwner(BlockEntity be, ServerPlayer player);
        void claimMachine(BlockEntity be, ServerPlayer player);
        Optional<UUID> machineOwner(BlockEntity be);
        boolean isMachineLocked(BlockEntity be, Block block);
        void setMachineFault(BlockEntity be, String faultCode, List<Identifier> missingNodes);
        void clearMachineFault(BlockEntity be);
    }

    public static final Identifier DISCIPLINE_BIO = Identifier.fromNamespaceAndPath("earth_lore", "bio");
    public static final Identifier DISCIPLINE_MED = Identifier.fromNamespaceAndPath("earth_lore", "med");

    // BIO nodes (17)
    public static final Identifier NODE_BIO_BASICS = id("bio/biology_basics");
    public static final Identifier NODE_NATURAL_HISTORY = id("bio/natural_history");
    public static final Identifier NODE_MICROSCOPY = id("bio/microscopy");
    public static final Identifier NODE_CELL_BIOLOGY = id("bio/cell_biology");
    public static final Identifier NODE_MICROBIOLOGY = id("bio/microbiology");
    public static final Identifier NODE_BOTANY = id("bio/botany");
    public static final Identifier NODE_ZOOLOGY = id("bio/zoology");
    public static final Identifier NODE_ECOLOGY = id("bio/ecology");
    public static final Identifier NODE_GENETICS = id("bio/genetics");
    public static final Identifier NODE_PLANT_BREEDING = id("bio/plant_breeding");
    public static final Identifier NODE_BIOCHEMISTRY = id("bio/biochemistry");
    public static final Identifier NODE_INDUSTRIAL_FERMENTATION = id("bio/industrial_fermentation");
    public static final Identifier NODE_MOLECULAR_BIOLOGY = id("bio/molecular_biology");
    public static final Identifier NODE_GENOMICS = id("bio/genomics");
    public static final Identifier NODE_MANUAL_SEQUENCING = id("bio/manual_sequencing");
    public static final Identifier NODE_GENETIC_ENGINEERING = id("bio/genetic_engineering");
    public static final Identifier NODE_BIO_MASTERY = id("bio/life_science_mastery");

    // MED nodes (21)
    public static final Identifier NODE_ANATOMY = id("med/anatomy");
    public static final Identifier NODE_PHYSIOLOGY = id("med/physiology");
    public static final Identifier NODE_DIAGNOSTICS = id("med/diagnostics");
    public static final Identifier NODE_LABORATORY_MEDICINE = id("med/laboratory_medicine");
    public static final Identifier NODE_INFECTIOUS_DISEASE = id("med/infectious_disease");
    public static final Identifier NODE_ANTIBIOTICS = id("med/antibiotics");
    public static final Identifier NODE_BROAD_SPECTRUM = id("med/broad_spectrum_antibiotics");
    public static final Identifier NODE_ANTIVIRALS_ANTIFUNGALS = id("med/antivirals_antifungals");
    public static final Identifier NODE_IMMUNOLOGY = id("med/immunology");
    public static final Identifier NODE_ANESTHESIOLOGY = id("med/anesthesiology");
    public static final Identifier NODE_CONTROLLED_ANALGESICS = id("med/controlled_analgesics");
    public static final Identifier NODE_SURGERY = id("med/surgery");
    public static final Identifier NODE_INTERNAL_MEDICINE = id("med/internal_medicine");
    public static final Identifier NODE_ENDOCRINOLOGY = id("med/endocrinology");
    public static final Identifier NODE_PSYCHIATRY = id("med/psychiatry");
    public static final Identifier NODE_ONCOLOGY = id("med/oncology");
    public static final Identifier NODE_IV_THERAPY = id("med/iv_therapy");
    public static final Identifier NODE_RADIOLOGY = id("med/radiology");
    public static final Identifier NODE_RADIOGRAPHY_SELF = id("med/radiography_self_taught");
    public static final Identifier NODE_EPIDEMIOLOGY = id("med/epidemiology");
    public static final Identifier NODE_MED_MASTERY = id("med/medical_mastery");

    private static volatile Boolean testLoreLoadedOverride = null;
    private static volatile LoreHooks cachedHooks = null;
    private static volatile boolean hooksResolved = false;

    private LifeLoreIntegration() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("earth_life_sciences", path);
    }

    static void setTestLoreLoadedOverride(Boolean override) {
        testLoreLoadedOverride = override;
        cachedHooks = null;
        hooksResolved = false;
    }

    public static boolean isLoreLoaded() {
        Boolean ov = testLoreLoadedOverride;
        if (ov != null) {
            return ov;
        }
        try {
            ModList list = ModList.get();
            if (list != null) {
                return list.isLoaded("earth_lore");
            }
        } catch (Throwable ignored) {
            // Pure JUnit environment without NeoForge ModList bootstrap.
        }
        return false;
    }

    private static LoreHooks hooks() {
        if (!isLoreLoaded()) {
            return null;
        }
        if (!hooksResolved) {
            synchronized (LifeLoreIntegration.class) {
                if (!hooksResolved) {
                    try {
                        Class<?> cls = Class.forName("com.xxsx.earth.life.compat.LifeLoreCompat");
                        cachedHooks = (LoreHooks) cls.getDeclaredConstructor().newInstance();
                    } catch (Throwable ignored) {
                        cachedHooks = null;
                    }
                    hooksResolved = true;
                }
            }
        }
        return cachedHooks;
    }

    public static boolean knows(ServerPlayer player, Identifier node) {
        if (player == null) {
            return !isLoreLoaded();
        }
        LoreHooks h = hooks();
        return h == null || h.knows(player, node);
    }

    public static boolean knows(UUID playerUuid, Identifier node) {
        LoreHooks h = hooks();
        if (h == null) {
            return true;
        }
        return playerUuid != null && h.knows(playerUuid, node);
    }

    public static boolean ownerKnows(BlockEntity be, Identifier node) {
        LoreHooks h = hooks();
        if (h == null) {
            return true;
        }
        Optional<UUID> owner = h.machineOwner(be);
        return owner.isPresent() && h.knows(owner.get(), node);
    }

    public static void setMachineOwner(BlockEntity be, ServerPlayer player) {
        LoreHooks h = hooks();
        if (h != null) {
            h.setMachineOwner(be, player);
        }
    }

    public static void claimMachine(BlockEntity be, ServerPlayer player) {
        LoreHooks h = hooks();
        if (h != null) {
            h.claimMachine(be, player);
        }
    }

    public static boolean isMachineLocked(BlockEntity be, Block block) {
        LoreHooks h = hooks();
        return h != null && h.isMachineLocked(be, block);
    }

    public static void setMachineFault(BlockEntity be, String faultCode, List<Identifier> missingNodes) {
        LoreHooks h = hooks();
        if (h != null) {
            h.setMachineFault(be, faultCode, missingNodes);
        }
    }

    public static void clearMachineFault(BlockEntity be) {
        LoreHooks h = hooks();
        if (h != null) {
            h.clearMachineFault(be);
        }
    }

    public static Grade toEomGrade(LifeGrade lifeGrade) {
        if (lifeGrade == null) {
            return Grade.COMMON;
        }
        return switch (lifeGrade) {
            case CRUDE -> Grade.IMPURE;
            case COMMON -> Grade.COMMON;
            case FINE -> Grade.REFINED;
            case MASTERWORK -> Grade.PURE;
            case HEIRLOOM -> Grade.EXQUISITE;
        };
    }

    public static LifeGrade toLifeGrade(Grade eomGrade) {
        if (eomGrade == null) {
            return LifeGrade.COMMON;
        }
        return switch (eomGrade) {
            case IMPURE -> LifeGrade.CRUDE;
            case COMMON -> LifeGrade.COMMON;
            case REFINED -> LifeGrade.FINE;
            case PURE -> LifeGrade.MASTERWORK;
            case EXQUISITE -> LifeGrade.HEIRLOOM;
        };
    }

    public static ItemStack stampPharmaceutical(Item item, int count, String drugSlug,
                                                LifeGrade lifeGrade, double purity,
                                                int doseMg, PharmaceuticalComponent.Form form) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(EarthLifeSciences.PHARMACEUTICAL.get(), new PharmaceuticalComponent(
                1, drugSlug, lifeGrade == null ? LifeGrade.COMMON : lifeGrade, Math.max(0.0D, Math.min(1.0D, purity)),
                Math.max(1, Math.min(2000, doseMg)), form, "ELS-01", "cool_dry"
        ));
        return stack;
    }

    public static boolean isSterile(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(EarthLifeSciences.STERILE.get()));
    }

    public static void setSterile(ItemStack stack, boolean sterile) {
        if (stack != null && !stack.isEmpty()) {
            stack.set(EarthLifeSciences.STERILE.get(), sterile);
        }
    }
}
