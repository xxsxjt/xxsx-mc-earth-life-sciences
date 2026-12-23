package com.xxsx.earth.life.client;

import com.xxsx.earth.life.EarthLifeSciences;
import com.xxsx.earth.life.LifeDeviceMechanics;
import com.xxsx.earth.life.LifeMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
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
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (LifeDeviceMechanics.DeviceSpec spec : LifeDeviceMechanics.allDevices()) {
            if (spec.blockId().equals(itemId)) {
                event.getToolTip().add(Component.translatable(spec.roleKey()).withStyle(ChatFormatting.AQUA));
                event.getToolTip().add(Component.translatable(spec.sneakActionKey()).withStyle(ChatFormatting.GREEN));
                event.getToolTip().add(Component.translatable("tooltip.earth_life_sciences.powered_automation").withStyle(ChatFormatting.GRAY));
                return;
            }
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
        private static final int GUIDE_W = 132;
        private static final int GUIDE_H = 166;
        private static final int ROWS_PER_PAGE = 5;

        private boolean guideOpen = false;
        private boolean showAllGuide = false;
        private int guidePage = 0;

        private Button guideToggleBtn;
        private Button guideModeBtn;
        private Button guidePrevBtn;
        private Button guideNextBtn;

        public LifeMachineScreen(LifeMenus menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        private int guidePanelX() {
            return LifeDeviceMechanics.computeGuidePanelX(this.leftPos, this.imageWidth, GUIDE_W, this.width);
        }

        @Override
        protected void init() {
            super.init();
            int gx = guidePanelX();
            int gy = this.topPos;

            this.guideToggleBtn = this.addRenderableWidget(Button.builder(Component.literal("?"), btn -> {
                this.guideOpen = !this.guideOpen;
                this.guidePage = 0;
                updateGuideButtons();
            }).bounds(this.leftPos + 154, this.topPos + 3, 16, 16).build());

            this.guideModeBtn = this.addRenderableWidget(Button.builder(
                    Component.translatable("gui.earth_life_sciences.guide.mode_station"), btn -> {
                        this.showAllGuide = !this.showAllGuide;
                        this.guidePage = 0;
                        updateGuideButtons();
                    }).bounds(gx + 6, gy + 18, 60, 14).build());

            this.guidePrevBtn = this.addRenderableWidget(Button.builder(Component.literal("<"), btn -> {
                if (this.guidePage > 0) this.guidePage--;
                updateGuideButtons();
            }).bounds(gx + 82, gy + 18, 18, 14).build());

            this.guideNextBtn = this.addRenderableWidget(Button.builder(Component.literal(">"), btn -> {
                int maxPage = Math.max(0, (currentGuideEntries().size() - 1) / ROWS_PER_PAGE);
                if (this.guidePage < maxPage) this.guidePage++;
                updateGuideButtons();
            }).bounds(gx + 104, gy + 18, 18, 14).build());

            updateGuideButtons();
        }

        private List<LifeDeviceMechanics.GuideEntry> currentGuideEntries() {
            if (showAllGuide) {
                return LifeDeviceMechanics.guideEntries();
            }
            LifeDeviceMechanics.DeviceSpec spec = LifeDeviceMechanics.deviceById(this.menu.deviceKindId());
            return LifeDeviceMechanics.guideEntriesForStation(spec.blockId());
        }

        private void updateGuideButtons() {
            if (guideModeBtn != null) {
                guideModeBtn.visible = guideOpen;
                guideModeBtn.setMessage(Component.translatable(showAllGuide
                        ? "gui.earth_life_sciences.guide.mode_all"
                        : "gui.earth_life_sciences.guide.mode_station"));
            }
            int totalPages = Math.max(1, (currentGuideEntries().size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
            if (guidePage >= totalPages) guidePage = totalPages - 1;
            if (guidePrevBtn != null) {
                guidePrevBtn.visible = guideOpen;
                guidePrevBtn.active = guidePage > 0;
            }
            if (guideNextBtn != null) {
                guideNextBtn.visible = guideOpen;
                guideNextBtn.active = guidePage < totalPages - 1;
            }
        }

        private static ItemStack resolveStack(String itemId, int count) {
            Identifier rl = Identifier.tryParse(itemId);
            if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) return ItemStack.EMPTY;
            Item item = BuiltInRegistries.ITEM.getValue(rl);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
        }

        private Component formatTelemetryBadge() {
            int devId = this.menu.deviceKindId();
            int aux = this.menu.auxMetric();
            return switch (devId) {
                case LifeDeviceMechanics.DEVICE_INCUBATOR -> Component.translatable(
                        aux >= 315 ? "gui.earth_life_sciences.telemetry.incubator_vaccine" : "gui.earth_life_sciences.telemetry.incubator_culture", aux);
                case LifeDeviceMechanics.DEVICE_FERMENTER -> Component.translatable("gui.earth_life_sciences.telemetry.fermenter", aux);
                case LifeDeviceMechanics.DEVICE_CENTRIFUGE -> Component.translatable("gui.earth_life_sciences.telemetry.centrifuge", aux);
                case LifeDeviceMechanics.DEVICE_GENE_SEQUENCER -> Component.translatable("gui.earth_life_sciences.telemetry.gene_sequencer", aux);
                case LifeDeviceMechanics.DEVICE_BREEDING_STATION -> Component.translatable("gui.earth_life_sciences.telemetry.breeding_station", aux);
                case LifeDeviceMechanics.DEVICE_SEED_BANK -> Component.translatable("gui.earth_life_sciences.telemetry.seed_bank", aux);
                case LifeDeviceMechanics.DEVICE_PCR_CYCLER -> {
                    String trait = LifeDeviceMechanics.pcrTraitByIndex(aux);
                    yield Component.translatable("gui.earth_life_sciences.telemetry.pcr_cycler",
                            Component.translatable("gui.earth_life_sciences.trait." + trait));
                }
                case LifeDeviceMechanics.DEVICE_GENE_EDITOR -> Component.translatable("gui.earth_life_sciences.telemetry.gene_editor", aux);
                case LifeDeviceMechanics.DEVICE_CLINIC_DESK -> Component.translatable("gui.earth_life_sciences.telemetry.clinic_desk", aux);
                default -> Component.literal(String.valueOf(aux));
            };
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

            // Side-docked textured [?] 16x16 visual guide drawer (default closed, flip & viewport-clamped)
            if (guideOpen) {
                int gx = guidePanelX();
                int gy = this.topPos;
                // Sample textured frosted panel cleanly from the 256x256 atlas (left 126px + right 6px border)
                g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                        gx, gy, 0.0F, 0.0F, GUIDE_W - 6, GUIDE_H, 256, 256);
                g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                        gx + GUIDE_W - 6, gy, 170.0F, 0.0F, 6, GUIDE_H, 256, 256);

                List<LifeDeviceMechanics.GuideEntry> entries = currentGuideEntries();
                int totalPages = Math.max(1, (entries.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
                Component hdr = Component.translatable("gui.earth_life_sciences.guide.header", guidePage + 1, totalPages);
                g.text(this.font, hdr, gx + 7, gy + 6, 0xFF1F4E46, false);

                int start = guidePage * ROWS_PER_PAGE;
                int end = Math.min(entries.size(), start + ROWS_PER_PAGE);
                for (int i = start; i < end; i++) {
                    LifeDeviceMechanics.GuideEntry e = entries.get(i);
                    int ry = gy + 36 + (i - start) * 24;
                    List<String> ins = e.inputIds();
                    for (int k = 0; k < Math.min(3, ins.size()); k++) {
                        int ix = gx + 7 + k * 20;
                        g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                                ix - 1, ry + 1, 176.0F, 16.0F, 18, 18, 256, 256);
                        ItemStack is = resolveStack(ins.get(k), 1);
                        if (!is.isEmpty()) {
                            g.item(is, ix, ry + 2);
                            g.itemDecorations(this.font, is, ix, ry + 2);
                        }
                    }
                    g.text(this.font, "->", gx + 70, ry + 6, 0xFF2D6B5E, false);
                    int ox = gx + 86;
                    g.blit(RenderPipelines.GUI_TEXTURED, MACHINE_GUI_TEXTURE,
                            ox - 1, ry + 1, 176.0F, 16.0F, 18, 18, 256, 256);
                    ItemStack os = resolveStack(e.outputId(), e.outputCount());
                    if (!os.isEmpty()) {
                        g.item(os, ox, ry + 2);
                        g.itemDecorations(this.font, os, ox, ry + 2);
                    }
                    int sx = gx + 108;
                    ItemStack stationStack = resolveStack(e.stationId(), 1);
                    if (!stationStack.isEmpty()) {
                        g.item(stationStack, sx, ry + 2);
                    }
                }
            }
        }

        @Override
        protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
            super.extractLabels(g, mouseX, mouseY);
            // Compact live telemetry readout in top-right header (to the left of [?])
            Component telemetry = formatTelemetryBadge();
            String tStr = this.font.plainSubstrByWidth(telemetry.getString(), 68);
            g.text(this.font, tStr, 84, 7, 0xFF1A5E52, false);

            // Compact machine fault / state line neatly above player inventory
            int fault = this.menu.faultCode();
            Component status = Component.translatable(LifeDeviceMechanics.faultLangKey(fault));
            int color = switch (fault) {
                case LifeDeviceMechanics.FAULT_RUNNING -> 0xFF1A7A4C;
                case LifeDeviceMechanics.FAULT_IDLE -> 0xFF4A5A56;
                default -> 0xFFB83B2A;
            };
            String sStr = this.font.plainSubstrByWidth(status.getString(), 116);
            g.text(this.font, sStr, 8, 72, color, false);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            super.extractRenderState(g, mouseX, mouseY, partialTick);
            LifeDeviceMechanics.DeviceSpec spec = LifeDeviceMechanics.deviceById(this.menu.deviceKindId());

            // 1. Progress bar tooltip
            if (this.isHovering(128, 30, 38, 8, mouseX, mouseY)) {
                int pct = Math.min(100, (int) (100.0F * this.menu.progress() / Math.max(1, this.menu.maxProgress())));
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_life_sciences.progress_tooltip", pct).withStyle(ChatFormatting.GREEN),
                        Component.translatable(LifeDeviceMechanics.faultLangKey(this.menu.faultCode())).withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            }
            // 2. Energy bar tooltip
            else if (this.isHovering(128, 50, 38, 8, mouseX, mouseY)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_life_sciences.energy_tooltip",
                                this.menu.energy(), this.menu.maxEnergy()).withStyle(ChatFormatting.AQUA),
                        Component.translatable("tooltip.earth_life_sciences.powered_automation").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            }
            // 3. Telemetry badge hover tooltip (explains device-specific mechanic + Sneak+RC control)
            else if (this.isHovering(82, 5, 70, 11, mouseX, mouseY)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        formatTelemetryBadge().copy().withStyle(ChatFormatting.AQUA),
                        Component.translatable(spec.roleKey()).withStyle(ChatFormatting.WHITE),
                        Component.translatable(spec.sneakActionKey()).withStyle(ChatFormatting.GREEN)
                ), mouseX, mouseY);
            }
            // 4. [?] Guide button tooltip
            else if (this.isHovering(154, 3, 16, 16, mouseX, mouseY)) {
                g.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.earth_life_sciences.guide.tooltip").withStyle(ChatFormatting.GOLD),
                        Component.translatable("gui.earth_life_sciences.guide.tooltip_sub").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            }
            // 5. Empty input/output slot tooltips
            else if (this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.hoveredSlot.index < this.menu.slotCount()) {
                if (this.menu.isOutputSlot(this.hoveredSlot.index)) {
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable("gui.earth_life_sciences.slot.output_title").withStyle(ChatFormatting.GREEN),
                            Component.translatable("gui.earth_life_sciences.slot.output_hint").withStyle(ChatFormatting.GRAY)
                    ), mouseX, mouseY);
                } else {
                    g.setComponentTooltipForNextFrame(this.font, List.of(
                            Component.translatable("gui.earth_life_sciences.slot.input_title").withStyle(ChatFormatting.AQUA),
                            Component.translatable("gui.earth_life_sciences.slot.input_hint").withStyle(ChatFormatting.GRAY)
                    ), mouseX, mouseY);
                }
            }
            // 6. Side-docked [?] 16x16 guide tooltips
            else if (guideOpen) {
                renderGuideTooltips(g, mouseX, mouseY);
            }
            this.extractTooltip(g, mouseX, mouseY);
        }

        private void renderGuideTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
            int gx = guidePanelX();
            int gy = this.topPos;
            if (mouseX < gx || mouseX > gx + GUIDE_W || mouseY < gy + 36 || mouseY > gy + GUIDE_H) return;
            List<LifeDeviceMechanics.GuideEntry> entries = currentGuideEntries();
            int start = guidePage * ROWS_PER_PAGE;
            int end = Math.min(entries.size(), start + ROWS_PER_PAGE);
            for (int i = start; i < end; i++) {
                LifeDeviceMechanics.GuideEntry e = entries.get(i);
                int ry = gy + 36 + (i - start) * 24;
                if (mouseY < ry || mouseY > ry + 21) continue;
                List<String> ins = e.inputIds();
                for (int k = 0; k < Math.min(3, ins.size()); k++) {
                    int ix = gx + 7 + k * 20;
                    if (mouseX >= ix && mouseX <= ix + 16 && mouseY >= ry + 2 && mouseY <= ry + 18) {
                        ItemStack is = resolveStack(ins.get(k), 1);
                        if (!is.isEmpty()) {
                            g.setComponentTooltipForNextFrame(this.font, List.of(
                                    is.getHoverName().copy().withStyle(ChatFormatting.WHITE),
                                    Component.translatable("gui.earth_life_sciences.guide.input_tag").withStyle(ChatFormatting.GRAY)
                            ), mouseX, mouseY);
                            return;
                        }
                    }
                }
                ItemStack os = resolveStack(e.outputId(), e.outputCount());
                ItemStack st = resolveStack(e.stationId(), 1);
                List<Component> lines = new ArrayList<>();
                if (!os.isEmpty()) {
                    lines.add(os.getHoverName().copy().append(e.outputCount() > 1 ? " x" + e.outputCount() : "").withStyle(ChatFormatting.GOLD));
                }
                if (!st.isEmpty()) {
                    lines.add(Component.translatable("gui.earth_life_sciences.guide.station", st.getHoverName()).withStyle(ChatFormatting.AQUA));
                }
                lines.add(Component.translatable(e.tipKey()).withStyle(ChatFormatting.GRAY));
                g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
                return;
            }
        }
    }
}
