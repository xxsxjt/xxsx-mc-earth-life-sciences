package com.xxsx.earth.life;

import net.minecraft.world.inventory.AbstractContainerMenu;
import com.xxsx.earth.lore.api.LoreMachines;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * All 12 blocks for Earth: Life Sciences (16 册 §3–§4).
 */
public final class LifeBlocks {
    private LifeBlocks() {
    }

    public abstract static class MachineBlock extends Block implements EntityBlock {
        private static final VoxelShape LAB_STATION_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 15.0D, 15.0D);

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return LAB_STATION_SHAPE;
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
        public static final BooleanProperty FAULT = BooleanProperty.create("fault");

        protected MachineBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any()
                    .setValue(FACING, Direction.NORTH)
                    .setValue(ACTIVE, false)
                    .setValue(FAULT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, ACTIVE, FAULT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof ServerPlayer sp && level.getBlockEntity(pos) != null) {
                LoreMachines.setOwner(level.getBlockEntity(pos), sp);
            }
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(5) == 0) {
                if (this instanceof FermenterBlock || this instanceof BreedingStationBlock) {
                    level.addParticle(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.85, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.02, 0);
                } else if (this instanceof GeneSequencerBlock || this instanceof GeneEditorBlock || this instanceof XrayMachineBlock) {
                    level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.9, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.015, 0);
                } else if (this instanceof IncubatorBlock || this instanceof PcrCyclerBlock) {
                    level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 0, 0.02, 0);
                }
            }
        }

        private static boolean isMedicalSupply(ItemStack stack) {
            if (stack.isEmpty()) return false;
            if (stack.is(Items.HONEY_BOTTLE) || stack.is(Items.MILK_BUCKET) || stack.is(Items.GOLDEN_APPLE)) return true;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            return id.startsWith("earth_life_sciences:") && (
                    id.contains("bandage") || id.contains("saline") || id.contains("antiseptic")
                    || id.contains("antibiotic") || id.contains("penicillin") || id.contains("chloramphenicol")
                    || id.contains("vaccine") || id.contains("diagnostic") || id.contains("iv_bag")
                    || id.contains("serum") || id.contains("gauze") || id.contains("medicine"));
        }

        protected InteractionResult tryShiftSupplyAction(ItemStack stack, Level level, BlockPos pos, Player player) {
            if (!player.isShiftKeyDown() || stack.isEmpty()) return InteractionResult.PASS;
            if (this instanceof ClinicDeskBlock || this instanceof AnesthesiaMachineBlock || this instanceof XrayMachineBlock) {
                if (!isMedicalSupply(stack)) return InteractionResult.PASS;
                if (!level.isClientSide() && level instanceof ServerLevel sl) {
                    long now = sl.getGameTime();
                    long until = player.getPersistentData().getLongOr("earth_life_triage_cd", 0L);
                    if (now < until) {
                        long secs = Math.max(1L, (until - now + 19L) / 20L);
                        player.sendOverlayMessage(Component.translatable("message.earth_life_sciences.triage_cooldown", secs));
                        sl.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 0.85F);
                        return InteractionResult.CONSUME;
                    }
                    if (!player.getAbilities().instabuild) {
                        if (stack.is(Items.MILK_BUCKET)) {
                            stack.shrink(1);
                            ItemStack bucket = new ItemStack(Items.BUCKET);
                            if (!player.getInventory().add(bucket)) player.drop(bucket, false);
                        } else if (stack.is(Items.HONEY_BOTTLE)) {
                            stack.shrink(1);
                            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
                        } else {
                            stack.shrink(1);
                        }
                    }
                    player.getPersistentData().putLong("earth_life_triage_cd", now + 200L);
                    player.removeEffect(MobEffects.POISON);
                    player.removeEffect(MobEffects.WITHER);
                    player.removeEffect(MobEffects.WEAKNESS);
                    player.removeEffect(MobEffects.HUNGER);
                    player.heal(8.0F);
                    int villagersHealed = 0;
                    for (Villager v : sl.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(8.0D))) {
                        if (v.getHealth() < v.getMaxHealth()) {
                            v.heal(8.0F);
                            sl.sendParticles(ParticleTypes.HEART, v.getX(), v.getY() + 1.5D, v.getZ(), 5, 0.3D, 0.25D, 0.3D, 0.02D);
                            villagersHealed++;
                        }
                    }
                    sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.8F, 1.35F);
                    sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.4D, player.getZ(), 8, 0.4D, 0.3D, 0.4D, 0.02D);
                    player.sendOverlayMessage(Component.translatable("message.earth_life_sciences.clinical_triage", villagersHealed));
                }
                return InteractionResult.SUCCESS;
            }
            if ((this instanceof BreedingStationBlock || this instanceof SeedBankBlock) && stack.is(Items.BONE_MEAL)) {
                if (!level.isClientSide() && level instanceof ServerLevel sl) {
                    long now = sl.getGameTime();
                    long until = player.getPersistentData().getLongOr("earth_life_growth_cd", 0L);
                    if (now < until) {
                        long secs = Math.max(1L, (until - now + 19L) / 20L);
                        player.sendOverlayMessage(Component.translatable("message.earth_life_sciences.growth_cooldown", secs));
                        sl.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 0.85F);
                        return InteractionResult.CONSUME;
                    }
                    int grown = 0;
                    for (int dx = -3; dx <= 3 && grown < 8; dx++) {
                        for (int dz = -3; dz <= 3 && grown < 8; dz++) {
                            BlockPos cp = pos.offset(dx, 0, dz);
                            BlockState cs = sl.getBlockState(cp);
                            if (cs.getBlock() instanceof BonemealableBlock bb && bb.isValidBonemealTarget(sl, cp, cs)) {
                                bb.performBonemeal(sl, sl.getRandom(), cp, cs);
                                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cp.getX() + 0.5D, cp.getY() + 0.5D, cp.getZ() + 0.5D, 4, 0.25D, 0.25D, 0.25D, 0.02D);
                                grown++;
                            }
                        }
                    }
                    if (grown == 0) {
                        player.sendOverlayMessage(Component.translatable("message.earth_life_sciences.bio_no_crops"));
                        return InteractionResult.CONSUME;
                    }
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    player.getPersistentData().putLong("earth_life_growth_cd", now + 200L);
                    sl.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.9F, 1.1F);
                    player.sendOverlayMessage(Component.translatable("message.earth_life_sciences.bio_growth_pulse", grown));
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            InteractionResult supplyRes = tryShiftSupplyAction(stack, level, pos, player);
            if (supplyRes != InteractionResult.PASS) {
                return supplyRes;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) {
                return InteractionResult.PASS;
            }
            if (serverPlayer.isShiftKeyDown() && serverPlayer.getMainHandItem().isEmpty()) {
                if (this instanceof ClinicDeskBlock || this instanceof AnesthesiaMachineBlock || this instanceof XrayMachineBlock) {
                    ServerLevel sl = (ServerLevel) level;
                    int debuffs = 0;
                    if (serverPlayer.hasEffect(MobEffects.POISON)) debuffs++;
                    if (serverPlayer.hasEffect(MobEffects.WITHER)) debuffs++;
                    if (serverPlayer.hasEffect(MobEffects.WEAKNESS)) debuffs++;
                    if (serverPlayer.hasEffect(MobEffects.HUNGER)) debuffs++;
                    int injuredVillagers = 0;
                    for (Villager v : sl.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(8.0D))) {
                        if (v.getHealth() < v.getMaxHealth()) injuredVillagers++;
                    }
                    sl.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, 1.25F);
                    serverPlayer.sendOverlayMessage(Component.translatable(
                            "message.earth_life_sciences.clinical_diagnosis",
                            String.format("%.1f", serverPlayer.getHealth()),
                            String.format("%.1f", serverPlayer.getMaxHealth()),
                            debuffs,
                            injuredVillagers));
                    LoreMachines.claim(be, serverPlayer);
                    return InteractionResult.SUCCESS;
                }
                LoreMachines.claim(be, serverPlayer);
                return InteractionResult.SUCCESS;
            }
            if (be instanceof MenuProvider provider && provider.createMenu(0, serverPlayer.getInventory(), serverPlayer) != null) {
                serverPlayer.openMenu(provider, pos);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static final class IncubatorBlock extends MachineBlock {
        public IncubatorBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.IncubatorBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.INCUBATOR_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.IncubatorBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.IncubatorBlockEntity) be);
        }
    }

    public static final class FermenterBlock extends MachineBlock {
        public FermenterBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.FermenterBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.FERMENTER_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.FermenterBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.FermenterBlockEntity) be);
        }
    }

    public static final class CentrifugeBlock extends MachineBlock {
        public CentrifugeBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.CentrifugeBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.CENTRIFUGE_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.CentrifugeBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.CentrifugeBlockEntity) be);
        }
    }

    public static final class GeneSequencerBlock extends MachineBlock {
        public GeneSequencerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.GeneSequencerBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.GENE_SEQUENCER_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.GeneSequencerBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.GeneSequencerBlockEntity) be);
        }
    }

    public static final class BreedingStationBlock extends MachineBlock {
        public BreedingStationBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.BreedingStationBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.BREEDING_STATION_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.BreedingStationBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.BreedingStationBlockEntity) be);
        }
    }

    public static final class SeedBankBlock extends MachineBlock {
        public SeedBankBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.SeedBankBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            InteractionResult supplyRes = tryShiftSupplyAction(stack, level, pos, player);
            if (supplyRes != InteractionResult.PASS) {
                return supplyRes;
            }
            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }
            if (!(level.getBlockEntity(pos) instanceof LifeBlockEntities.SeedBankBlockEntity bankBe)) {
                return InteractionResult.PASS;
            }
            if (!LifeLoreIntegration.knows(serverPlayer, LifeLoreIntegration.NODE_PLANT_BREEDING)) {
                serverPlayer.sendOverlayMessage(LifeItems.failMsg("lore_locked"));
                return InteractionResult.FAIL;
            }
            if (!stack.isEmpty()) {
                if (stack.has(EarthLifeSciences.GENOTYPE.get())) {
                    String err = bankBe.recordSeed(stack);
                    if (!err.isEmpty()) {
                        serverPlayer.sendOverlayMessage(LifeItems.failMsg(err));
                        return InteractionResult.FAIL;
                    }
                    return InteractionResult.SUCCESS;
                } else if (!bankBe.entries().isEmpty()) {
                    Optional<ItemStack> out = bankBe.transcribeOntoSeed(bankBe.entries().size() - 1, stack);
                    if (out.isPresent()) {
                        if (!serverPlayer.getInventory().add(out.get())) {
                            serverPlayer.drop(out.get(), false);
                        }
                        return InteractionResult.SUCCESS;
                    }
                    serverPlayer.sendOverlayMessage(LifeItems.failMsg("species_mismatch"));
                    return InteractionResult.FAIL;
                }
            }
            boolean knowsGenetics = LifeLoreIntegration.knows(serverPlayer, LifeLoreIntegration.NODE_GENETICS);
            String msg = knowsGenetics ? bankBe.entries().toString() : ("entries=" + bankBe.entries().size());
            serverPlayer.sendOverlayMessage(LifeItems.infoMsg("seed_bank_readout", msg));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class PcrCyclerBlock extends MachineBlock {
        public PcrCyclerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.PcrCyclerBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.PCR_CYCLER_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.PcrCyclerBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.PcrCyclerBlockEntity) be);
        }
    }

    public static final class GeneEditorBlock extends MachineBlock {
        public GeneEditorBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.GeneEditorBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.GENE_EDITOR_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.GeneEditorBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.GeneEditorBlockEntity) be);
        }
    }

    public static final class XrayMachineBlock extends MachineBlock {
        public XrayMachineBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.XrayMachineBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
                    && level.getBlockEntity(pos) instanceof LifeBlockEntities.XrayMachineBlockEntity xrayBe) {
                return xrayBe.scanPatient(serverLevel, pos, serverPlayer);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** B-046 iv_stand block with has_bag property. */
    public static final class IvStandBlock extends Block implements EntityBlock {
        public static final BooleanProperty HAS_BAG = BooleanProperty.create("has_bag");
        private static final VoxelShape SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 16.0D, 12.0D);

        public IvStandBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(HAS_BAG, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HAS_BAG);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return state.hasProperty(HAS_BAG) && state.getValue(HAS_BAG) ? 15 : 0;
        }

        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.IvStandBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.IV_STAND_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.IvStandBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.IvStandBlockEntity) be);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof LifeBlockEntities.IvStandBlockEntity ivBe)) {
                return InteractionResult.SUCCESS;
            }
            if (stack.is(EarthLifeSciences.IV_BAG.get()) && ivBe.bag().isEmpty()) {
                ivBe.setBag(stack.split(1));
                return InteractionResult.SUCCESS;
            }
            if (stack.isEmpty() && !ivBe.bag().isEmpty()) {
                ItemStack removed = ivBe.bag();
                ivBe.setBag(ItemStack.EMPTY);
                if (!player.getInventory().add(removed)) {
                    player.drop(removed, false);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
    }

    public static final class AnesthesiaMachineBlock extends MachineBlock {
        public AnesthesiaMachineBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.AnesthesiaMachineBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide() || type != EarthLifeSciences.ANESTHESIA_MACHINE_BE.get()) {
                return null;
            }
            return (lvl, pos, st, be) -> LifeBlockEntities.AnesthesiaMachineBlockEntity.serverTick(lvl, pos, st, (LifeBlockEntities.AnesthesiaMachineBlockEntity) be);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            InteractionResult supplyRes = tryShiftSupplyAction(stack, level, pos, player);
            if (supplyRes != InteractionResult.PASS) {
                return supplyRes;
            }
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)
                    || !(level.getBlockEntity(pos) instanceof LifeBlockEntities.AnesthesiaMachineBlockEntity amBe)) {
                return InteractionResult.SUCCESS;
            }
            if (!LifeLoreIntegration.knows(sp, LifeLoreIntegration.NODE_ANESTHESIOLOGY)) {
                sp.sendOverlayMessage(LifeItems.failMsg("lore_locked"));
                return InteractionResult.FAIL;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            var fuelOpt = LifeSurvivalCompat.resolveAnesthesiaFuel(id);
            if (fuelOpt.isPresent()) {
                stack.shrink(1);
                amBe.loadAgent(fuelOpt.get().agentId(), fuelOpt.get().ticks());
                return InteractionResult.SUCCESS;
            }
            return super.useWithoutItem(state, level, pos, player, hit);
        }
    }

    public static final class ClinicDeskBlock extends MachineBlock {
        public ClinicDeskBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LifeBlockEntities.ClinicDeskBlockEntity(pos, state);
        }
    }
}
