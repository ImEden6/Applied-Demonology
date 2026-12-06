package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.part.BindingStrainEmitterPart;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public final class BindingStrainEmitterRenderer {
    private BindingStrainEmitterRenderer() {
    }

    public static void render(BindingStrainEmitterPart part, PoseStack poseStack, MultiBufferSource buffers) {
        Direction side = part.getSide();
        if (side == null) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5 + side.getStepX() * 0.34, 0.5 + side.getStepY() * 0.34 + 0.16, 0.5 + side.getStepZ() * 0.34);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        float scale = 0.009f;
        poseStack.scale(scale, -scale, scale);

        Font font = Minecraft.getInstance().font;
        Component comp;
        int color;
        if (!part.hasTarget()) {
            comp = Component.translatable("monitor.applied_demonology.unlinked");
            color = 0xAAAAAA;
        } else if (part.isTargetBreached()) {
            comp = Component.translatable("monitor.applied_demonology.breach");
            color = 0xFF3333;
        } else {
            int pct = Math.round(part.getMeasuredStrain() * 100.0f);
            comp = Component.literal(pct + "% / " + part.getThresholdPercent() + "%");
            color = part.isEmitting() ? 0xFF4526 : 0x38E8D8;
        }

        float w = font.width(comp);
        font.drawInBatch(comp, -w / 2.0f, -4.0f, color, false, poseStack.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0x66000000, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
