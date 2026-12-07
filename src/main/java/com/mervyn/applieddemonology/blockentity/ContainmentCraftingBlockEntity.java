package com.mervyn.applieddemonology.blockentity;

import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.crafting.BoundSpiritData;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
import com.mervyn.applieddemonology.crafting.SpiritBreachHelper;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.mixin.MixinCraftingCPUCluster;
import com.mervyn.applieddemonology.registry.ModBlockEntities;
import com.mervyn.applieddemonology.registry.ModDataComponents;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.util.SettingsFrom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ContainmentCraftingBlockEntity extends CraftingBlockEntity implements IBoundSpiritMachine {
    private CompoundTag boundSpiritTag;
    private SpiritTier boundTier = SpiritTier.NONE;
    private String boundSpiritName = "";
    private float bindingStrain = 0.0f;
    private boolean breached = false;
    private int refundsThisJob = 0;
    private float strainFraction = 0.0f;

    @Nullable
    private UUID escapedSpiritUuid;
    @Nullable
    private CompoundTag escapedSpiritTag;
    private SpiritTier escapedTier = SpiritTier.NONE;
    private String escapedSpiritName = "";

    public ContainmentCraftingBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), pos, blockState);
    }

    @Override
    public int getAcceleratorThreads() {
        if (this.breached || this.boundTier == SpiritTier.NONE) {
            return 0;
        }
        int baseThreads = this.boundTier.getThreads();
        if (baseThreads <= 0) {
            return 0;
        }
        boolean scaleWithOccultism = !AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                || AppliedDemonologyConfig.SERVER.scaleThreadsWithOccultism.get();
        int maxThreads = AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                ? AppliedDemonologyConfig.SERVER.maxThreadsPerUnit.get()
                : 16;
        if (!scaleWithOccultism) {
            return Math.min(maxThreads, baseThreads);
        }
        double timeMult = this.boundTier.getTimeMultiplier();
        double defaultTime = this.boundTier.getDefaultTimeMultiplier();
        if (timeMult <= 0.0 || defaultTime <= 0.0) {
            return Math.min(maxThreads, baseThreads);
        }
        double scale = defaultTime / timeMult;
        return (int) Math.min(maxThreads, Math.max(1, Math.round(baseThreads * scale)));
    }

    @Override
    public boolean isBreached() {
        return this.breached;
    }

    @Override
    public boolean hasBoundSpirit() {
        return this.boundSpiritTag != null && this.boundTier != SpiritTier.NONE;
    }

    @Override
    public SpiritTier getBoundTier() {
        return this.boundTier;
    }

    @Override
    public String getBoundSpiritName() {
        return this.boundSpiritName;
    }

    @Override
    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.boundSpiritTag;
    }

    @Override
    public float getStrainFraction() {
        return this.strainFraction;
    }

    @Override
    public float getBindingStrain() {
        return this.bindingStrain;
    }

    public void setStrainFraction(float fraction) {
        float clamped = Math.max(0.0f, Math.min(1.0f, fraction));
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = clamped * max;
        this.strainFraction = clamped;
        setChanged();
        markForUpdate();
    }

    @Override
    public void ventStrain(float amount) {
        if (this.breached || !hasBoundSpirit() || amount <= 0.0f || this.bindingStrain <= 0.0f) {
            return;
        }
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - amount);
        syncStrainFraction();
    }

    @Override
    public void ventStrainFraction(float fraction) {
        if (this.breached || !hasBoundSpirit() || fraction <= 0.0f) {
            return;
        }
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - max * fraction);
        this.strainFraction = this.bindingStrain / max;
        setChanged();
        markForUpdate();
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

    @Override
    public boolean hasRecalledSpiritCandidate() {
        return this.breached && this.escapedSpiritUuid != null && this.escapedSpiritTag != null && this.escapedTier != SpiritTier.NONE;
    }

    @Override
    public void bindSpirit(CompoundTag tag, SpiritTier tier) {
        this.boundSpiritTag = tag;
        this.boundTier = tier;
        this.boundSpiritName = SpiritBreachHelper.extractSpiritName(tag, this.level != null ? this.level.registryAccess() : null);
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.refundsThisJob = 0;
        clearEscapedData();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
    }

    @Override
    public void unbindSpirit() {
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.refundsThisJob = 0;
        clearEscapedData();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
    }

    private void clearEscapedData() {
        this.escapedSpiritUuid = null;
        this.escapedSpiritTag = null;
        this.escapedTier = SpiritTier.NONE;
        this.escapedSpiritName = "";
    }

    @Override
    public void triggerBreach(Level level, BlockPos pos) {
        triggerEscape(level, pos);
    }

    public void triggerEscape(Level level, BlockPos pos) {
        SpiritTier previousTier = this.boundTier;
        String previousName = this.boundSpiritName;
        CompoundTag previousTag = this.boundSpiritTag != null ? this.boundSpiritTag.copy() : null;

        if ((Object) getCluster() instanceof MixinCraftingCPUCluster cluster) {
            cluster.appliedDemonology$setAccelerator(Math.max(0, cluster.appliedDemonology$getAccelerator() - getAcceleratorThreads()));
        }
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.breached = true;
        this.refundsThisJob = 0;

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 0.8f);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    20, 0.35, 0.35, 0.35, 0.02);
            serverLevel.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    15, 0.4, 0.4, 0.4, 0.1);
            UUID spawned = SpiritBreachHelper.spawnHostileSpirit(serverLevel, pos, previousTier, previousName);
            if (spawned != null && previousTag != null) {
                this.escapedSpiritUuid = spawned;
                this.escapedSpiritTag = previousTag;
                this.escapedTier = previousTier;
                this.escapedSpiritName = previousName;
            } else {
                clearEscapedData();
            }
        }

        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public boolean repairBreach(Level level, BlockPos pos) {
        if (!this.breached) {
            return false;
        }
        boolean recalled = false;
        if (level instanceof ServerLevel serverLevel && this.escapedSpiritUuid != null && this.escapedSpiritTag != null && this.escapedTier != SpiritTier.NONE) {
            double radius = AppliedDemonologyConfig.SERVER.pactSealRecallRadius.get();
            if (SpiritBreachHelper.tryRecallEscapedEntity(serverLevel, pos, this.escapedSpiritUuid, radius)) {
                this.boundSpiritTag = this.escapedSpiritTag.copy();
                this.boundTier = this.escapedTier;
                this.boundSpiritName = this.escapedSpiritName;
                recalled = true;
            }
        }
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.refundsThisJob = 0;
        clearEscapedData();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        if (this.level != null) {
            breakCluster();
            updateMultiBlock(this.worldPosition);
        }
        return recalled;
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (this.breached || this.boundTier == SpiritTier.NONE) {
            return;
        }

        if (!AppliedDemonologyConfig.SERVER.enableStrain.get()) {
            if (this.bindingStrain > 0.0f || this.strainFraction > 0.0f) {
                this.bindingStrain = 0.0f;
                this.strainFraction = 0.0f;
                markForUpdate();
            }
            return;
        }

        CraftingCPUCluster cluster = getCluster();
        boolean activeCrafting = cluster != null && cluster.isActive() && cluster.isBusy();

        if (activeCrafting) {
            double avgMultiplier = computeClusterAverageStrainMultiplier(cluster);
            double rate = AppliedDemonologyConfig.SERVER.strainPerTick.get() * avgMultiplier;
            this.bindingStrain += (float) rate;
            float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
            if (this.bindingStrain >= maxStrain) {
                if (AppliedDemonologyConfig.SERVER.enableBreach.get()) {
                    triggerEscape(level, pos);
                    return;
                } else {
                    this.bindingStrain = maxStrain;
                }
            }
        } else if (this.bindingStrain > 0.0f) {
            this.bindingStrain = Math.max(0.0f, this.bindingStrain - (float) (double) AppliedDemonologyConfig.SERVER.strainDecayPerTick.get());
        }

        syncStrainFraction();
    }

    private double computeClusterAverageStrainMultiplier(CraftingCPUCluster cluster) {
        double sum = 0.0;
        int count = 0;
        Iterator<CraftingBlockEntity> it = cluster.getBlockEntities();
        while (it.hasNext()) {
            CraftingBlockEntity be = it.next();
            if (be instanceof ContainmentCraftingBlockEntity cbe && cbe.hasBoundSpirit() && !cbe.isBreached()) {
                sum += cbe.getBoundTier().getStrainMultiplier();
                count++;
            }
        }
        return count > 0 ? sum / count : this.boundTier.getStrainMultiplier();
    }

    private void syncStrainFraction() {
        float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        float fraction = maxStrain > 0.0f ? Math.min(1.0f, this.bindingStrain / maxStrain) : 0.0f;
        if (!this.breached && (Math.round(fraction * 100) != Math.round(this.strainFraction * 100)
                || (fraction == 0.0f && this.strainFraction != 0.0f))) {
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

    private BoundSpiritData toBoundSpiritData() {
        if (!this.breached && !hasBoundSpirit()) {
            return BoundSpiritData.EMPTY;
        }
        return new BoundSpiritData(
                this.boundTier,
                this.boundSpiritName,
                Optional.ofNullable(this.boundSpiritTag).map(CompoundTag::copy),
                this.breached
        );
    }

    private void applyBoundSpiritData(@Nullable BoundSpiritData data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        this.breached = data.breached();
        if (!this.breached && data.tier() != SpiritTier.NONE && data.spiritTag().isPresent()) {
            this.boundTier = data.tier();
            this.boundSpiritTag = data.spiritTag().get().copy();
            this.boundSpiritName = data.spiritName();
        } else {
            this.boundTier = SpiritTier.NONE;
            this.boundSpiritTag = null;
            this.boundSpiritName = "";
        }
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
        setChanged();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder, @Nullable Player player) {
        super.exportSettings(mode, builder, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            BoundSpiritData data = toBoundSpiritData();
            if (!data.isEmpty()) {
                builder.set(ModDataComponents.BOUND_SPIRIT.get(), data);
            }
        }
    }

    @Override
    public void importSettings(SettingsFrom mode, DataComponentMap input, @Nullable Player player) {
        super.importSettings(mode, input, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            applyBoundSpiritData(input.get(ModDataComponents.BOUND_SPIRIT.get()));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        BoundSpiritData data = toBoundSpiritData();
        if (!data.isEmpty()) {
            components.set(ModDataComponents.BOUND_SPIRIT.get(), data);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        applyBoundSpiritData(componentInput.get(ModDataComponents.BOUND_SPIRIT.get()));
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeEnum(this.boundTier);
        data.writeUtf(this.boundSpiritName);
        data.writeBoolean(this.breached);
        data.writeFloat(this.breached ? 0.0f : this.strainFraction);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.boundTier = data.readEnum(SpiritTier.class);
        this.boundSpiritName = data.readUtf();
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
        data.putString("boundSpiritName", this.boundSpiritName);
        data.putInt("refundsThisJob", this.refundsThisJob);
        if (this.boundSpiritTag != null) {
            data.put("boundSpirit", this.boundSpiritTag);
        }
        if (this.escapedSpiritUuid != null) {
            data.putUUID("escapedSpiritUuid", this.escapedSpiritUuid);
        }
        if (this.escapedSpiritTag != null) {
            data.put("escapedSpiritTag", this.escapedSpiritTag);
        }
        if (this.escapedTier != SpiritTier.NONE) {
            data.putString("escapedTier", this.escapedTier.name());
            data.putString("escapedSpiritName", this.escapedSpiritName);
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
        this.boundSpiritTag = data.contains("boundSpirit") ? data.getCompound("boundSpirit") : null;
        this.boundSpiritName = data.getString("boundSpiritName");
        if (this.boundSpiritName.isEmpty() && this.boundSpiritTag != null) {
            this.boundSpiritName = SpiritBreachHelper.extractSpiritName(this.boundSpiritTag, registries);
        }
        this.escapedSpiritUuid = data.hasUUID("escapedSpiritUuid") ? data.getUUID("escapedSpiritUuid") : null;
        this.escapedSpiritTag = data.contains("escapedSpiritTag") ? data.getCompound("escapedSpiritTag") : null;
        if (data.contains("escapedTier")) {
            try {
                this.escapedTier = SpiritTier.valueOf(data.getString("escapedTier"));
            } catch (IllegalArgumentException e) {
                this.escapedTier = SpiritTier.NONE;
            }
        } else {
            this.escapedTier = SpiritTier.NONE;
        }
        this.escapedSpiritName = data.getString("escapedSpiritName");
        float maxStrain = AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                ? (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get()
                : 1200.0f;
        this.strainFraction = maxStrain > 0.0f ? Math.min(1.0f, this.bindingStrain / maxStrain) : 0.0f;
    }
}
