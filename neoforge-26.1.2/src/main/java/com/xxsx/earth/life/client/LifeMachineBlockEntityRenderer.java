package com.xxsx.earth.life.client;

import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xxsx.earth.life.LifeBlockEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Live 3D BlockEntityRenderer for Earth: Life Sciences biotech stations & IV Stand.
 */
public final class LifeMachineBlockEntityRenderer<T extends BlockEntity>
        implements BlockEntityRenderer<T, LifeMachineBlockEntityRenderer.LifeRenderState> {

    private final ItemModelResolver itemModelResolver;

    public LifeMachineBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemModelResolver = ctx.itemModelResolver();
    }


    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(0.5D, 1.25D, 0.5D);
    }

    @Override
    public LifeRenderState createRenderState() {
        return new LifeRenderState();
    }

    @Override
    public void extractRenderState(T be, LifeRenderState state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, state, crumbling);
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        state.animTime = gameTime + partialTick;
        state.fastSpin = be instanceof LifeBlockEntities.CentrifugeBlockEntity;
        state.isIvStand = be instanceof LifeBlockEntities.IvStandBlockEntity;
        state.item.clear();

        ItemStack stack = ItemStack.EMPTY;
        if (be instanceof LifeBlockEntities.PoweredMachineBlockEntity pm) {
            stack = pm.getDisplayItem();
        } else if (be instanceof LifeBlockEntities.IvStandBlockEntity iv) {
            stack = iv.bag();
        }
        if (!stack.isEmpty()) {
            itemModelResolver.updateForTopItem(state.item, stack, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        }
    }

    @Override
    public void submit(LifeRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        if (state.isIvStand) {
            poseStack.translate(0.5F, 0.82F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(state.animTime * 0.05F) * 8.0F));
            poseStack.scale(0.38F, 0.38F, 0.38F);
        } else {
            float bob = Mth.sin(state.animTime * 0.1F) * 0.025F;
            poseStack.translate(0.5F, 0.96F + bob, 0.5F);
            float speed = state.fastSpin ? 14.0F : 2.5F;
            poseStack.mulPose(Axis.YP.rotationDegrees((state.animTime * speed) % 360.0F));
            poseStack.scale(0.36F, 0.36F, 0.36F);
        }
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static final class LifeRenderState extends BlockEntityRenderState {
        public float animTime;
        public boolean fastSpin;
        public boolean isIvStand;
        public final ItemStackRenderState item = new ItemStackRenderState();
    }
}
