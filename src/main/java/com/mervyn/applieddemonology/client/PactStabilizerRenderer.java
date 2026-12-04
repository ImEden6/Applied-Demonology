package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.blockentity.PactStabilizerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

public class PactStabilizerRenderer implements BlockEntityRenderer<PactStabilizerBlockEntity> {
    public PactStabilizerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(PactStabilizerBlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || be.getVentingMask() == 0 || IrisCompat.isRenderingShadowPass()) {
            return;
        }

        float time = (be.getLevel().getGameTime() % 24000L + partialTick) * 0.15f;
        VertexConsumer vc = buffers.getBuffer(ModRenderTypes.siphonBeam());
        PoseStack.Pose pose = poseStack.last();

        for (Direction dir : Direction.values()) {
            if (!be.isVenting(dir)) {
                continue;
            }
            float dx = dir.getStepX();
            float dy = dir.getStepY();
            float dz = dir.getStepZ();
            renderTendril(pose, vc, dx, dy, dz, time, 0.0f);
            renderTendril(pose, vc, dx, dy, dz, time, Mth.PI);
        }
    }

    private static void renderTendril(PoseStack.Pose pose, VertexConsumer vc,
            float dx, float dy, float dz, float time, float phase) {
        int segments = 8;
        float px = dy != 0 ? 1.0f : 0.0f;
        float py = dx != 0 ? 1.0f : 0.0f;
        float pz = (px == 0 && py == 0) ? 1.0f : 0.0f;
        float halfW = 0.025f;

        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            float w0 = Mth.sin(t0 * Mth.PI) * 0.14f * Mth.sin(time * 1.8f + t0 * 6.0f + phase);
            float w1 = Mth.sin(t1 * Mth.PI) * 0.14f * Mth.sin(time * 1.8f + t1 * 6.0f + phase);

            float x0 = 0.5f + dx * t0 + px * w0;
            float y0 = 0.5f + dy * t0 + py * w0;
            float z0 = 0.5f + dz * t0 + pz * w0;

            float x1 = 0.5f + dx * t1 + px * w1;
            float y1 = 0.5f + dy * t1 + py * w1;
            float z1 = 0.5f + dz * t1 + pz * w1;

            int a = (int) (130 + 80 * Mth.sin(t0 * Mth.PI));
            vc.addVertex(pose, x0 - px * halfW, y0 - py * halfW, z0 - pz * halfW).setColor(56, 232, 216, a);
            vc.addVertex(pose, x0 + px * halfW, y0 + py * halfW, z0 + pz * halfW).setColor(180, 250, 245, a);
            vc.addVertex(pose, x1 + px * halfW, y1 + py * halfW, z1 + pz * halfW).setColor(180, 250, 245, a);
            vc.addVertex(pose, x1 - px * halfW, y1 - py * halfW, z1 - pz * halfW).setColor(56, 232, 216, a);
        }
    }
}
