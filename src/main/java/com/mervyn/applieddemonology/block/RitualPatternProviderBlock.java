package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.crafting.RitualProviderTier;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.AEBaseEntityBlock;
import appeng.block.crafting.PatternProviderBlock;
import appeng.block.crafting.PushDirection;
import appeng.menu.MenuOpener;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RitualPatternProviderBlock extends AEBaseEntityBlock<RitualPatternProviderBlockEntity> {
    public static final BooleanProperty RITUAL_ACTIVE = BooleanProperty.create("ritual_active");

    private static final VoxelShape SHAPE_BASE = Block.box(0, 0, 0, 16, 9, 16);
    private static final VoxelShape SHAPE_IESNIUM = Block.box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape SHAPE_ELDRITCH = Block.box(1, 0, 1, 15, 10, 15);

    private final RitualProviderTier tier;

    public RitualPatternProviderBlock(RitualProviderTier tier) {
        super(metalProps().noOcclusion());
        this.tier = tier;
        this.registerDefaultState(defaultBlockState()
                .setValue(RITUAL_ACTIVE, false)
                .setValue(PatternProviderBlock.PUSH_DIRECTION, PushDirection.ALL));
    }

    public RitualProviderTier getTier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RITUAL_ACTIVE, PatternProviderBlock.PUSH_DIRECTION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (this.tier) {
            case BASE -> SHAPE_BASE;
            case IESNIUM -> SHAPE_IESNIUM;
            case ELDRITCH -> SHAPE_ELDRITCH;
        };
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RITUAL_ACTIVE)) {
            return;
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.WITCH, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.85,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.05, 0);
        }
        if (this.tier == RitualProviderTier.ELDRITCH && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5,
                    (random.nextDouble() - 0.5) * 0.5, 0.2, (random.nextDouble() - 0.5) * 0.5);
        }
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
}
