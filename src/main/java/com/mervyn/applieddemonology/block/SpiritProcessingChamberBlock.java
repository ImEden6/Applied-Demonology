package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritBreachHelper;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.AEBaseEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class SpiritProcessingChamberBlock extends AEBaseEntityBlock<SpiritProcessingChamberBlockEntity> {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty BREACHED = BooleanProperty.create("breached");

    public SpiritProcessingChamberBlock() {
        super(metalProps().noOcclusion());
        this.registerDefaultState(defaultBlockState()
                .setValue(ACTIVE, false)
                .setValue(BREACHED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE, BREACHED);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return false;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritProcessingChamberBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.SPIRIT_PROCESSING_CHAMBER.get()
                ? (BlockEntityTicker<T>) (lvl, pos, st, be) -> ((SpiritProcessingChamberBlockEntity) be).serverTick(lvl, pos, st)
                : null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        SpiritBreachHelper.animateStrainTick(level, pos, random);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack heldItem, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult result = SpiritBreachHelper.tryHandleSoulGem(heldItem, level, pos, player, hand);
        return result != null ? result : super.useItemOn(heldItem, state, level, pos, player, hand, hit);
    }
}
