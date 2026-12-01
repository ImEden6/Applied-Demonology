package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.item.PactWandItem;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class PactWandHighlightRenderer {
    private PactWandHighlightRenderer() {
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) {
            return;
        }
        ItemStack wand = ItemStack.EMPTY;
        if (player.getMainHandItem().getItem() instanceof PactWandItem) {
            wand = player.getMainHandItem();
        } else if (player.getOffhandItem().getItem() instanceof PactWandItem) {
            wand = player.getOffhandItem();
        }
        if (wand.isEmpty()) {
            return;
        }

        GlobalPos target = wand.get(ModDataComponents.WAND_TARGET.get());
        if (target == null || !target.dimension().equals(level.dimension())) {
            return;
        }

        BlockEntity be = level.getBlockEntity(target.pos());
        if (!(be instanceof RitualPatternProviderBlockEntity provider)) {
            return;
        }

        var bowls = provider.getLogic().getCachedSecondaryBowlPositions();
        if (bowls.isEmpty()) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        for (BlockPos bowlPos : bowls) {
            LevelRenderer.renderLineBox(
                    poseStack, lines,
                    bowlPos.getX() + 0.1, bowlPos.getY() + 0.02, bowlPos.getZ() + 0.1,
                    bowlPos.getX() + 0.9, bowlPos.getY() + 0.35, bowlPos.getZ() + 0.9,
                    0.62f, 0.30f, 0.87f, 0.9f
            );
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
