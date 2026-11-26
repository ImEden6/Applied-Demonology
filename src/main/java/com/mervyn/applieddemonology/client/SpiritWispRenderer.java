package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import appeng.block.crafting.AbstractCraftingUnitBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

public class SpiritWispRenderer implements BlockEntityRenderer<ContainmentCraftingBlockEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/entity/spirit_wisp.png");
    private static final ResourceLocation RUNES =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/block/containment_unit_glow.png");
    private static final ResourceLocation CRACKS =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/block/containment_unit_cracks.png");

    public SpiritWispRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ContainmentCraftingBlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.isBreached() || be.getLevel() == null) {
            return;
        }

        SpiritTier tier = be.getBoundTier();
        float speed = tier == SpiritTier.MARID ? 0.6f : 1.0f;
        float strain = be.getStrainFraction();
        float time = (be.getLevel().getGameTime() % 24000L + partialTick) * 0.05f * speed * (1.0f + strain * 3.0f)
                + (be.getBlockPos().hashCode() & 63);

        BlockState state = be.getBlockState();
        if (state.getValue(AbstractCraftingUnitBlock.FORMED) && state.getValue(AbstractCraftingUnitBlock.POWERED)) {
            int runeAlpha = 180;
            if (strain > 0.3f) {
                float pulse = 0.5f + 0.5f * Mth.sin(time * (2.0f + strain * 6.0f));
                runeAlpha = (int) Mth.lerp(pulse, 140.0f, 255.0f);
            }
            shell(poseStack, buffers.getBuffer(RenderType.eyes(RUNES)), runeAlpha);
        }

        if (tier == SpiritTier.NONE) {
            return;
        }

        int color = switch (tier) {
            case FOLIOT -> 0x6EE678;
            case DJINNI -> 0x5A96FF;
            case AFRIT -> 0xFF6E32;
            default -> 0x28C8BE;
        };
        float size = switch (tier) {
            case FOLIOT -> 0.11f;
            case DJINNI -> 0.14f;
            case AFRIT -> 0.15f;
            default -> 0.19f;
        };

        float shake = Math.max(0.0f, strain - 0.5f) * 0.08f;

        if (strain > 0.8f) {
            shell(poseStack, buffers.getBuffer(RenderType.eyes(CRACKS)), (int) ((strain - 0.8f) * 5.0f * 255));
        }

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        float x = 0.5f + Mth.sin(time * 31.0f) * shake;
        float y = 0.5f + Mth.sin(time * 1.3f) * 0.05f + Mth.sin(time * 27.0f) * shake;
        float z = 0.5f + Mth.cos(time * 29.0f) * shake;
        sprite(poseStack, vc, x, y, z, size, color, 235);

        int motes = tier == SpiritTier.MARID ? 4 : 3;
        for (int i = 0; i < motes; i++) {
            float a = time * 2.0f + i * Mth.TWO_PI / motes;
            sprite(poseStack, vc, x + Mth.cos(a) * 0.2f, y + Mth.sin(a * 1.7f) * 0.08f, z + Mth.sin(a) * 0.2f,
                    size * 0.35f, color, 170);
        }
    }

    private static void shell(PoseStack poseStack, VertexConsumer vc, int alpha) {
        alpha = Mth.clamp(alpha, 0, 255);
        for (Direction dir : Direction.values()) {
            poseStack.pushPose();
            poseStack.translate(0.5f, 0.5f, 0.5f);
            poseStack.mulPose(dir.getRotation());
            poseStack.translate(0.0f, 0.502f, 0.0f);
            PoseStack.Pose pose = poseStack.last();
            face(vc, pose, -0.5f, -0.5f, 0, 1, alpha);
            face(vc, pose, -0.5f, 0.5f, 0, 0, alpha);
            face(vc, pose, 0.5f, 0.5f, 1, 0, alpha);
            face(vc, pose, 0.5f, -0.5f, 1, 1, alpha);
            poseStack.popPose();
        }
    }

    private static void face(VertexConsumer vc, PoseStack.Pose pose, float x, float z, float u, float v, int alpha) {
        vc.addVertex(pose, x, 0, z)
                .setColor(alpha, alpha, alpha, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    private static void sprite(PoseStack poseStack, VertexConsumer vc, float x, float y, float z, float size, int color,
            int alpha) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        PoseStack.Pose pose = poseStack.last();
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        vertex(vc, pose, -size, -size, 0, 1, r, g, b, alpha);
        vertex(vc, pose, size, -size, 1, 1, r, g, b, alpha);
        vertex(vc, pose, size, size, 1, 0, r, g, b, alpha);
        vertex(vc, pose, -size, size, 0, 0, r, g, b, alpha);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int r,
            int g, int b, int a) {
        vc.addVertex(pose, x, y, 0)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }
}
