package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class CastingItemRenderer implements BlockEntityRenderer<RitualPatternProviderBlockEntity> {
    private final ItemRenderer itemRenderer;

    public CastingItemRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(RitualPatternProviderBlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        ItemStack stack = be.getLogic().getCastingItem();
        if (stack.isEmpty() || be.getLevel() == null
                || !be.getBlockState().getValue(RitualPatternProviderBlock.RITUAL_ACTIVE)) {
            return;
        }

        float time = be.getLevel().getGameTime() % 24000L + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.5f, 1.05f + Mth.sin(time * 0.08f) * 0.06f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.5f));
        poseStack.scale(0.6f, 0.6f, 0.6f);
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, be.getLevel(), 0);
        poseStack.popPose();
    }
}
