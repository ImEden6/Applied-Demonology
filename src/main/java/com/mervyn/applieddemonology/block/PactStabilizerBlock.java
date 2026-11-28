package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.blockentity.PactStabilizerBlockEntity;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.AEBaseEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public class PactStabilizerBlock extends AEBaseEntityBlock<PactStabilizerBlockEntity> {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public PactStabilizerBlock() {
        super(metalProps().noOcclusion());
        this.registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PactStabilizerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.PACT_STABILIZER.get()
                ? (BlockEntityTicker<T>) (lvl, pos, st, be) -> ((PactStabilizerBlockEntity) be).serverTick(lvl, pos, st)
                : null;
    }
}
