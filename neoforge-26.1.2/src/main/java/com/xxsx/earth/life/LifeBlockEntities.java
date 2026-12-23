package com.xxsx.earth.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.xxsx.earth.core.component.EarthCoreComponents;
import com.xxsx.earth.core.component.MaterialBatch;
import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyStorage;
import com.xxsx.earth.core.energy.EnergyTransferResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * All 12 BlockEntities for Earth: Life Sciences (v0.9.5).
 * Each device implements distinct closed-loop gameplay mechanics, strict WorldlyContainer
 * hopper filtering, physical direct feeding, and 7-field GUI telemetry.
 */
public final class LifeBlockEntities {

    private LifeBlockEntities() {
    }

    /** Common powered container machine base implementing ElectricEnergyStorage & strict WorldlyContainer. */
    public abstract static class PoweredMachineBlockEntity extends BaseContainerBlockEntity implements EnergyStorage, WorldlyContainer {
        protected NonNullList<ItemStack> items;
        protected int progress;
        protected int maxProgress;
        protected int energyStored;
        protected int maxEnergy;
        protected String fault = "";
        protected boolean lastActive = false;

        public abstract int deviceKindId();

        public int auxMetric() {
            return 0;
        }

        public int outputSlotStart() {
            return items.size() <= 1 ? 0 : items.size() - 1;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            if (index < 0 || index >= items.size() || stack == null || stack.isEmpty()) {
                return false;
            }
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            return LifeDeviceMechanics.isValidInputForDevice(deviceKindId(), index, itemId);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            int n = items.size();
            if (n <= 1) return new int[]{0};
            int outStart = outputSlotStart();
            if (side == Direction.DOWN) {
                if (outStart >= n) return new int[0];
                int[] out = new int[n - outStart];
                for (int i = 0; i < out.length; i++) out[i] = outStart + i;
                return out;
            }
            int inCount = Math.min(n, outStart);
            int[] in = new int[inCount];
            for (int i = 0; i < inCount; i++) in[i] = i;
            return in;
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
            int inLimit = items.size() <= 1 ? 1 : outputSlotStart();
            return direction != Direction.DOWN && index >= 0 && index < inLimit && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index >= outputSlotStart();
        }

        /** Physical direct feeding from player right-click: inserts 1 item into the first matching input slot. */
        public boolean tryDirectFeed(ItemStack held) {
            if (held == null || held.isEmpty()) {
                return false;
            }
            int inLimit = items.size() <= 1 ? items.size() : Math.min(items.size(), outputSlotStart());
            for (int i = 0; i < inLimit; i++) {
                if (!canPlaceItem(i, held)) {
                    continue;
                }
                ItemStack existing = items.get(i);
                if (existing.isEmpty()) {
                    items.set(i, held.split(1));
                    setChanged();
                    syncToClient();
                    return true;
                }
                if (ItemStack.isSameItemSameComponents(existing, held) && existing.getCount() < existing.getMaxStackSize()) {
                    existing.grow(1);
                    held.shrink(1);
                    setChanged();
                    syncToClient();
                    return true;
                }
            }
            return false;
        }

        public ItemStack getDisplayItem() {
            for (ItemStack s : items) {
                if (!s.isEmpty()) return s;
            }
            return ItemStack.EMPTY;
        }

