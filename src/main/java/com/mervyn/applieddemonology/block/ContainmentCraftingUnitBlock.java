package com.mervyn.applieddemonology.block;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.klikli_dev.occultism.common.item.tool.SoulGemItem;
import com.klikli_dev.occultism.util.EntityUtil;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritBreachHelper;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
    private static final DustParticleOptions CRITICAL_SPARK = new DustParticleOptions(new Vector3f(1.0f, 0.35f, 0.25f), 0.75f);
    private static final DustParticleOptions STRAINED_SPARK = new DustParticleOptions(new Vector3f(0.95f, 0.7f, 0.25f), 0.6f);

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
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof ContainmentCraftingBlockEntity be) || be.isBreached() || !be.hasBoundSpirit()) {
            return;
        }
        StrainBand band = be.getStrainBand();
        float strain = be.getStrainFraction();
        if (band == StrainBand.STRAINED) {
            if (random.nextFloat() < 0.35f) {
                Direction face = Direction.getRandom(random);
                double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
                double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
                double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
                level.addParticle(STRAINED_SPARK, x, y, z, 0, 0.02, 0);
            }
            if (random.nextFloat() < 0.06f) {
                level.playLocalSound(pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.25f, 0.55f + random.nextFloat() * 0.1f, false);
            }
        } else if (band == StrainBand.CRITICAL) {
            int sparks = 2 + (int) ((strain - 0.75f) * 20);
            for (int i = 0; i < sparks; i++) {
                Direction face = Direction.getRandom(random);
                double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
                double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
                double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
                level.addParticle(CRITICAL_SPARK, x, y, z, face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05);
            }
            if (random.nextFloat() < 0.18f) {
                level.playLocalSound(pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.45f, 1.4f + random.nextFloat() * 0.4f, false);
            }
            if (random.nextFloat() < 0.12f) {
                level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5f, 1.6f + random.nextFloat() * 0.3f, false);
            }
        }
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
                    if (!containmentBe.hasBoundSpirit() && !containmentBe.isBreached()) {
                        CustomData customData = heldItem.get(DataComponents.ENTITY_DATA);
                        if (customData != null) {
                            CompoundTag tag = customData.copyTag();
                            EntityType<?> type = EntityUtil.entityTypeFromNbt(tag);
                            SpiritTier tier = SpiritTier.fromEntityType(type);
                            if (tier != SpiritTier.NONE) {
                                containmentBe.bindSpirit(tag, tier);
                                if (tier == SpiritTier.MARID) {
                                    SpiritBreachHelper.awardAdvancement(player, "marid_bound", "bound_marid");
                                }
                                heldItem.remove(DataComponents.ENTITY_DATA);
                                player.setItemInHand(hand, heldItem);
                                Component tierLabel = Component.translatable("spirit_tier.applied_demonology." + tier.getSerializedName());
                                String spiritName = containmentBe.getBoundSpiritName();
                                Component msg = spiritName.isEmpty()
                                        ? Component.translatable("message.applied_demonology.spirit_bound", tierLabel)
                                        : Component.translatable("message.applied_demonology.spirit_bound_named", spiritName, tierLabel);
                                player.displayClientMessage(msg, true);
                                return ItemInteractionResult.sidedSuccess(false);
                            }
                        }
                    } else if (containmentBe.isBreached()) {
                        player.displayClientMessage(Component.translatable("message.applied_demonology.must_repair_first"), true);
                        return ItemInteractionResult.sidedSuccess(false);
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
