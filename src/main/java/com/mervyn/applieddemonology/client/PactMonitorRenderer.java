package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.part.PactMonitorPart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import appeng.api.orientation.BlockOrientation;
import appeng.client.render.BlockEntityRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

public final class PactMonitorRenderer {
    private PactMonitorRenderer() {
    }

    public static void render(PactMonitorPart part, PoseStack poseStack, MultiBufferSource buffers) {
        if (part.getSide() == null) {
            return;
        }
        poseStack.pushPose();

        BlockOrientation orientation = BlockOrientation.get(part.getSide(), part.getSpin());
        poseStack.translate(0.5, 0.5, 0.5);
        BlockEntityRenderHelper.rotateToFace(poseStack, orientation);
        poseStack.translate(0, 0.05, 0.51);

        Font font = Minecraft.getInstance().font;
        float scale = 0.0085f;
        poseStack.scale(scale, -scale, scale);

        if (!part.hasTarget()) {
            drawCentered(font, Component.translatable("monitor.applied_demonology.unlinked"), 0, -4, 0xAAAAAA, poseStack, buffers);
        } else if (part.isDisplayBreached()) {
            drawCentered(font, Component.translatable("monitor.applied_demonology.breach"), 0, -10, 0xFF3333, poseStack, buffers);
            drawBar(poseStack, buffers, 1.0f, 0xFFFF2222);
        } else if (part.getDisplayTier() == SpiritTier.NONE) {
            drawCentered(font, Component.translatable("monitor.applied_demonology.empty"), 0, -4, 0xAAAAAA, poseStack, buffers);
        } else {
            SpiritTier tier = part.getDisplayTier();
            String label;
            int labelColor;
            if (part.isDisplayMixedTiers()) {
                label = Component.translatable("monitor.applied_demonology.mixed_spirits", part.getDisplayUnitCount()).getString();
                labelColor = 0xE2CC95;
            } else {
                label = !part.getDisplaySpiritName().isEmpty()
                        ? part.getDisplaySpiritName()
                        : Component.translatable("spirit_tier.applied_demonology." + tier.getSerializedName()).getString();
                if (part.getDisplayUnitCount() > 1) {
                    label = label + " x" + part.getDisplayUnitCount();
                }
                labelColor = tier.getColor();
            }
            if (label.length() > 12) {
                label = label.substring(0, 12);
            }
            drawCentered(font, Component.literal(label), 0, -15, labelColor, poseStack, buffers);

            StrainBand band = part.getDisplayBand();
            int pct = Math.round(part.getDisplayStrain() * 100.0f);
            int bandColor = switch (band) {
                case CALM -> 0x55FF55;
                case STRAINED -> 0xFFAA00;
                case CRITICAL -> 0xFF4444;
                case BREACH -> 0xAA0000;
            };
            String status = Component.translatable("strain_band.applied_demonology." + band.getSerializedName()).getString()
                    + " " + pct + "%";
            drawCentered(font, Component.literal(status), 0, -3, bandColor, poseStack, buffers);

            drawBar(poseStack, buffers, part.getDisplayStrain(), 0xFF000000 | bandColor);
        }

        poseStack.popPose();
    }

    private static void drawCentered(Font font, Component text, float x, float y, int color,
            PoseStack poseStack, MultiBufferSource buffers) {
        float width = font.width(text);
        font.drawInBatch(text, x - width / 2.0f, y, color, false, poseStack.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    private static void drawBar(PoseStack poseStack, MultiBufferSource buffers, float fraction, int argb) {
        float clamped = Math.max(0.0f, Math.min(1.0f, fraction));
        float left = -28.0f;
        float right = 28.0f;
        float top = 9.0f;
        float bottom = 14.0f;
        float innerLeft = left + 1.0f;
        float innerRight = right - 1.0f;
        float fillRight = innerLeft + (innerRight - innerLeft) * clamped;

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer track = buffers.getBuffer(RenderType.textBackground());
        fillRect(track, mat, left, top, right, bottom, 0xFF6B532B, 0.004f, LightTexture.FULL_BRIGHT);
        fillRect(track, mat, innerLeft, top + 1.0f, innerRight, bottom - 1.0f, 0xFF14111C, 0.006f, LightTexture.FULL_BRIGHT);
        if (clamped > 0.005f) {
            VertexConsumer fill = buffers.getBuffer(ModRenderTypes.siphonBeam());
            fillColorQuad(fill, mat, innerLeft, top + 1.0f, Math.max(innerLeft + 1.0f, fillRight), bottom - 1.0f, argb);
        }
    }

    private static void fillRect(VertexConsumer vc, Matrix4f mat, float x1, float y1, float x2, float y2, int argb, float z, int light) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        vc.addVertex(mat, x1, y2, z).setColor(r, g, b, a).setLight(light);
        vc.addVertex(mat, x2, y2, z).setColor(r, g, b, a).setLight(light);
        vc.addVertex(mat, x2, y1, z).setColor(r, g, b, a).setLight(light);
        vc.addVertex(mat, x1, y1, z).setColor(r, g, b, a).setLight(light);
    }

    private static void fillColorQuad(VertexConsumer vc, Matrix4f mat, float x1, float y1, float x2, float y2, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        vc.addVertex(mat, x1, y2, 0.01f).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, 0.01f).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y1, 0.01f).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, 0.01f).setColor(r, g, b, a);
    }
}
