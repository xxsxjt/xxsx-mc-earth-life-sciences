package com.xxsx.earth.life.client;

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
        modBus.addListener(EarthLifeSciencesClient::registerFluidModels);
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
