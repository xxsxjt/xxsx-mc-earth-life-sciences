package com.xxsx.earth.life;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

/**
 * Container menus for the 9 GUI-backed blocks in Earth: Life Sciences (v0.9.5).
 * Enforces strict slot-level filtering matching WorldlyContainer hoppers and syncs
 * 7-field live telemetry (progress, maxProgress, energy, maxEnergy, faultCode, deviceId, auxMetric).
 */
@IPNPlayerSideOnly
public class LifeMenus extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;
    private final BlockPos pos;
    private final int slotCount;
    private final int inputLimit;
    private final int fallbackDeviceId;

    public LifeMenus(MenuType<?> type, int containerId, Inventory inventory, int slotCount, int deviceId, RegistryFriendlyByteBuf buf) {
        this(type, containerId, inventory, new SimpleContainer(slotCount), new SimpleContainerData(LifeDeviceMechanics.DATA_COUNT),
                buf != null && buf.readableBytes() >= 8 ? buf.readBlockPos() : BlockPos.ZERO, slotCount, deviceId);
    }

    public LifeMenus(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data, BlockPos pos, int slotCount) {
        this(type, containerId, inventory, container, data, pos, slotCount,
                container instanceof LifeBlockEntities.PoweredMachineBlockEntity pme ? pme.deviceKindId() : LifeDeviceMechanics.DEVICE_INCUBATOR);
    }

    public LifeMenus(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data, BlockPos pos, int slotCount, int deviceId) {
        super(type, containerId);
        checkContainerSize(container, slotCount);
        this.container = container;
        this.data = data;
        this.pos = pos;
        this.slotCount = slotCount;
        this.fallbackDeviceId = deviceId;
        this.inputLimit = (container instanceof LifeBlockEntities.PoweredMachineBlockEntity pme)
                ? Math.min(slotCount, pme.outputSlotStart())
                : defaultInputLimit(deviceId, slotCount);

        for (int i = 0; i < slotCount; i++) {
            final int slotIdx = i;
            int col = i % 3;
            int row = i / 3;
            final boolean isOut = (slotCount > 1 && i >= inputLimit);
            addSlot(new Slot(container, i, 44 + col * 26, 22 + row * 24) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (isOut) return false;
                    if (!super.mayPlace(stack)) return false;
                    if (container instanceof LifeBlockEntities.PoweredMachineBlockEntity) {
                        return container.canPlaceItem(slotIdx, stack);
                    }
                    String itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                    return LifeDeviceMechanics.isValidInputForDevice(deviceId, slotIdx, itemId);
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 84);
        addDataSlots(data);
    }

    private static int defaultInputLimit(int deviceId, int slotCount) {
        return switch (deviceId) {
            case LifeDeviceMechanics.DEVICE_FERMENTER,
                 LifeDeviceMechanics.DEVICE_GENE_SEQUENCER,
                 LifeDeviceMechanics.DEVICE_SEED_BANK,
                 LifeDeviceMechanics.DEVICE_GENE_EDITOR,
                 LifeDeviceMechanics.DEVICE_CLINIC_DESK -> slotCount;
            default -> slotCount >= 2 ? slotCount - 1 : slotCount;
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int playerStart = slotCount;
        int playerEnd = playerStart + 36;
        if (index < slotCount) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            for (int targetIdx = 0; targetIdx < inputLimit; targetIdx++) {
                Slot targetSlot = this.slots.get(targetIdx);
                if (targetSlot.mayPlace(stack) && moveItemStackTo(stack, targetIdx, targetIdx + 1, false)) {
                    moved = true;
                    if (stack.isEmpty()) break;
                }
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    public int progress() {
        return data.getCount() > 0 ? data.get(0) : 0;
    }

    public int maxProgress() {
        return data.getCount() > 1 ? Math.max(1, data.get(1)) : 100;
    }

    public int energy() {
        return data.getCount() > 2 ? data.get(2) : 0;
    }

    public int maxEnergy() {
        return data.getCount() > 3 ? Math.max(1, data.get(3)) : 20000;
    }

    public int faultCode() {
        return data.getCount() > 4 ? data.get(4) : LifeDeviceMechanics.FAULT_IDLE;
    }

    public int deviceKindId() {
        if (data.getCount() > 5) {
            int synced = data.get(5);
            if (synced >= 0 && synced < LifeDeviceMechanics.allDevices().size()) {
                return synced;
            }
        }
        return fallbackDeviceId;
    }

    public int auxMetric() {
        return data.getCount() > 6 ? data.get(6) : 0;
    }

    public boolean isOutputSlot(int index) {
        return slotCount > 1 && index >= inputLimit;
    }

    public int inputLimit() {
        return inputLimit;
    }

    public BlockPos pos() {
        return pos;
    }

    public int slotCount() {
        return slotCount;
    }

    public static LifeMenus createIncubator(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.INCUBATOR_MENU.get(), id, inv, 4, LifeDeviceMechanics.DEVICE_INCUBATOR, buf);
    }

    public static LifeMenus createFermenter(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.FERMENTER_MENU.get(), id, inv, 3, LifeDeviceMechanics.DEVICE_FERMENTER, buf);
    }

    public static LifeMenus createCentrifuge(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.CENTRIFUGE_MENU.get(), id, inv, 2, LifeDeviceMechanics.DEVICE_CENTRIFUGE, buf);
    }

    public static LifeMenus createGeneSequencer(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.GENE_SEQUENCER_MENU.get(), id, inv, 1, LifeDeviceMechanics.DEVICE_GENE_SEQUENCER, buf);
    }

    public static LifeMenus createBreedingStation(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.BREEDING_STATION_MENU.get(), id, inv, 4, LifeDeviceMechanics.DEVICE_BREEDING_STATION, buf);
    }

    public static LifeMenus createSeedBank(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.SEED_BANK_MENU.get(), id, inv, 2, LifeDeviceMechanics.DEVICE_SEED_BANK, buf);
    }

    public static LifeMenus createPcrCycler(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.PCR_CYCLER_MENU.get(), id, inv, 3, LifeDeviceMechanics.DEVICE_PCR_CYCLER, buf);
    }

    public static LifeMenus createGeneEditor(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.GENE_EDITOR_MENU.get(), id, inv, 2, LifeDeviceMechanics.DEVICE_GENE_EDITOR, buf);
    }

    public static LifeMenus createClinicDesk(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new LifeMenus(EarthLifeSciences.CLINIC_DESK_MENU.get(), id, inv, 6, LifeDeviceMechanics.DEVICE_CLINIC_DESK, buf);
    }
}
