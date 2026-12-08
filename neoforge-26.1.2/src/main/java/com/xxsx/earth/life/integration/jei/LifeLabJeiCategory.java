package com.xxsx.earth.life.integration.jei;

import com.xxsx.earth.life.EarthLifeSciences;
import com.xxsx.earth.life.LifeLabRecipeCatalog.IngredientSlot;
import com.xxsx.earth.life.LifeLabRecipeCatalog.LabRecipe;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class LifeLabJeiCategory implements IRecipeCategory<LabRecipe> {
    public static final IRecipeType<LabRecipe> TYPE =
            IRecipeType.create(EarthLifeSciences.MODID, "lab_processing", LabRecipe.class);

    private final IDrawableStatic background;
    private final IDrawable icon;

    public LifeLabJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(172, 64);
        this.icon = guiHelper.createDrawableItemLike(EarthLifeSciences.INCUBATOR.get());
    }

    private static ItemStack stackForId(String id, int count) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
    }

    @Override
    public IRecipeType<LabRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.earth_life_sciences.category.lab");
    }

    @Override
    public int getWidth() {
        return background.getWidth();
    }

    @Override
    public int getHeight() {
        return background.getHeight();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LabRecipe recipe, IFocusGroup focuses) {
        List<IngredientSlot> inputs = recipe.inputs();
        for (int i = 0; i < Math.min(3, inputs.size()); i++) {
            IngredientSlot ing = inputs.get(i);
            builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 22, 18)
                    .add(stackForId(ing.itemId(), ing.count()))
                    .setStandardSlotBackground();
        }
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 82, 18)
                .add(stackForId(recipe.stationId(), 1))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.OUTPUT, 134, 18)
                .add(stackForId(recipe.outputId(), recipe.outputCount()))
                .setOutputSlotBackground();
    }

    @Override
    public void draw(LabRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        String stationKey = "block." + recipe.stationId().replace(':', '.');
        String title = Component.translatable(stationKey).getString();
        if (font.width(title) > 164) {
            title = font.plainSubstrByWidth(title, 160) + "...";
        }
        g.text(font, title, 4, 3, 0xFF56D68B);
        g.text(font, "->", 110, 23, 0xFFFFD98A);
        int seconds = Math.max(1, recipe.ticks() / 20);
        String note = recipe.energyPerTick() + " EOU/t | " + seconds + "s";
        g.text(font, note, 4, 48, 0xFFE6E6E6);
    }
}
