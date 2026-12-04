package com.mervyn.applieddemonology.client;

import java.util.List;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

public class CastingItemRenderer implements BlockEntityRenderer<RitualPatternProviderBlockEntity> {
    public static final ModelResourceLocation ELDRITCH_RING_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "block/eldritch_ring"));

    private static final ResourceLocation SIGIL =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/entity/pentacle_sigil.png");

    private final ItemRenderer itemRenderer;
    private final BlockRenderDispatcher blockRenderer;

    public CastingItemRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.blockRenderer = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(RitualPatternProviderBlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }

        float time = be.getLevel().getGameTime() % 24000L + partialTick;
        boolean active = be.getBlockState().getValue(RitualPatternProviderBlock.RITUAL_ACTIVE);

        if (be.getTier() == RitualProviderTier.ELDRITCH) {
            renderSwayingEldritchRing(poseStack, buffers, time, active);
        }

        ItemStack stack = be.getLogic().getCastingItem();
        if (stack.isEmpty() || !active) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5f, 1.08f + Mth.sin(time * 0.08f) * 0.06f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.5f));
        poseStack.scale(0.6f, 0.6f, 0.6f);
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, be.getLevel(), 0);
        poseStack.popPose();

        if (IrisCompat.isRenderingShadowPass()) {
            return;
        }

        boolean irisFallback = ModRenderTypes.useIrisFallback();
        renderPentacleAura(poseStack, buffers.getBuffer(ModRenderTypes.occultGlow(SIGIL)), time, irisFallback);

        List<BlockPos> activeBowls = be.getLogic().getActiveBowlPositions();
        if (!activeBowls.isEmpty()) {
            VertexConsumer beamVc = buffers.getBuffer(ModRenderTypes.siphonBeam());
            BlockPos origin = be.getBlockPos();
            for (BlockPos bowlPos : activeBowls) {
                float dx = bowlPos.getX() - origin.getX();
                float dy = bowlPos.getY() - origin.getY();
                float dz = bowlPos.getZ() - origin.getZ();
                renderEnergyArc(poseStack, beamVc, dx + 0.5f, dy + 0.45f, dz + 0.5f, 0.5f, 1.08f, 0.5f, time);
            }
        }
    }

    private void renderSwayingEldritchRing(PoseStack poseStack, MultiBufferSource buffers, float time, boolean active) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(ELDRITCH_RING_MODEL);
        poseStack.pushPose();
        float speed = active ? 2.4f : 1.0f;
        float bob = Mth.sin(time * 0.055f * speed) * 0.045f;
        float swayX = Mth.sin(time * 0.04f * speed) * (active ? 7.5f : 4.0f);
        float swayZ = Mth.cos(time * 0.035f * speed) * (active ? 7.5f : 4.0f);
        float spin = active ? time * 1.8f : Mth.sin(time * 0.02f) * 12.0f;

        poseStack.translate(0.5f, 0.78f + bob, 0.5f);
        poseStack.mulPose(Axis.XP.rotationDegrees(swayX));
        poseStack.mulPose(Axis.ZP.rotationDegrees(swayZ));
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.translate(-0.5f, -0.5f, -0.5f);

        this.blockRenderer.getModelRenderer().renderModel(
                poseStack.last(),
                buffers.getBuffer(RenderType.solid()),
                null,
                model,
                1.0f, 1.0f, 1.0f,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY,
                RenderType.solid()
        );
        poseStack.popPose();
    }

    private static void renderPentacleAura(PoseStack poseStack, VertexConsumer vc, float time, boolean irisFallback) {
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.96f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.6f));
        PoseStack.Pose pose = poseStack.last();
        float r = 0.95f + 0.06f * Mth.sin(time * 0.1f);
        int alpha = (int) (165 + 65 * Mth.sin(time * 0.14f));
        ModRenderTypes.emitGlowVertex(vc, pose, -r, 0, -r, 0, 1, 157, 78, 221, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, -r, 0, r, 0, 0, 157, 78, 221, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, r, 0, r, 1, 0, 157, 78, 221, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, r, 0, -r, 1, 1, 157, 78, 221, alpha, irisFallback);
        poseStack.popPose();
    }

    private static void renderEnergyArc(PoseStack poseStack, VertexConsumer vc,
            float sx, float sy, float sz, float ex, float ey, float ez, float time) {
        PoseStack.Pose pose = poseStack.last();
        int segments = 10;
        float halfWidth = 0.035f;
        float dx = ex - sx;
        float dz = ez - sz;
        float len = Mth.sqrt(dx * dx + dz * dz);
        float px = len > 0.001f ? (-dz / len) * halfWidth : halfWidth;
        float pz = len > 0.001f ? (dx / len) * halfWidth : 0.0f;

        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            float x0 = Mth.lerp(t0, sx, ex);
            float z0 = Mth.lerp(t0, sz, ez);
            float y0 = Mth.lerp(t0, sy, ey) + Mth.sin(t0 * Mth.PI) * 0.65f + Mth.sin(time * 0.25f + t0 * 6.0f) * 0.04f;

            float x1 = Mth.lerp(t1, sx, ex);
            float z1 = Mth.lerp(t1, sz, ez);
            float y1 = Mth.lerp(t1, sy, ey) + Mth.sin(t1 * Mth.PI) * 0.65f + Mth.sin(time * 0.25f + t1 * 6.0f) * 0.04f;

            int a = (int) (110 + 90 * Mth.sin(t0 * Mth.PI));
            vc.addVertex(pose, x0, y0 - halfWidth, z0).setColor(157, 78, 221, a);
            vc.addVertex(pose, x0, y0 + halfWidth, z0).setColor(235, 190, 255, a);
            vc.addVertex(pose, x1, y1 + halfWidth, z1).setColor(235, 190, 255, a);
            vc.addVertex(pose, x1, y1 - halfWidth, z1).setColor(157, 78, 221, a);

            vc.addVertex(pose, x0 - px, y0, z0 - pz).setColor(157, 78, 221, a);
            vc.addVertex(pose, x0 + px, y0, z0 + pz).setColor(235, 190, 255, a);
            vc.addVertex(pose, x1 + px, y1, z1 + pz).setColor(235, 190, 255, a);
            vc.addVertex(pose, x1 - px, y1, z1 - pz).setColor(157, 78, 221, a);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(RitualPatternProviderBlockEntity blockEntity) {
        return blockEntity.getLogic().isCasting();
    }
}