        public int getProgressValue() {
            return progress;
        }

        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (level != null && !level.isClientSide()) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        protected final ContainerData data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> progress;
                    case 1 -> maxProgress;
                    case 2 -> energyStored;
                    case 3 -> maxEnergy;
                    case 4 -> LifeDeviceMechanics.encodeFault(fault, lastActive);
                    case 5 -> deviceKindId();
                    case 6 -> auxMetric();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> progress = value;
                    case 1 -> maxProgress = value;
                    case 2 -> energyStored = value;
                    case 3 -> maxEnergy = value;
                }
            }

            @Override
            public int getCount() {
                return LifeDeviceMechanics.DATA_COUNT;
            }
        };

        protected PoweredMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, int maxProg, int maxEn) {
            super(type, pos, state);
            this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
            this.maxProgress = maxProg;
            this.maxEnergy = maxEn;
        }

        protected void pullNetworkEnergy(Level level, BlockPos pos, int pullRate) {
            if (level == null || pullRate <= 0 || energyStored >= maxEnergy) return;
            long remaining = Math.min(pullRate, maxEnergy - energyStored);
            for (Direction dir : Direction.values()) {
                if (remaining <= 0L) break;
                BlockEntity adj = level.getBlockEntity(pos.relative(dir));
                if (adj instanceof EnergyStorage src && src != this
                        && LifeDeviceMechanics.canPullElectricalSource(
                                src.canExtract(), src.energyTypeId(), EnergyRegistry.ELECTRICAL_CHARGE_ID)) {
                    EnergyTransferResult res = EarthCoreApi.energyTransfer().transferDirect(src, this, remaining, false);
                    if (res.allowed() && res.targetInserted() > 0L) {
                        remaining -= res.targetInserted();
                    }
                }
            }
        }

        protected boolean consumeEnergy(Level level, BlockPos pos, int eou) {
            if (eou <= 0) return true;
            pullNetworkEnergy(level, pos, Math.max(eou * 4, 64));
            if (energyStored >= eou) {
                energyStored -= eou;
                setChanged();
                return true;
            }
            return false;
        }

        protected void updateBlockFlags(Level level, BlockPos pos, BlockState state, boolean active, boolean hasFault) {
            this.lastActive = active;
            if (state.hasProperty(LifeBlocks.MachineBlock.ACTIVE) && state.hasProperty(LifeBlocks.MachineBlock.FAULT)) {
                if (state.getValue(LifeBlocks.MachineBlock.ACTIVE) != active
                        || state.getValue(LifeBlocks.MachineBlock.FAULT) != hasFault) {
                    level.setBlock(pos, state.setValue(LifeBlocks.MachineBlock.ACTIVE, active)
                            .setValue(LifeBlocks.MachineBlock.FAULT, hasFault), Block.UPDATE_ALL);
                }
            }
        }

        public String fault() {
            return fault;
        }

        public void setFaultCode(String code) {
            String c = code == null ? "" : code;
            if (!this.fault.equals(c)) {
                this.fault = c;
                setChanged();
            }
        }

        @Override
        public String energyTypeId() {
            return EnergyRegistry.ELECTRICAL_CHARGE_ID;
        }

        @Override
        public long stored() {
            return energyStored;
        }

        @Override
        public long capacity() {
            return maxEnergy;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public long insert(long maxAmount, boolean simulate) {
            if (maxAmount <= 0L) return 0L;
            return receiveEnergy((int) Math.min(Integer.MAX_VALUE, maxAmount), simulate);
        }

        @Override
        public long extract(long maxAmount, boolean simulate) {
            return 0L;
        }

        public int getEnergyStored() {
            return energyStored;
        }

        public int getEnergyCapacity() {
            return maxEnergy;
        }

        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = Math.max(0, Math.min(amount, maxEnergy - energyStored));
            if (!simulate && accepted > 0) {
                energyStored += accepted;
                setChanged();
            }
            return accepted;
        }

        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getContainerSize() {
            return items.size();
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
            output.putInt("progress", progress);
            output.putInt("energy_stored", energyStored);
            output.putString("fault", fault == null ? "" : fault);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, items);
            progress = Math.max(0, input.getIntOr("progress", 0));
            energyStored = Math.max(0, Math.min(maxEnergy, input.getIntOr("energy_stored", 0)));
            fault = input.getStringOr("fault", "");
        }
    }

    /** 1. Incubator: 310 K isolation/subculture vs 318 K attenuated vaccine dual-temp chamber. */
    public static final class IncubatorBlockEntity extends PoweredMachineBlockEntity {
        private int temperatureK = 310;
        private int sterileBoostTicks = 0;

        public IncubatorBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.INCUBATOR_BE.get(), pos, state, 4, LifeScienceMath.INCUBATE_TICKS, 20000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_INCUBATOR;
        }

        @Override
        public int auxMetric() {
            return temperatureK;
        }

        public int temperatureK() {
            return temperatureK;
        }

        public void setTemperatureK(int tempK) {
            this.temperatureK = Math.max(293, Math.min(318, tempK));
            setChanged();
            syncToClient();
        }

        public int toggleTemperatureMode() {
            this.temperatureK = LifeDeviceMechanics.toggleIncubatorTempK(this.temperatureK);
            this.sterileBoostTicks = 600;
            setChanged();
            syncToClient();
            return this.temperatureK;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity be) {
            int prevProgress = be.progress;
            int prevBoost = be.sterileBoostTicks;
            if (be.sterileBoostTicks > 0) be.sterileBoostTicks--;
            ItemStack dish = be.items.get(0);
            ItemStack med = be.items.get(1);
            ItemStack in = be.items.get(2);
            ItemStack out = be.items.get(3);
            boolean vaccineMode = be.temperatureK == 318 && in.is(EarthLifeSciences.PURE_CULTURE.get());
            boolean validInput = !med.isEmpty() && med.is(EarthLifeSciences.CULTURE_MEDIUM.get())
                    && (vaccineMode || (!dish.isEmpty() && dish.is(EarthLifeSciences.PETRI_DISH.get())))
                    && (in.is(EarthLifeSciences.MICROBE_SAMPLE.get()) || in.is(EarthLifeSciences.PURE_CULTURE.get()));
            if (!validInput) {
                be.progress = 0;
                be.setFaultCode("no_input");
                be.updateBlockFlags(level, pos, state, false, false);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevBoost, be.sterileBoostTicks)) {
                    be.setChanged();
                }
                return;
            }
            if (!out.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("output_full");
                be.updateBlockFlags(level, pos, state, false, true);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevBoost, be.sterileBoostTicks)) {
                    be.setChanged();
                }
                return;
            }
            if (!vaccineMode && Math.abs(be.temperatureK - 310) > 5) {
                be.setFaultCode("temperature_out_of_range");
                be.updateBlockFlags(level, pos, state, false, true);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevBoost, be.sterileBoostTicks)) {
                    be.setChanged();
                }
                return;
            }
            if (!be.consumeEnergy(level, pos, 2)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevBoost, be.sterileBoostTicks)) {
                    be.setChanged();
                }
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(be.sterileBoostTicks, 0, 100);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= LifeScienceMath.INCUBATE_TICKS) {
                be.progress = 0;
                be.finishIncubation(level);
            }
            be.setChanged();
        }

        private void finishIncubation(Level level) {
            ItemStack dish = items.get(0);
            ItemStack med = items.get(1);
            ItemStack in = items.get(2);
            LifeComponents.StrainComponent strain = in.getOrDefault(EarthLifeSciences.STRAIN.get(), LifeComponents.StrainComponent.DEFAULT);
            if (temperatureK == 318 && in.is(EarthLifeSciences.PURE_CULTURE.get())
                    && ("clostridium".equals(strain.species()) || "escherichia".equals(strain.species()))) {
                String target = "clostridium".equals(strain.species()) ? "tetanus" : "dysentery";
                in.shrink(1);
                med.shrink(1);
                items.set(3, LifeItems.AttenuatedVaccineItem.create(target, 4));
                return;
            }
            boolean dishSterile = LifeLoreIntegration.isSterile(dish) || sterileBoostTicks > 0;
            if (in.is(EarthLifeSciences.PURE_CULTURE.get())) {
                LifeScienceMath.SubcultureResult sub = LifeScienceMath.computeSubculture(strain.purity(), strain.generation(), dishSterile);
                if (!sub.ok()) {
                    setFaultCode(sub.fault());
                    return;
                }
                dish.shrink(1);
                med.shrink(1);
                in.shrink(1);
                ItemStack result = new ItemStack(EarthLifeSciences.PURE_CULTURE.get(), 2);
                result.set(EarthLifeSciences.STRAIN.get(), new LifeComponents.StrainComponent(
                        strain.species(), strain.subtype(), true, sub.purity(), sub.generation(), sub.mixed()));
                items.set(3, result);
                setFaultCode(sub.fault());
                return;
            }
            MaterialBatch batch = med.get(EarthCoreComponents.MATERIAL_BATCH.get());
            LifeGrade medGrade = batch != null ? LifeLoreIntegration.toLifeGrade(batch.grade()) : LifeGrade.COMMON;
            double purity = LifeScienceMath.computeCulturePurity(dishSterile, medGrade, level.getRandom().nextDouble() * 0.10D);
            boolean pure = LifeScienceMath.isCulturePure(purity);
            dish.shrink(1);
            med.shrink(1);
            in.shrink(1);
            ItemStack result = new ItemStack(EarthLifeSciences.PURE_CULTURE.get(), 1);
            result.set(EarthLifeSciences.STRAIN.get(), new LifeComponents.StrainComponent(
                    strain.species(), strain.subtype(), true, purity, 0, !pure));
            items.set(3, result);
            setFaultCode(pure ? "" : "contaminated");
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.incubator");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.INCUBATOR_MENU.get(), id, inv, this, data, worldPosition, 4, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putInt("temperature_k", temperatureK);
            output.putInt("sterile_boost", sterileBoostTicks);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            temperatureK = Math.max(293, Math.min(318, input.getIntOr("temperature_k", 310)));
            sterileBoostTicks = Math.max(0, input.getIntOr("sterile_boost", 0));
        }
    }

    /** 2. Fermenter: live broth tank mB telemetry + sterile aeration boost. */
    public static final class FermenterBlockEntity extends PoweredMachineBlockEntity {
        @Override
        public int outputSlotStart() {
            return items.size();
        }

        private int tankMb;
        private String brothProduct = "";
        private double inoculumPurity = 0.85D;
        private int aerationBoostTicks = 0;

        public FermenterBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.FERMENTER_BE.get(), pos, state, 3, LifeScienceMath.FERMENT_BATCH_TICKS, 60000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_FERMENTER;
        }

        @Override
        public int auxMetric() {
            return tankMb;
        }

        public int tankMb() {
            return tankMb;
        }

        public String brothProduct() {
            return brothProduct;
        }

        public double inoculumPurity() {
            return inoculumPurity;
        }

        public void triggerAerationBoost() {
            this.aerationBoostTicks = 600;
            setChanged();
        }

        public void drainBroth(int mb) {
            tankMb = Math.max(0, tankMb - mb);
            if (tankMb == 0) {
                brothProduct = "";
            }
            setChanged();
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, FermenterBlockEntity be) {
            if (be.aerationBoostTicks > 0) be.aerationBoostTicks--;
            ItemStack culture = be.items.get(0);
            ItemStack subA = be.items.get(1);
            ItemStack subB = be.items.get(2);
            if (culture.isEmpty() || !culture.is(EarthLifeSciences.PURE_CULTURE.get()) || subA.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("no_input");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            LifeComponents.StrainComponent strain = culture.getOrDefault(EarthLifeSciences.STRAIN.get(), LifeComponents.StrainComponent.DEFAULT);
            String product = resolveFermentProduct(strain, subA, subB);
            if (product.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("no_input");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            if (be.tankMb >= LifeScienceMath.FERMENTER_TANK_MB
                    || (!be.brothProduct.isEmpty() && !be.brothProduct.equals(product))) {
                be.setFaultCode("tank_full");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (!be.consumeEnergy(level, pos, 6)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(be.aerationBoostTicks, 0, 100);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= LifeScienceMath.FERMENT_BATCH_TICKS) {
                be.progress = 0;
                LifeScienceMath.FermentBatchResult batch = LifeScienceMath.computeFermentBatch(strain.purity());
                be.brothProduct = product;
                be.inoculumPurity = strain.purity();
                be.tankMb = Math.min(LifeScienceMath.FERMENTER_TANK_MB, be.tankMb + batch.brothMb());
                culture.shrink(1);
                subA.shrink(Math.min(4, subA.getCount()));
                be.setFaultCode(batch.fault());
            }
            be.setChanged();
        }

        private static String resolveFermentProduct(LifeComponents.StrainComponent strain, ItemStack subA, ItemStack subB) {
            if (subA.isEmpty()) {
                return "";
            }
            return switch (strain.species()) {
                case "penicillium" -> "penicillin";
                case "streptomyces" -> "none".equals(strain.subtype()) ? "streptomycin" : strain.subtype();
                case "saccharomyces" -> "ethanol";
                case "lactobacillus" -> "yogurt";
                case "aspergillus", "bacillus" -> "enzyme";
                default -> "";
            };
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.fermenter");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.FERMENTER_MENU.get(), id, inv, this, data, worldPosition, 3, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putInt("tank_mb", tankMb);
            output.putString("broth_product", brothProduct == null ? "" : brothProduct);
            output.putDouble("inoculum_purity", inoculumPurity);
            output.putInt("aeration_boost", aerationBoostTicks);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            tankMb = Math.max(0, Math.min(LifeScienceMath.FERMENTER_TANK_MB, input.getIntOr("tank_mb", 0)));
            brothProduct = input.getStringOr("broth_product", "");
            inoculumPurity = Math.max(0.0D, Math.min(1.0D, input.getDoubleOr("inoculum_purity", 0.85D)));
            aerationBoostTicks = Math.max(0, input.getIntOr("aeration_boost", 0));
        }
    }

    /** 3. Centrifuge: high-speed rotor RPM ramp (0..15000 RPM) accelerating broth purification. */
    public static final class CentrifugeBlockEntity extends PoweredMachineBlockEntity {
        private int rotorRpm = 0;

        public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.CENTRIFUGE_BE.get(), pos, state, 2, 400, 20000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_CENTRIFUGE;
        }

        @Override
        public int auxMetric() {
            return rotorRpm;
        }

        public int triggerSpinBoost() {
            this.rotorRpm = Math.min(15000, Math.max(this.rotorRpm + 6000, 12000));
            setChanged();
            return this.rotorRpm;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, CentrifugeBlockEntity be) {
            int prevProgress = be.progress;
            int prevRpm = be.rotorRpm;
            FermenterBlockEntity adjFermenter = findAdjacentFermenter(level, pos);
            if (adjFermenter == null || adjFermenter.tankMb() < LifeScienceMath.CENTRIFUGE_MB_PER_CYCLE) {
                be.progress = 0;
                be.rotorRpm = Math.max(0, be.rotorRpm - 150);
                be.setFaultCode("no_broth");
                be.updateBlockFlags(level, pos, state, false, false);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevRpm, be.rotorRpm)) {
                    be.setChanged();
                }
                return;
            }
            if (!be.items.get(1).isEmpty() && be.items.get(1).getCount() >= be.items.get(1).getMaxStackSize() - 2) {
                be.rotorRpm = Math.max(0, be.rotorRpm - 150);
                be.setFaultCode("output_full");
                be.updateBlockFlags(level, pos, state, false, true);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevRpm, be.rotorRpm)) {
                    be.setChanged();
                }
                return;
            }
            if (!be.consumeEnergy(level, pos, 10)) {
                be.rotorRpm = Math.max(0, be.rotorRpm - 200);
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                if (LifeDeviceMechanics.didProgressOrAuxChange(prevProgress, be.progress, prevRpm, be.rotorRpm)) {
                    be.setChanged();
                }
                return;
            }
            be.rotorRpm = Math.min(15000, be.rotorRpm + 75);
            int step = LifeDeviceMechanics.computeSpeedStep(0, be.rotorRpm, 10000);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= 400) {
                be.progress = 0;
                String product = adjFermenter.brothProduct();
                double inocPurity = adjFermenter.inoculumPurity();
                adjFermenter.drainBroth(LifeScienceMath.CENTRIFUGE_MB_PER_CYCLE);
                ItemStack carbon = be.items.get(0);
                boolean hasCarbon = !carbon.isEmpty()
                        && LifeSurvivalCompat.isCarbonPurifier(BuiltInRegistries.ITEM.getKey(carbon.getItem()).toString());
                if (hasCarbon) {
                    carbon.shrink(1);
                }
                ItemStack produced = be.buildCentrifugeOutput(product, inocPurity, hasCarbon);
                ItemStack outSlot = be.items.get(1);
                if (outSlot.isEmpty()) {
                    be.items.set(1, produced);
                } else if (ItemStack.isSameItemSameComponents(outSlot, produced)) {
                    outSlot.grow(produced.getCount());
                }
            }
            be.setChanged();
        }

        private ItemStack buildCentrifugeOutput(String product, double inocPurity, boolean hasCarbon) {
            if ("enzyme".equals(product)) {
                return new ItemStack(EarthLifeSciences.ENZYME_EXTRACT.get(), 4);
            }
            double purity = LifeScienceMath.computeCentrifugeDrugPurity(inocPurity, hasCarbon);
            Identifier gateNode = "penicillin".equals(product)
                    ? LifeLoreIntegration.NODE_ANTIBIOTICS
                    : LifeLoreIntegration.NODE_BROAD_SPECTRUM;
            boolean knowsNode = LifeLoreIntegration.ownerKnows(this, gateNode);
            boolean knowsMastery = LifeLoreIntegration.ownerKnows(this, LifeLoreIntegration.NODE_MED_MASTERY);
            LifeGrade grade = LifeScienceMath.resolveCentrifugeDrugGrade(purity, knowsNode, knowsMastery);
            Item drugItem = EarthLifeSciences.drugBySlug(product);
            return LifeLoreIntegration.stampPharmaceutical(drugItem, 2, product, grade, purity, 250, PharmaceuticalComponent.Form.TABLET);
        }

        private static FermenterBlockEntity findAdjacentFermenter(Level level, BlockPos pos) {
            for (Direction dir : Direction.values()) {
                if (level.getBlockEntity(pos.relative(dir)) instanceof FermenterBlockEntity fb) {
                    return fb;
                }
            }
            return null;
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.centrifuge");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.CENTRIFUGE_MENU.get(), id, inv, this, data, worldPosition, 2, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putInt("rotor_rpm", rotorRpm);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            rotorRpm = Math.max(0, Math.min(15000, input.getIntOr("rotor_rpm", 0)));
        }
    }

    /** 4. Gene Sequencer: live read-depth coverage (0..100x) + laser calibration + smart hopper extraction. */
    public static final class GeneSequencerBlockEntity extends PoweredMachineBlockEntity {
        private int laserCalibTicks = 0;

        public GeneSequencerBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.GENE_SEQUENCER_BE.get(), pos, state, 1, 1200, 60000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_GENE_SEQUENCER;
        }

        @Override
        public int auxMetric() {
            return Math.min(100, (int) (100.0F * progress / Math.max(1, maxProgress)));
        }

        public void triggerLaserCalibration() {
            this.laserCalibTicks = 600;
            setChanged();
        }

        private static boolean isAlreadySequenced(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (stack.is(EarthLifeSciences.PURE_CULTURE.get()) || stack.is(EarthLifeSciences.MICROBE_SAMPLE.get())) {
                LifeComponents.StrainComponent s = stack.get(EarthLifeSciences.STRAIN.get());
                return s != null && s.identified() && (!"streptomyces".equals(s.species()) || !"none".equals(s.subtype()));
            }
            if (stack.is(EarthLifeSciences.TISSUE_SAMPLE.get())) {
                LifeComponents.SpecimenData sp = stack.get(EarthLifeSciences.SPECIMEN.get());
                return sp != null && sp.identified();
            }
            LifeComponents.GenotypeComponent g = stack.get(EarthLifeSciences.GENOTYPE.get());
            return g != null && g.sequenced();
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == 0 && isAlreadySequenced(stack);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, GeneSequencerBlockEntity be) {
            if (be.laserCalibTicks > 0) be.laserCalibTicks--;
            ItemStack in = be.items.get(0);
            if (in.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            boolean isCulture = in.is(EarthLifeSciences.PURE_CULTURE.get()) || in.is(EarthLifeSciences.MICROBE_SAMPLE.get());
            boolean isTissue = in.is(EarthLifeSciences.TISSUE_SAMPLE.get());
            boolean isSeed = !isCulture && !isTissue;
            if (!be.consumeEnergy(level, pos, 40)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(be.laserCalibTicks, 0, 100);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= 1200) {
                be.progress = 0;
                if (isCulture) {
                    LifeComponents.StrainComponent s = in.getOrDefault(EarthLifeSciences.STRAIN.get(), LifeComponents.StrainComponent.DEFAULT);
                    String sub = "streptomyces".equals(s.species())
                            ? LifeScienceMath.rollStreptomycesSubtype(level.getRandom().nextDouble())
                            : s.subtype();
                    in.set(EarthLifeSciences.STRAIN.get(), s.withIdentified(true).withSubtype(sub));
                } else if (isTissue) {
                    LifeComponents.SpecimenData sp = in.getOrDefault(EarthLifeSciences.SPECIMEN.get(), LifeComponents.SpecimenData.EMPTY);
                    in.set(EarthLifeSciences.SPECIMEN.get(), new LifeComponents.SpecimenData(sp.species(), "tissue", true));
                } else if (isSeed) {
                    LifeComponents.GenotypeComponent g = in.getOrDefault(EarthLifeSciences.GENOTYPE.get(), LifeComponents.GenotypeComponent.DEFAULT);
                    in.set(EarthLifeSciences.GENOTYPE.get(), g.withSequenced(true));
                }
            }
            be.setChanged();
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.gene_sequencer");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.GENE_SEQUENCER_MENU.get(), id, inv, this, data, worldPosition, 1, deviceKindId());
        }
    }

    /** 5. Breeding Station: field pollination vigor (50..100%) boosted by adjacent farmland/water. */
    public static final class BreedingStationBlockEntity extends PoweredMachineBlockEntity {
        private int vigorPct = 60;

        public BreedingStationBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.BREEDING_STATION_BE.get(), pos, state, 4, 2400, 20000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_BREEDING_STATION;
        }

        @Override
        public int auxMetric() {
            return vigorPct;
        }

        private static int computeVigor(Level level, BlockPos pos) {
            int score = 60;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockState adj = level.getBlockState(pos.relative(dir));
                BlockState below = level.getBlockState(pos.relative(dir).below());
                if (adj.is(Blocks.WATER) || below.is(Blocks.WATER) || adj.is(Blocks.FARMLAND) || below.is(Blocks.FARMLAND)) {
                    score += 10;
                }
            }
            return Math.min(100, score);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, BreedingStationBlockEntity be) {
            if ((level.getGameTime() & 31L) == 0L) {
                be.vigorPct = computeVigor(level, pos);
            }
            if (LifeLoreIntegration.isMachineLocked(be, state.getBlock())) {
                be.setFaultCode("lore_locked");
                LifeLoreIntegration.setMachineFault(be, "lore_locked", List.of(LifeLoreIntegration.NODE_PLANT_BREEDING));
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            ItemStack a = be.items.get(0);
            ItemStack b = be.items.get(1);
            ItemStack meal = be.items.get(2);
            ItemStack out = be.items.get(3);
            if (a.isEmpty() || b.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("no_seed");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            if (!a.is(b.getItem())) {
                be.progress = 0;
                be.setFaultCode("species_mismatch");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (meal.isEmpty() || !meal.is(Items.BONE_MEAL)) {
                be.progress = 0;
                be.setFaultCode("no_bone_meal");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (!out.isEmpty()) {
                be.setFaultCode("output_full");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (!be.consumeEnergy(level, pos, 4)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(0, be.vigorPct, 80);
            be.progress += step;
            be.setFaultCode("");
            LifeLoreIntegration.clearMachineFault(be);
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= 2400) {
                be.progress = 0;
                LifeComponents.GenotypeComponent ga = a.getOrDefault(EarthLifeSciences.GENOTYPE.get(), LifeComponents.GenotypeComponent.DEFAULT);
                LifeComponents.GenotypeComponent gb = b.getOrDefault(EarthLifeSciences.GENOTYPE.get(), LifeComponents.GenotypeComponent.DEFAULT);
                int[] choices = new int[LifeScienceMath.GENOTYPE_TRAITS];
                for (int i = 0; i < choices.length; i++) {
                    choices[i] = level.getRandom().nextInt(3);
                }
                LifeComponents.GenotypeComponent childGeno = LifeScienceMath.crossGenotypes(
                        ga, gb, choices,
                        level.getRandom().nextDouble(),
                        level.getRandom().nextInt(LifeScienceMath.GENOTYPE_TRAITS),
                        level.getRandom().nextBoolean() ? 1 : -1
                );
                ItemStack child = new ItemStack(a.getItem(), 2);
                child.set(EarthLifeSciences.GENOTYPE.get(), childGeno);
                a.shrink(1);
                b.shrink(1);
                meal.shrink(1);
                be.items.set(3, child);
            }
            be.setChanged();
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.breeding_station");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.BREEDING_STATION_MENU.get(), id, inv, this, data, worldPosition, 4, deviceKindId());
        }
    }

    /** 6. Seed Bank: cryo germplasm archive (up to 64 genotypes, never duplicates seeds). */
    public static final class SeedBankBlockEntity extends PoweredMachineBlockEntity {
        @Override
        public int outputSlotStart() {
            return items.size();
        }

        public record BankEntry(String itemId, LifeComponents.GenotypeComponent genotype) {
            public static final Codec<BankEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                    Codec.STRING.fieldOf("item").forGetter(BankEntry::itemId),
                    LifeComponents.GenotypeComponent.CODEC.fieldOf("genotype").forGetter(BankEntry::genotype)
            ).apply(inst, BankEntry::new));
        }

        private final List<BankEntry> entries = new ArrayList<>();

        public SeedBankBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.SEED_BANK_BE.get(), pos, state, 2, 1, 1);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_SEED_BANK;
        }

        @Override
        public int auxMetric() {
            return entries.size();
        }

        public boolean isCryoSealed(Level level, BlockPos pos) {
            for (Direction dir : Direction.values()) {
                BlockState adj = level.getBlockState(pos.relative(dir));
                if (adj.is(Blocks.ICE) || adj.is(Blocks.PACKED_ICE) || adj.is(Blocks.BLUE_ICE) || adj.is(Blocks.SNOW_BLOCK)) {
                    return true;
                }
            }
            return false;
        }

        public List<BankEntry> entries() {
            return List.copyOf(entries);
        }

        public String recordSeed(ItemStack seedStack) {
            if (seedStack == null || seedStack.isEmpty()) {
                return "no_seed";
            }
            if (entries.size() >= 64) {
                return "bank_full";
            }
            String id = BuiltInRegistries.ITEM.getKey(seedStack.getItem()).toString();
            LifeComponents.GenotypeComponent geno = seedStack.getOrDefault(EarthLifeSciences.GENOTYPE.get(), LifeComponents.GenotypeComponent.DEFAULT);
            entries.add(new BankEntry(id, geno));
            seedStack.shrink(1);
            setChanged();
            return "";
        }

        public Optional<ItemStack> transcribeOntoSeed(int entryIndex, ItemStack plainSeed) {
            if (plainSeed == null || plainSeed.isEmpty() || entryIndex < 0 || entryIndex >= entries.size()) {
                return Optional.empty();
            }
            BankEntry entry = entries.get(entryIndex);
            String id = BuiltInRegistries.ITEM.getKey(plainSeed.getItem()).toString();
            if (!entry.itemId().equals(id)) {
                return Optional.empty();
            }
            plainSeed.shrink(1);
            ItemStack out = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.itemId())), 1);
            out.set(EarthLifeSciences.GENOTYPE.get(), entry.genotype());
            return Optional.of(out);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.seed_bank");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.SEED_BANK_MENU.get(), id, inv, this, data, worldPosition, 2, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.store("entries", BankEntry.CODEC.listOf(), entries);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            entries.clear();
            entries.addAll(input.read("entries", BankEntry.CODEC.listOf()).orElse(List.of()));
        }
    }

    /** 7. PCR Cycler: selectable target trait cycling (yield/tolerance/potency/growth/hardiness) + rapid cycle. */
    public static final class PcrCyclerBlockEntity extends PoweredMachineBlockEntity {
        private String selectedTrait = "yield";
        private int rapidCycleTicks = 0;

        public PcrCyclerBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.PCR_CYCLER_BE.get(), pos, state, 3, 600, 20000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_PCR_CYCLER;
        }

        @Override
        public int auxMetric() {
            return LifeDeviceMechanics.pcrTraitIndex(selectedTrait);
        }

        public String selectedTrait() {
            return selectedTrait;
        }

        public void setSelectedTrait(String trait) {
            this.selectedTrait = (trait == null || trait.isBlank()) ? "yield" : trait;
            setChanged();
        }

        public String cycleSelectedTrait() {
            this.selectedTrait = LifeDeviceMechanics.nextPcrTrait(this.selectedTrait);
            this.rapidCycleTicks = 400;
            setChanged();
            syncToClient();
            return this.selectedTrait;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, PcrCyclerBlockEntity be) {
            if (be.rapidCycleTicks > 0) be.rapidCycleTicks--;
            ItemStack src = be.items.get(0);
            ItemStack glu = be.items.get(1);
            ItemStack out = be.items.get(2);
            if (src.isEmpty() || glu.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("no_input");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            if (!out.isEmpty()) {
                be.progress = 0;
                be.setFaultCode("output_full");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            LifeComponents.GenotypeComponent geno = src.get(EarthLifeSciences.GENOTYPE.get());
            if (geno == null || !geno.sequenced()) {
                be.progress = 0;
                be.setFaultCode("not_sequenced");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (!be.consumeEnergy(level, pos, 20)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(be.rapidCycleTicks, 0, 100);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= 600) {
                be.progress = 0;
                glu.shrink(1);
                String speciesId = BuiltInRegistries.ITEM.getKey(src.getItem()).toString();
                int val = geno.traitValue(be.selectedTrait);
                ItemStack tmpl = new ItemStack(EarthLifeSciences.DNA_TEMPLATE.get(), 1);
                tmpl.set(EarthLifeSciences.DNA_TEMPLATE_DATA.get(), new LifeComponents.DnaTemplateData(speciesId, be.selectedTrait, val));
                be.items.set(2, tmpl);
            }
            be.setChanged();
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.pcr_cycler");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.PCR_CYCLER_MENU.get(), id, inv, this, data, worldPosition, 3, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putString("selected_trait", selectedTrait);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            selectedTrait = input.getStringOr("selected_trait", "yield");
        }
    }

    /** 8. Gene Editor: CRISPR beam precision alignment (60..100%) reducing off-target chance & speeding edits. */
    public static final class GeneEditorBlockEntity extends PoweredMachineBlockEntity {
        private int alignmentPct = 65;

        @Override
        public int outputSlotStart() {
            return items.size();
        }

        public GeneEditorBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.GENE_EDITOR_BE.get(), pos, state, 2, 2400, 200000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_GENE_EDITOR;
        }

        @Override
        public int auxMetric() {
            return alignmentPct;
        }

        public int calibrateBeam() {
            this.alignmentPct = 100;
            setChanged();
            syncToClient();
            return this.alignmentPct;
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == 0 && items.get(1).isEmpty();
        }

        public static boolean checkOwnerGate(GeneEditorBlockEntity be) {
            if (!LifeLoreIntegration.ownerKnows(be, LifeLoreIntegration.NODE_GENETIC_ENGINEERING)) {
                be.setFaultCode("lore_locked");
                LifeLoreIntegration.setMachineFault(be, "lore_locked", List.of(LifeLoreIntegration.NODE_GENETIC_ENGINEERING));
                return false;
            }
            LifeLoreIntegration.clearMachineFault(be);
            return true;
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, GeneEditorBlockEntity be) {
            if (!checkOwnerGate(be)) {
                be.progress = 0;
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            ItemStack target = be.items.get(0);
            ItemStack tmpl = be.items.get(1);
            if (target.isEmpty() || !tmpl.is(EarthLifeSciences.DNA_TEMPLATE.get())) {
                be.progress = 0;
                be.setFaultCode("");
                be.updateBlockFlags(level, pos, state, false, false);
                return;
            }
            LifeComponents.DnaTemplateData tmplData = tmpl.getOrDefault(EarthLifeSciences.DNA_TEMPLATE_DATA.get(), LifeComponents.DnaTemplateData.DEFAULT);
            String targetId = BuiltInRegistries.ITEM.getKey(target.getItem()).toString();
            if (!tmplData.species().equals(targetId)) {
                be.progress = 0;
                be.setFaultCode("species_mismatch");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            if (!be.consumeEnergy(level, pos, 80)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            int step = LifeDeviceMechanics.computeSpeedStep(0, be.alignmentPct, 85);
            be.progress += step;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (be.progress >= 2400) {
                be.progress = 0;
                LifeComponents.GenotypeComponent base = target.getOrDefault(EarthLifeSciences.GENOTYPE.get(), LifeComponents.GenotypeComponent.DEFAULT);
                double roll = level.getRandom().nextDouble();
                double threshold = LifeDeviceMechanics.computeGeneEditOffTargetChance(be.alignmentPct);
                double scaledRoll = roll * (0.05D / Math.max(0.01D, threshold));
                LifeScienceMath.GeneEditResult edited = LifeScienceMath.applyGeneEdit(
                        base, tmplData.trait(), tmplData.value(),
                        scaledRoll,
                        level.getRandom().nextInt(LifeScienceMath.GENOTYPE_TRAITS)
                );
                target.set(EarthLifeSciences.GENOTYPE.get(), edited.genotype());
                tmpl.shrink(1);
                be.alignmentPct = Math.max(60, be.alignmentPct - 15);
                be.setFaultCode(edited.fault());
            }
            be.setChanged();
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.gene_editor");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.GENE_EDITOR_MENU.get(), id, inv, this, data, worldPosition, 2, deviceKindId());
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putInt("alignment_pct", alignmentPct);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            alignmentPct = Math.max(60, Math.min(100, input.getIntOr("alignment_pct", 65)));
        }
    }

    /** 9. X-Ray Machine: 120 kV skeletal diagnostic imaging with 100% localized readout & beam particles. */
    public static final class XrayMachineBlockEntity extends PoweredMachineBlockEntity {
        private int tubeKv = 80;

        public XrayMachineBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.XRAY_MACHINE_BE.get(), pos, state, 1, 100, 10000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_XRAY_MACHINE;
        }

        @Override
        public int outputSlotStart() {
            return items.size(); // Input chart slot is never extracted by bottom hoppers
        }

        @Override
        public int auxMetric() {
            return tubeKv;
        }

        public int cycleTubeKv() {
            this.tubeKv = this.tubeKv >= 120 ? 60 : this.tubeKv + 20;
            setChanged();
            return this.tubeKv;
        }

        public InteractionResult scanPatient(ServerLevel level, BlockPos pos, ServerPlayer operator) {
            AABB frontBox = new AABB(pos).inflate(3.0D);
            List<LivingEntity> patients = level.getEntitiesOfClass(LivingEntity.class, frontBox,
                    e -> e instanceof Player || e instanceof Villager);
            if (patients.isEmpty()) {
                level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 0.75F);
                return InteractionResult.FAIL;
            }
            if (!consumeEnergy(level, pos, 3000)) {
                setFaultCode("no_power");
                updateBlockFlags(level, pos, getBlockState(), false, true);
                level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.45F, 0.65F);
                return InteractionResult.FAIL;
            }
            setFaultCode("");
            updateBlockFlags(level, pos, getBlockState(), true, false);
            LivingEntity patient = patients.get(0);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.1F);
            level.sendParticles(ParticleTypes.END_ROD, patient.getX(), patient.getY() + 1.1D, patient.getZ(), 10, 0.25D, 0.45D, 0.25D, 0.01D);

            boolean knowsRad = LifeLoreIntegration.knows(operator, LifeLoreIntegration.NODE_RADIOLOGY);
            Component readout;
            if (patient instanceof ServerPlayer sp && EarthHumanCompat.isLoaded()) {
                List<EarthHumanCompat.PartIntegrity> parts = EarthHumanCompat.detailedParts(sp);
                long injuredCount = parts.stream().filter(p -> p.integrity() < 0.60D).count();
                if (!knowsRad) {
                    readout = Component.translatable(
                            injuredCount > 0 ? "message.earth_life_sciences.xray_fracture_yes" : "message.earth_life_sciences.xray_fracture_no",
                            tubeKv).withStyle(injuredCount > 0 ? ChatFormatting.GOLD : ChatFormatting.AQUA);
                } else {
                    int minPct = (int) Math.round(parts.stream().mapToDouble(EarthHumanCompat.PartIntegrity::integrity).min().orElse(1.0D) * 100.0D);
                    readout = Component.translatable(
                            "message.earth_life_sciences.xray_detailed", tubeKv, injuredCount, minPct).withStyle(ChatFormatting.AQUA);
                }
            } else {
                readout = Component.translatable(
                        "message.earth_life_sciences.xray_vitals",
                        tubeKv,
                        String.format("%.1f", patient.getHealth()),
                        String.format("%.1f", patient.getMaxHealth()),
                        patient.getArmorValue()).withStyle(ChatFormatting.AQUA);
            }
            operator.sendOverlayMessage(readout);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.xray_machine");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return null;
        }
    }

    /** 10. IV Stand: bedside WorldlyContainer (strictly iv_bag) with live drip particles & clinical infusion. */
    public static final class IvStandBlockEntity extends BlockEntity implements WorldlyContainer {
        private static final int[] SLOTS = new int[]{0};
        private ItemStack bag = ItemStack.EMPTY;
        private int infusionTicks;

        public IvStandBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.IV_STAND_BE.get(), pos, state);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        public ItemStack bag() {
            return bag;
        }

        public int bagVolumeMl() {
            if (bag.isEmpty()) return 0;
            return bag.getOrDefault(EarthLifeSciences.IV_BAG_DATA.get(), LifeComponents.IvBagData.EMPTY).volumeMl();
        }

        public String bagContent() {
            if (bag.isEmpty()) return "empty";
            return bag.getOrDefault(EarthLifeSciences.IV_BAG_DATA.get(), LifeComponents.IvBagData.EMPTY).content();
        }

        public void setBag(ItemStack stack) {
            this.bag = stack == null ? ItemStack.EMPTY : stack;
            setChanged();
            if (level instanceof ServerLevel serverLevel) {
                BlockState st = getBlockState();
                boolean has = !this.bag.isEmpty();
                if (st.hasProperty(LifeBlocks.IvStandBlock.HAS_BAG) && st.getValue(LifeBlocks.IvStandBlock.HAS_BAG) != has) {
                    serverLevel.setBlock(worldPosition, st.setValue(LifeBlocks.IvStandBlock.HAS_BAG, has), Block.UPDATE_ALL);
                }
                serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                serverLevel.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItem(int index, ItemStack stack) {
            if (index != 0 || stack == null || stack.isEmpty()) return false;
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            return LifeDeviceMechanics.isValidInputForDevice(LifeDeviceMechanics.DEVICE_IV_STAND, 0, itemId);
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
            return direction != Direction.DOWN && bag.isEmpty() && canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == 0 && bagVolumeMl() <= 0;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return bag.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? bag : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            if (slot != 0 || bag.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            ItemStack split = bag.split(amount);
            setBag(bag);
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            ItemStack old = bag;
            bag = ItemStack.EMPTY;
            return old;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot == 0) {
                setBag(stack);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            setBag(ItemStack.EMPTY);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, IvStandBlockEntity be) {
            if (!(level instanceof ServerLevel serverLevel) || be.bag.isEmpty()) {
                be.infusionTicks = 0;
                return;
            }
            LifeComponents.IvBagData bagData = be.bag.getOrDefault(EarthLifeSciences.IV_BAG_DATA.get(), LifeComponents.IvBagData.EMPTY);
            if (bagData.volumeMl() <= 0 || "empty".equals(bagData.content())) {
                be.infusionTicks = 0;
                return;
            }
            LivingEntity patient = findPatientNearSickbed(serverLevel, pos);
            if (patient == null) {
                be.infusionTicks = 0;
                return;
            }
            be.infusionTicks++;
            if (be.infusionTicks >= 100) {
                be.infusionTicks = 0;
                be.applyInfusionStep(serverLevel, pos, patient, bagData);
            }
            be.setChanged();
        }

        public void applyInfusionStep(ServerLevel level, BlockPos pos, LivingEntity patient, LifeComponents.IvBagData bagData) {
            int nextVol = Math.max(0, bagData.volumeMl() - 50);
            bag.set(EarthLifeSciences.IV_BAG_DATA.get(), new LifeComponents.IvBagData(bagData.content(), bagData.drug(), nextVol));
            level.playSound(null, pos, EarthLifeSciences.SOUND_IV_DRIP.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
            level.sendParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 4, 0.1D, 0.1D, 0.1D, 0.01D);
            switch (bagData.content()) {
                case "saline" -> {
                    if (patient instanceof ServerPlayer sp && EarthHumanCompat.isLoaded()) {
                        EarthHumanCompat.recoverAllParts(sp, 2.0D, 0.0D);
                    } else {
                        patient.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0));
                    }
                }
                case "glucose" -> {
                    if (patient instanceof ServerPlayer sp && EarthHumanCompat.isLoaded()) {
                        EarthHumanCompat.recover(sp, 4.0D, 0.5D, "torso");
                    } else {
                        patient.addEffect(new MobEffectInstance(MobEffects.SATURATION, 60, 0));
                    }
                }
                case "antibiotic" -> EarthHumanCompat.treatConditionOrFallback(patient, "wound_infection");
                default -> {
                }
            }
            setChanged();
        }

        private static LivingEntity findPatientNearSickbed(ServerLevel level, BlockPos pos) {
            boolean hasBed = false;
            for (Direction dir : Direction.values()) {
                var blk = level.getBlockState(pos.relative(dir)).getBlock();
                Identifier id = BuiltInRegistries.BLOCK.getKey(blk);
                if (LifeSurvivalCompat.isClinicalStationBlock(id.toString(), blk instanceof BedBlock)) {
                    hasBed = true;
                    break;
                }
            }
            if (!hasBed) {
                return null;
            }
            List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(2.5D),
                    e -> e instanceof Player || e instanceof Villager);
            return list.isEmpty() ? null : list.get(0);
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.storeNullable("bag", ItemStack.CODEC, bag.isEmpty() ? null : bag);
            output.putInt("infusion_ticks", infusionTicks);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            bag = input.read("bag", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            infusionTicks = Math.max(0, Math.min(99, input.getIntOr("infusion_ticks", 0)));
        }
    }

    /** 11. Anesthesia Machine: surgical vaporizer with direct & hopper agent feed and live remaining seconds. */
    public static final class AnesthesiaMachineBlockEntity extends PoweredMachineBlockEntity {
        private String agent = "none";
        private int agentTicks;

        public AnesthesiaMachineBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.ANESTHESIA_MACHINE_BE.get(), pos, state, 1, 2400, 20000);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_ANESTHESIA_MACHINE;
        }

        @Override
        public int outputSlotStart() {
            return items.size(); // Fuel slot is consumed internally, never extracted by bottom hoppers
        }

        @Override
        public int auxMetric() {
            return agentTicks / 20;
        }

        public boolean isRunning() {
            return agentTicks > 0 && !"none".equals(agent);
        }

        public int remainingSeconds() {
            return agentTicks / 20;
        }

        public void loadAgent(String agentName, int ticks) {
            this.agent = agentName;
            this.agentTicks = Math.max(0, Math.min(2400, ticks));
            setChanged();
            syncToClient();
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, AnesthesiaMachineBlockEntity be) {
            if (!LifeLoreIntegration.ownerKnows(be, LifeLoreIntegration.NODE_ANESTHESIOLOGY)) {
                be.setFaultCode("lore_locked");
                LifeLoreIntegration.setMachineFault(be, "lore_locked", List.of(LifeLoreIntegration.NODE_ANESTHESIOLOGY));
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            LifeLoreIntegration.clearMachineFault(be);
            if (be.agentTicks <= 0) {
                ItemStack in = be.items.get(0);
                String inId = BuiltInRegistries.ITEM.getKey(in.getItem()).toString();
                var fuelOpt = LifeSurvivalCompat.resolveAnesthesiaFuel(inId);
                if (fuelOpt.isPresent()) {
                    in.shrink(1);
                    be.agent = fuelOpt.get().agentId();
                    be.agentTicks = fuelOpt.get().ticks();
                } else {
                    be.agent = "none";
                    be.setFaultCode("no_agent");
                    be.updateBlockFlags(level, pos, state, false, false);
                    return;
                }
            }
            if (!be.consumeEnergy(level, pos, 4)) {
                be.setFaultCode("no_power");
                be.updateBlockFlags(level, pos, state, false, true);
                return;
            }
            be.agentTicks--;
            be.setFaultCode("");
            be.updateBlockFlags(level, pos, state, true, false);
            if (level instanceof ServerLevel sl && (be.agentTicks % 40) == 0) {
                sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D, 2, 0.12D, 0.08D, 0.12D, 0.01D);
            }
            be.setChanged();
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.anesthesia_machine");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return null;
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putString("agent", agent == null ? "none" : agent);
            output.putInt("agent_ticks", agentTicks);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            agent = input.getStringOr("agent", "none");
            agentTicks = Math.max(0, Math.min(2400, input.getIntOr("agent_ticks", 0)));
        }
    }

    /** 12. Clinic Desk: 6-slot patient_chart workstation + live chart count telemetry + physician job site. */
    public static final class ClinicDeskBlockEntity extends PoweredMachineBlockEntity {
        @Override
        public int outputSlotStart() {
            return items.size();
        }

        public ClinicDeskBlockEntity(BlockPos pos, BlockState state) {
            super(EarthLifeSciences.CLINIC_DESK_BE.get(), pos, state, 6, 1, 1);
        }

        @Override
        public int deviceKindId() {
            return LifeDeviceMechanics.DEVICE_CLINIC_DESK;
        }

        @Override
        public int auxMetric() {
            int count = 0;
            for (ItemStack s : items) {
                if (!s.isEmpty()) count++;
            }
            return count;
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.earth_life_sciences.clinic_desk");
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inv) {
            return new LifeMenus(EarthLifeSciences.CLINIC_DESK_MENU.get(), id, inv, this, data, worldPosition, 6, deviceKindId());
        }
    }
}
