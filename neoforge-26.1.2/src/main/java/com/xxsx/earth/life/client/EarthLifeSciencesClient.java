package com.xxsx.earth.life.client;

import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.xxsx.earth.life.EarthLifeSciences;
import com.xxsx.earth.life.LifeMenus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

public final class EarthLifeSciencesClient {
    public static final Identifier MACHINE_GUI_TEXTURE =
            EarthLifeSciences.id("textures/gui/life_machine_gui.png");

    private EarthLifeSciencesClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EarthLifeSciencesClient::registerScreens);
        modBus.addListener(EarthLifeSciencesClient::registerRenderers);
        NeoForge.EVENT_BUS.addListener(EarthLifeSciencesClient::onItemTooltip);
        modBus.addListener(EarthLifeSciencesClient::registerFluidModels);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(EarthLifeSciences.INCUBATOR_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.FERMENTER_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.CENTRIFUGE_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.GENE_SEQUENCER_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.BREEDING_STATION_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.SEED_BANK_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.PCR_CYCLER_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.GENE_EDITOR_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.XRAY_MACHINE_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.IV_STAND_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.ANESTHESIA_MACHINE_BE.get(), LifeMachineBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthLifeSciences.CLINIC_DESK_BE.get(), LifeMachineBlockEntityRenderer::new);
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (stack.is(EarthLifeSciences.CLINIC_DESK.get().asItem()) || stack.is(EarthLifeSciences.ANESTHESIA_MACHINE.get().asItem()) || stack.is(EarthLifeSciences.XRAY_MACHINE.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.clinical_triage").withStyle(ChatFormatting.GREEN));
        } else if (stack.is(EarthLifeSciences.INCUBATOR.get().asItem()) || stack.is(EarthLifeSciences.FERMENTER.get().asItem()) || stack.is(EarthLifeSciences.BREEDING_STATION.get().asItem()) || stack.is(EarthLifeSciences.SEED_BANK.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.bio_growth_pulse").withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.powered_automation").withStyle(ChatFormatting.GRAY));
        } else if (stack.is(EarthLifeSciences.CENTRIFUGE.get().asItem()) || stack.is(EarthLifeSciences.GENE_SEQUENCER.get().asItem()) || stack.is(EarthLifeSciences.PCR_CYCLER.get().asItem()) || stack.is(EarthLifeSciences.GENE_EDITOR.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.powered_automation").withStyle(ChatFormatting.AQUA));
        } else if (stack.is(EarthLifeSciences.IV_STAND.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.iv_stand").withStyle(ChatFormatting.GREEN));
        }
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EarthLifeSciences.INCUBATOR_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.FERMENTER_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.CENTRIFUGE_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.GENE_SEQUENCER_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.BREEDING_STATION_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.SEED_BANK_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.PCR_CYCLER_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.GENE_EDITOR_MENU.get(), LifeMachineScreen::new);
        event.register(EarthLifeSciences.CLINIC_DESK_MENU.get(), LifeMachineScreen::new);
    }

    private static void registerFluidModels(RegisterFluidModelsEvent event) {
        FluidModel.Unbaked model = new FluidModel.Unbaked(
                new Material(EarthLifeSciences.id("block/fermentation_broth_still")),
                new Material(EarthLifeSciences.id("block/fermentation_broth_flow")),
                null,
                null);
        event.register(model, EarthLifeSciences.FERMENTATION_BROTH_SOURCE.get(), EarthLifeSciences.FERMENTATION_BROTH_FLOWING.get());
    }

    @IPNPlayerSideOnly
    public static final class LifeMachineScreen extends AbstractContainerScreen<LifeMenus> {
        public LifeMachineScreen(LifeMenus menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractBackground(g, mouseX, mouseY, delta);
            // Main 176x166 Vanilla+ frosted clinical-botanical container background
            g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                    leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

            // Render crisp 18x18 recessed Vanilla slot frames for this machine's active slots
            int count = menu.slotCount();
            for (int i = 0; i < count; i++) {
                int col = i % 3;
                int row = i / 3;
                int sx = leftPos + 44 + col * 26 - 1;
                int sy = topPos + 22 + row * 24 - 1;
                g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                        sx, sy, 176.0F, 16.0F, 18, 18, 256, 256);
            }

            // Animated emerald progress bar inside recessed track (129, 31, 36x6)
            int progW = Math.min(36, Math.max(0, (int) (36.0F * menu.progress() / Math.max(1, menu.maxProgress()))));
            if (progW > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                        leftPos + 129, topPos + 31, 176.0F, 0.0F, progW, 6, 256, 256);
            }

            // Animated crimson-copper EOU power bar inside recessed track (129, 51, 36x6)
            int enW = Math.min(36, Math.max(0, (int) (36.0F * menu.energy() / Math.max(1, menu.maxEnergy()))));
            if (enW > 0) {
                g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                        leftPos + 129, topPos + 51, 176.0F, 8.0F, enW, 6, 256, 256);
            }
        }
    }
}
