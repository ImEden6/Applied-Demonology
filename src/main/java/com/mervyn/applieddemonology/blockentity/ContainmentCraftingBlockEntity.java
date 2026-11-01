package com.mervyn.applieddemonology.blockentity;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.common.entity.spirit.AfritWildEntity;
import com.klikli_dev.occultism.common.entity.spirit.DjinniEntity;
import com.klikli_dev.occultism.common.entity.spirit.FoliotEntity;
import com.klikli_dev.occultism.common.entity.spirit.MaridUnboundEntity;
import com.klikli_dev.occultism.registry.OccultismEntities;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ContainmentCraftingBlockEntity extends CraftingBlockEntity {
    private CompoundTag boundSpiritTag;
    private SpiritTier boundTier = SpiritTier.NONE;
    private float bindingStrain = 0.0f;
    private boolean breached = false;
    private int refundsThisJob = 0;

    public ContainmentCraftingBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), pos, blockState);
    }

    @Override
    public int getAcceleratorThreads() {
        if (this.breached) {
            return 0;
        }
        return this.boundTier.getThreads();
    }

    public boolean isBreached() {
        return this.breached;
    }

    public boolean hasBoundSpirit() {
        return this.boundSpiritTag != null && this.boundTier != SpiritTier.NONE;
    }

    public SpiritTier getBoundTier() {
        return this.boundTier;
    }

    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.boundSpiritTag;
    }

    public float getBindingStrain() {
        return this.bindingStrain;
    }

    public int getRefundsThisJob() {
        return this.refundsThisJob;
    }

    public void addRefunds(int count) {
        this.refundsThisJob += count;
    }

    public void resetJobRefunds() {
        this.refundsThisJob = 0;
    }

    public void bindSpirit(CompoundTag tag, SpiritTier tier) {
        this.boundSpiritTag = tag;
        this.boundTier = tier;
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
    }

    public void unbindSpirit() {
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
    }

    public void triggerEscape(Level level, BlockPos pos) {
        SpiritTier escapedTier = this.boundTier;
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.bindingStrain = 0.0f;
        this.breached = true;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();

        if (level instanceof ServerLevel serverLevel) {
            spawnHostileSpirit(serverLevel, pos, escapedTier);
        }

        breakCluster();
    }

    private void spawnHostileSpirit(ServerLevel level, BlockPos pos, SpiritTier tier) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.0;
        double z = pos.getZ() + 0.5;

        switch (tier) {
            case MARID -> {
                MaridUnboundEntity marid = OccultismEntities.MARID_UNBOUND.get().create(level);
                if (marid != null) {
                    marid.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(marid);
                }
            }
            case AFRIT -> {
                AfritWildEntity afrit = OccultismEntities.AFRIT_WILD.get().create(level);
                if (afrit != null) {
                    afrit.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(afrit);
                }
            }
            case DJINNI -> {
                DjinniEntity djinni = OccultismEntities.DJINNI.get().create(level);
                if (djinni != null) {
                    djinni.setTame(false, false);
                    djinni.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    Player nearest = level.getNearestPlayer(djinni, 16.0);
                    if (nearest != null) {
                        djinni.setTarget(nearest);
                    }
                    level.addFreshEntity(djinni);
                }
            }
            case FOLIOT -> {
                FoliotEntity foliot = OccultismEntities.FOLIOT.get().create(level);
                if (foliot != null) {
                    foliot.setTame(false, false);
                    foliot.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    Player nearest = level.getNearestPlayer(foliot, 16.0);
                    if (nearest != null) {
                        foliot.setTarget(nearest);
                    }
                    level.addFreshEntity(foliot);
                }
            }
            case NONE -> {
            }
        }
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (this.breached || this.boundTier == SpiritTier.NONE) {
            return;
        }

        CraftingCPUCluster cluster = getCluster();
        boolean activeCrafting = cluster != null && cluster.isActive() && cluster.isBusy();

        if (activeCrafting) {
            double rate = AppliedDemonologyConfig.SERVER != null ?
                    AppliedDemonologyConfig.SERVER.strainPerTick.get() : 1.0;
            this.bindingStrain += (float) rate;
            double max = AppliedDemonologyConfig.SERVER != null ?
                    AppliedDemonologyConfig.SERVER.maxBindingStrain.get() : 1200.0;
            if (this.bindingStrain >= max) {
                triggerEscape(level, pos);
            }
        } else {
            if (this.bindingStrain > 0.0f) {
                double decay = AppliedDemonologyConfig.SERVER != null ?
                        AppliedDemonologyConfig.SERVER.strainDecayPerTick.get() : 0.5;
                this.bindingStrain = Math.max(0.0f, this.bindingStrain - (float) decay);
            }
        }
    }

    private void updateBlockState() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState current = this.level.getBlockState(this.worldPosition);
            if (current.getBlock() instanceof ContainmentCraftingUnitBlock && current.hasProperty(ContainmentCraftingUnitBlock.BREACHED)) {
                if (current.getValue(ContainmentCraftingUnitBlock.BREACHED) != this.breached) {
                    this.level.setBlock(this.worldPosition, current.setValue(ContainmentCraftingUnitBlock.BREACHED, this.breached), 3);
                }
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        data.putBoolean("breached", this.breached);
        data.putFloat("bindingStrain", this.bindingStrain);
        data.putString("boundTier", this.boundTier.name());
        data.putInt("refundsThisJob", this.refundsThisJob);
        if (this.boundSpiritTag != null) {
            data.put("boundSpirit", this.boundSpiritTag);
        }
    }

    @Override
    public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        this.breached = data.getBoolean("breached");
        this.bindingStrain = data.getFloat("bindingStrain");
        this.refundsThisJob = data.getInt("refundsThisJob");
        if (data.contains("boundTier")) {
            try {
                this.boundTier = SpiritTier.valueOf(data.getString("boundTier"));
            } catch (IllegalArgumentException e) {
                this.boundTier = SpiritTier.NONE;
            }
        }
        if (data.contains("boundSpirit")) {
            this.boundSpiritTag = data.getCompound("boundSpirit");
        } else {
            this.boundSpiritTag = null;
        }
    }
}
