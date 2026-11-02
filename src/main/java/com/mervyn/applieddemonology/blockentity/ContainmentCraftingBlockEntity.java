package com.mervyn.applieddemonology.blockentity;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.common.entity.spirit.AfritWildEntity;
import com.klikli_dev.occultism.common.entity.spirit.DjinniEntity;
import com.klikli_dev.occultism.common.entity.spirit.MaridUnboundEntity;
import com.klikli_dev.occultism.registry.OccultismEntities;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.mixin.MixinCraftingCPUCluster;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ContainmentCraftingBlockEntity extends CraftingBlockEntity {
    private CompoundTag boundSpiritTag;
    private SpiritTier boundTier = SpiritTier.NONE;
    private float bindingStrain = 0.0f;
    private boolean breached = false;
    private int refundsThisJob = 0;
    private float strainFraction = 0.0f;

    public ContainmentCraftingBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), pos, blockState);
    }

    @Override
    public int getAcceleratorThreads() {
        if (this.breached || this.boundTier == SpiritTier.NONE) {
            return 0;
        }
        double timeMult = this.boundTier.getTimeMultiplier();
        double defaultTime = this.boundTier.getDefaultTimeMultiplier();
        if (timeMult <= 0.0 || defaultTime <= 0.0) {
            return this.boundTier.getThreads();
        }
        double scale = defaultTime / timeMult;
        return (int) Math.min(16, Math.max(1, Math.round(this.boundTier.getThreads() * scale)));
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

    public float getStrainFraction() {
        return this.strainFraction;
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
        this.strainFraction = 0.0f;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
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
        this.strainFraction = 0.0f;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
    }

    public void triggerEscape(Level level, BlockPos pos) {
        SpiritTier escapedTier = this.boundTier;
        if ((Object) getCluster() instanceof MixinCraftingCPUCluster cluster) {
            cluster.appliedDemonology$setAccelerator(Math.max(0, cluster.appliedDemonology$getAccelerator() - getAcceleratorThreads()));
        }
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.breached = true;
        this.refundsThisJob = 0;
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 0.8f);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    20, 0.35, 0.35, 0.35, 0.02);
            serverLevel.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    15, 0.4, 0.4, 0.4, 0.1);
            spawnHostileSpirit(serverLevel, pos, escapedTier);
        }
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
            case FOLIOT, NONE -> {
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
            this.bindingStrain += (float) (double) AppliedDemonologyConfig.SERVER.strainPerTick.get();
            if (this.bindingStrain >= (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get()) {
                triggerEscape(level, pos);
            }
        } else {
            if (this.bindingStrain > 0.0f) {
                this.bindingStrain = Math.max(0.0f, this.bindingStrain - (float) (double) AppliedDemonologyConfig.SERVER.strainDecayPerTick.get());
            }
        }

        float fraction = this.bindingStrain / (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        if (!this.breached && (int) (fraction * 20) != (int) (this.strainFraction * 20)) {
            this.strainFraction = fraction;
            markForUpdate();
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
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeEnum(this.boundTier);
        data.writeBoolean(this.breached);
        data.writeFloat(this.breached ? 0.0f : this.strainFraction);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.boundTier = data.readEnum(SpiritTier.class);
        this.breached = data.readBoolean();
        this.strainFraction = data.readFloat();
        return changed;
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
