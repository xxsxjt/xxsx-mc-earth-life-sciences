package com.xxsx.earth.life.integration.jei;

import com.xxsx.earth.life.EarthLifeSciences;
import com.xxsx.earth.life.LifeLabRecipeCatalog;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class LifeSciencesJeiPlugin implements IModPlugin {
    private static final Identifier UID = EarthLifeSciences.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new LifeLabJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(LifeLabJeiCategory.TYPE, LifeLabRecipeCatalog.all());
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.INCUBATOR.get()),
                Component.translatable("jei.earth_life_sciences.info.microbiology").withStyle(ChatFormatting.GREEN)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.FERMENTER.get()),
                Component.translatable("jei.earth_life_sciences.info.microbiology").withStyle(ChatFormatting.GREEN)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.CENTRIFUGE.get()),
                Component.translatable("jei.earth_life_sciences.info.microbiology").withStyle(ChatFormatting.GREEN)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.GENE_SEQUENCER.get()),
                Component.translatable("jei.earth_life_sciences.info.genetics").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.SEED_BANK.get()),
                Component.translatable("jei.earth_life_sciences.info.genetics").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.BREEDING_STATION.get()),
                Component.translatable("jei.earth_life_sciences.info.genetics").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.PCR_CYCLER.get()),
                Component.translatable("jei.earth_life_sciences.info.genetics").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.GENE_EDITOR.get()),
                Component.translatable("jei.earth_life_sciences.info.genetics").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.CLINIC_DESK.get()),
                Component.translatable("jei.earth_life_sciences.info.clinical").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.IV_STAND.get()),
                Component.translatable("jei.earth_life_sciences.info.clinical").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.XRAY_MACHINE.get()),
                Component.translatable("jei.earth_life_sciences.info.clinical").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthLifeSciences.ANESTHESIA_MACHINE.get()),
                Component.translatable("jei.earth_life_sciences.info.clinical").withStyle(ChatFormatting.GOLD)
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.INCUBATOR.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.FERMENTER.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.CENTRIFUGE.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.GENE_SEQUENCER.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.BREEDING_STATION.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.PCR_CYCLER.get());
        registration.addCraftingStation(LifeLabJeiCategory.TYPE, EarthLifeSciences.GENE_EDITOR.get());
    }
}
