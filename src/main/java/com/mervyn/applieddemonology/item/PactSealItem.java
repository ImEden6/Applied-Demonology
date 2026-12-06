package com.mervyn.applieddemonology.item;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritBreachHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class PactSealItem extends Item {
    public PactSealItem() {
        super(new Properties().stacksTo(64));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof IBoundSpiritMachine machine)) {
            return InteractionResult.PASS;
        }

        if (machine.isBreached()) {
            if (!level.isClientSide) {
                boolean recalled = machine.repairBreach(level, pos);
                SpiritBreachHelper.awardAdvancement(player, "breach_repaired", "repaired");
                if (player == null || !player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0f, 1.1f);
                    serverLevel.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            20, 0.4, 0.4, 0.4, 0.15);
                }
                if (player != null) {
                    player.displayClientMessage(Component.translatable(
                            recalled ? "message.applied_demonology.seal_repaired_recalled" : "message.applied_demonology.seal_repaired_empty"
                    ), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (machine.hasBoundSpirit() && machine.getBindingStrain() > 0.0f) {
            if (!level.isClientSide) {
                float ventFraction = (float) (double) AppliedDemonologyConfig.SERVER.pactSealVentFraction.get();
                machine.ventStrainFraction(ventFraction);
                if (player == null || !player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.4f);
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                            12, 0.35, 0.35, 0.35, 0.03);
                }
                if (player != null) {
                    int pct = Math.round(machine.getStrainFraction() * 100.0f);
                    player.displayClientMessage(Component.translatable("message.applied_demonology.seal_vented", pct), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }
}
