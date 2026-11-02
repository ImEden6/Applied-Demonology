package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.common.item.tool.SoulGemItem;
import com.klikli_dev.occultism.util.EntityUtil;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class ContainmentCraftingUnitBlock extends AbstractCraftingUnitBlock<ContainmentCraftingBlockEntity> {
    public static final BooleanProperty BREACHED = BooleanProperty.create("breached");

    public ContainmentCraftingUnitBlock(ICraftingUnitType type) {
        super(metalProps().noOcclusion(), type);
        this.registerDefaultState(defaultBlockState()
                .setValue(FORMED, false)
                .setValue(POWERED, false)
                .setValue(BREACHED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BREACHED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ContainmentCraftingBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get()
                ? (BlockEntityTicker<T>) (lvl, pos, st, be) -> ((ContainmentCraftingBlockEntity) be).serverTick(lvl, pos, st)
                : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack heldItem, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ContainmentCraftingBlockEntity containmentBe)) {
            return super.useItemOn(heldItem, state, level, pos, player, hand, hit);
        }

        if (heldItem.getItem() instanceof SoulGemItem) {
            if (!level.isClientSide) {
                if (heldItem.has(DataComponents.ENTITY_DATA)) {
                    if (!containmentBe.hasBoundSpirit() || containmentBe.isBreached()) {
                        CustomData customData = heldItem.get(DataComponents.ENTITY_DATA);
                        if (customData != null) {
                            CompoundTag tag = customData.copyTag();
                            EntityType<?> type = EntityUtil.entityTypeFromNbt(tag);
                            SpiritTier tier = SpiritTier.fromEntityType(type);
                            if (tier != SpiritTier.NONE) {
                                containmentBe.bindSpirit(tag, tier);
                                heldItem.remove(DataComponents.ENTITY_DATA);
                                player.setItemInHand(hand, heldItem);
                                player.displayClientMessage(Component.translatable("message.applied_demonology.spirit_bound", tier.getSerializedName()), true);
                                return ItemInteractionResult.sidedSuccess(false);
                            }
                        }
                    }
                } else {
                    if (containmentBe.hasBoundSpirit() && !containmentBe.isBreached()) {
                        CompoundTag tag = containmentBe.getBoundSpiritTag();
                        if (tag != null) {
                            heldItem.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
                            containmentBe.unbindSpirit();
                            player.setItemInHand(hand, heldItem);
                            player.displayClientMessage(Component.translatable("message.applied_demonology.spirit_extracted"), true);
                            return ItemInteractionResult.sidedSuccess(false);
                        }
                    }
                }
            } else {
                return ItemInteractionResult.sidedSuccess(true);
            }
        }

        return super.useItemOn(heldItem, state, level, pos, player, hand, hit);
    }
}
