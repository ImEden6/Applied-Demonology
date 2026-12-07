package com.mervyn.applieddemonology.client;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.item.PactWandItem;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.Util;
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
    @Nullable
    private static GlobalPos pingTarget;
    private static long pingExpiresAt = 0L;

    private PactWandHighlightRenderer() {
    }

    public static void highlightBlock(GlobalPos pos, long durationMs) {
        pingTarget = pos;
        pingExpiresAt = Util.getMillis() + durationMs;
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

        boolean hasPing = pingTarget != null
                && Util.getMillis() < pingExpiresAt
                && pingTarget.dimension().equals(level.dimension());
        if (pingTarget != null && Util.getMillis() >= pingExpiresAt) {
            pingTarget = null;
        }

        RitualPatternProviderBlockEntity linkedProvider = null;
        ItemStack wand = ItemStack.EMPTY;
        if (player.getMainHandItem().getItem() instanceof PactWandItem) {
            wand = player.getMainHandItem();
        } else if (player.getOffhandItem().getItem() instanceof PactWandItem) {
            wand = player.getOffhandItem();
        }
        if (!wand.isEmpty()) {
            GlobalPos target = wand.get(ModDataComponents.WAND_TARGET.get());
            if (target != null && target.dimension().equals(level.dimension())) {
                BlockEntity be = level.getBlockEntity(target.pos());
                if (be instanceof RitualPatternProviderBlockEntity provider
                        && !provider.getLogic().getCachedSecondaryBowlPositions().isEmpty()) {
                    linkedProvider = provider;
                }
            }
        }

        if (!hasPing && linkedProvider == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        if (linkedProvider != null) {
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            for (BlockPos bowlPos : linkedProvider.getLogic().getCachedSecondaryBowlPositions()) {
                LevelRenderer.renderLineBox(
                        poseStack, lines,
                        bowlPos.getX() + 0.1, bowlPos.getY() + 0.02, bowlPos.getZ() + 0.1,
                        bowlPos.getX() + 0.9, bowlPos.getY() + 0.35, bowlPos.getZ() + 0.9,
                        0.62f, 0.30f, 0.87f, 0.9f
                );
            }
            buffers.endBatch(RenderType.lines());
        }

        if (hasPing && pingTarget != null) {
            VertexConsumer xray = buffers.getBuffer(ModRenderTypes.xrayLines());
            BlockPos p = pingTarget.pos();
            LevelRenderer.renderLineBox(
                    poseStack, xray,
                    p.getX() - 0.02, p.getY() - 0.02, p.getZ() - 0.02,
                    p.getX() + 1.02, p.getY() + 1.02, p.getZ() + 1.02,
                    0.89f, 0.73f, 0.39f, 1.0f
            );
            buffers.endBatch(ModRenderTypes.xrayLines());
        }

        poseStack.popPose();
    }
}
