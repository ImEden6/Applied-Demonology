package com.mervyn.applieddemonology.item;

import java.util.List;

import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.registry.ModDataComponents;

import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class PactWandItem extends Item {
    public PactWandItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof IBoundSpiritMachine || be instanceof CraftingBlockEntity || be instanceof RitualPatternProviderBlockEntity) {
            if (!level.isClientSide) {
                GlobalPos target = GlobalPos.of(level.dimension(), pos);
                stack.set(ModDataComponents.WAND_TARGET.get(), target);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
                if (player != null) {
                    player.displayClientMessage(Component.translatable(
                            "message.applied_demonology.wand_bound",
                            pos.getX(), pos.getY(), pos.getZ()
                    ), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(ModDataComponents.WAND_TARGET.get())) {
            if (!level.isClientSide) {
                stack.remove(ModDataComponents.WAND_TARGET.get());
                player.displayClientMessage(Component.translatable("message.applied_demonology.wand_cleared"), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GlobalPos target = stack.get(ModDataComponents.WAND_TARGET.get());
        if (target != null) {
            BlockPos p = target.pos();
            tooltip.add(Component.translatable("tooltip.applied_demonology.wand_target", p.getX(), p.getY(), p.getZ())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tooltip.add(Component.translatable("tooltip.applied_demonology.wand_hint")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
