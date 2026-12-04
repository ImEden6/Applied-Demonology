package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SpiritWispRenderer<T extends BlockEntity & IBoundSpiritMachine> implements BlockEntityRenderer<T> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/entity/spirit_wisp.png");
    private static final ResourceLocation HALO =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/entity/spirit_halo.png");
    private static final ResourceLocation RUNES =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/block/containment_unit_glow.png");
    private static final ResourceLocation CRACKS =
            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "textures/block/containment_unit_cracks.png");

    private final ItemRenderer itemRenderer;

    public SpiritWispRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(T be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.isBreached() || be.getLevel() == null) {
            return;
        }

        if (be instanceof SpiritProcessingChamberBlockEntity chamber && chamber.isProcessing()) {
            ItemStack activeInput = chamber.getActiveInput();
            if (!activeInput.isEmpty()) {
                float itemTime = be.getLevel().getGameTime() % 24000L + partialTick;
                poseStack.pushPose();
                poseStack.translate(0.5f, 0.42f + Mth.sin(itemTime * 0.12f) * 0.04f, 0.5f);
                poseStack.mulPose(Axis.YP.rotationDegrees(itemTime * 4.0f));
                poseStack.scale(0.45f, 0.45f, 0.45f);
                itemRenderer.renderStatic(activeInput, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, poseStack, buffers, be.getLevel(), 0);
                poseStack.popPose();
            }
        }

        if (IrisCompat.isRenderingShadowPass()) {
            return;
        }

        SpiritTier tier = be.getBoundTier();
        if (tier == SpiritTier.NONE) {
            return;
        }

        boolean irisFallback = ModRenderTypes.useIrisFallback();
        float strain = be.getStrainFraction();
        float speed = tier == SpiritTier.MARID ? 0.7f : 1.0f;
        float time = (be.getLevel().getGameTime() % 24000L + partialTick) * 0.05f * speed * (1.0f + strain * 3.0f)
                + (be.getBlockPos().hashCode() & 63);

        int baseColor = tier.getColor();
        int activeColor = strain >= 0.75f
                ? lerpColor(baseColor, 0xFF6B5A, (strain - 0.75f) * 4.0f)
                : baseColor;

        if (strain >= 0.50f) {
            float pulse = 0.5f + 0.5f * Mth.sin(time * (2.5f + strain * 7.0f));
            int runeAlpha = (int) Mth.lerp(pulse, 90.0f, 210.0f);
            shell(poseStack, buffers.getBuffer(ModRenderTypes.occultGlow(RUNES)), activeColor, runeAlpha, irisFallback);
        }

        if (strain >= 0.75f) {
            float crackT = (strain - 0.75f) * 4.0f;
            int crackColor = lerpColor(0xFF4526, 0xFFF2E6, crackT);
            int crackAlpha = (int) Mth.clamp(crackT * 235.0f, 30.0f, 235.0f);
            shell(poseStack, buffers.getBuffer(ModRenderTypes.occultGlow(CRACKS)), crackColor, crackAlpha, irisFallback);
        }

        float size = switch (tier) {
            case FOLIOT -> 0.11f;
            case DJINNI -> 0.14f;
            case AFRIT -> 0.16f;
            default -> 0.19f;
        };

        float shake = Math.max(0.0f, strain - 0.5f) * 0.07f;
        float x = 0.5f + Mth.sin(time * 31.0f) * shake;
        float y = 0.5f + Mth.sin(time * 1.3f) * 0.05f + Mth.sin(time * 27.0f) * shake;
        float z = 0.5f + Mth.cos(time * 29.0f) * shake;

        VertexConsumer wispVc = buffers.getBuffer(ModRenderTypes.spiritWisp(TEXTURE));
        float haloPulse = 1.0f + 0.15f * Mth.sin(time * 2.2f);
        sprite(poseStack, wispVc, x, y, z, size * 1.65f * haloPulse, activeColor, 110, irisFallback);
        sprite(poseStack, wispVc, x, y, z, size, activeColor, 235, irisFallback);

        int motes = tier == SpiritTier.MARID ? 4 : 3;
        for (int i = 0; i < motes; i++) {
            float a = time * 2.0f + i * Mth.TWO_PI / motes;
            sprite(poseStack, wispVc, x + Mth.cos(a) * 0.21f, y + Mth.sin(a * 1.7f) * 0.08f, z + Mth.sin(a) * 0.21f,
                    size * 0.35f, activeColor, 175, irisFallback);
        }

        renderOrbitingHalo(poseStack, buffers.getBuffer(ModRenderTypes.occultGlow(HALO)), x, y, z, size * 2.0f, time, activeColor, irisFallback);
    }

    private static void renderOrbitingHalo(PoseStack poseStack, VertexConsumer vc, float cx, float cy, float cz,
            float radius, float time, int color, boolean irisFallback) {
        poseStack.pushPose();
        poseStack.translate(cx, cy, cz);
        poseStack.mulPose(Axis.XP.rotationDegrees(22.0f * Mth.sin(time * 0.6f)));
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 35.0f));
        PoseStack.Pose pose = poseStack.last();

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = 185;

        ModRenderTypes.emitGlowVertex(vc, pose, -radius, 0, -radius, 0, 1, r, g, b, a, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, -radius, 0, radius, 0, 0, r, g, b, a, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, radius, 0, radius, 1, 0, r, g, b, a, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, radius, 0, -radius, 1, 1, r, g, b, a, irisFallback);
        poseStack.popPose();
    }

    private static void shell(PoseStack poseStack, VertexConsumer vc, int color, int alpha, boolean irisFallback) {
        alpha = Mth.clamp(alpha, 0, 255);
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        for (Direction dir : Direction.values()) {
            poseStack.pushPose();
            poseStack.translate(0.5f, 0.5f, 0.5f);
            poseStack.mulPose(dir.getRotation());
            poseStack.translate(0.0f, 0.502f, 0.0f);
            PoseStack.Pose pose = poseStack.last();
            ModRenderTypes.emitGlowVertex(vc, pose, -0.5f, 0, -0.5f, 0, 1, r, g, b, alpha, irisFallback);
            ModRenderTypes.emitGlowVertex(vc, pose, -0.5f, 0, 0.5f, 0, 0, r, g, b, alpha, irisFallback);
            ModRenderTypes.emitGlowVertex(vc, pose, 0.5f, 0, 0.5f, 1, 0, r, g, b, alpha, irisFallback);
            ModRenderTypes.emitGlowVertex(vc, pose, 0.5f, 0, -0.5f, 1, 1, r, g, b, alpha, irisFallback);
            poseStack.popPose();
        }
    }

    private static void sprite(PoseStack poseStack, VertexConsumer vc, float x, float y, float z, float size, int color,
            int alpha, boolean irisFallback) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        PoseStack.Pose pose = poseStack.last();
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        ModRenderTypes.emitGlowVertex(vc, pose, -size, -size, 0, 0, 1, r, g, b, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, size, -size, 0, 1, 1, r, g, b, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, size, size, 0, 1, 0, r, g, b, alpha, irisFallback);
        ModRenderTypes.emitGlowVertex(vc, pose, -size, size, 0, 0, 0, r, g, b, alpha, irisFallback);
        poseStack.popPose();
    }

    private static int lerpColor(int c1, int c2, float t) {
        float clamped = Mth.clamp(t, 0.0f, 1.0f);
        int r = (int) Mth.lerp(clamped, (c1 >> 16) & 0xFF, (c2 >> 16) & 0xFF);
        int g = (int) Mth.lerp(clamped, (c1 >> 8) & 0xFF, (c2 >> 8) & 0xFF);
        int b = (int) Mth.lerp(clamped, c1 & 0xFF, c2 & 0xFF);
        return (r << 16) | (g << 8) | b;
    }
}
