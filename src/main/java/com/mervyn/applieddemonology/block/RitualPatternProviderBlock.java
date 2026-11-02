package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.AEBaseEntityBlock;
import appeng.menu.MenuOpener;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class RitualPatternProviderBlock extends AEBaseEntityBlock<RitualPatternProviderBlockEntity> {
    public RitualPatternProviderBlock() {
        super(metalProps());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RitualPatternProviderBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.RITUAL_PATTERN_PROVIDER.get()
                ? (BlockEntityTicker<T>) (lvl, pos, st, be) -> ((RitualPatternProviderBlockEntity) be).serverTick(lvl, pos, st)
                : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof RitualPatternProviderBlockEntity provider) {
                MenuOpener.open(PatternProviderMenu.TYPE, player, MenuLocators.forBlockEntity(provider));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (newState.getBlock() != state.getBlock()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof RitualPatternProviderBlockEntity provider) {
                provider.clearContent();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
