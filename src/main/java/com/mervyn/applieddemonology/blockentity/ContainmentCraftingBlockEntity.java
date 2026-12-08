package com.mervyn.applieddemonology.blockentity;

import java.util.Iterator;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.crafting.BoundSpiritState;
import com.mervyn.applieddemonology.crafting.IBoundSpiritMachine;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ContainmentCraftingBlockEntity extends CraftingBlockEntity implements IBoundSpiritMachine {
    private final BoundSpiritState spirit = new BoundSpiritState();
    private int refundsThisJob = 0;
    private int bonusesThisJob = 0;

    public ContainmentCraftingBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), pos, blockState);
    }

    @Override
    public int getAcceleratorThreads() {
        SpiritTier tier = this.spirit.getBoundTier();
        if (this.spirit.isBreached() || tier == SpiritTier.NONE) {
            return 0;
        }
        int baseThreads = tier.getThreads();
        if (baseThreads <= 0) {
            return 0;
        }
        boolean scaleWithOccultism = !AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                || AppliedDemonologyConfig.SERVER.scaleThreadsWithOccultism.get();
        int maxThreads = AppliedDemonologyConfig.SERVER_SPEC.isLoaded()
                ? Math.min(16, AppliedDemonologyConfig.SERVER.maxThreadsPerUnit.get())
                : 16;
        if (!scaleWithOccultism) {
            return Math.min(maxThreads, baseThreads);
        }
        double timeMult = tier.getTimeMultiplier();
        double defaultTime = tier.getDefaultTimeMultiplier();
        if (timeMult <= 0.0 || defaultTime <= 0.0) {
            return Math.min(maxThreads, baseThreads);
        }
        double scale = defaultTime / timeMult;
        return (int) Math.min(maxThreads, Math.max(1, Math.round(baseThreads * scale)));
    }

    @Override
    public boolean isBreached() {
        return this.spirit.isBreached();
    }

    @Override
    public boolean hasBoundSpirit() {
        return this.spirit.hasBoundSpirit();
    }

    @Override
    public SpiritTier getBoundTier() {
        return this.spirit.getBoundTier();
    }

    @Override
    public String getBoundSpiritName() {
        return this.spirit.getBoundSpiritName();
    }

    @Override
    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.spirit.getBoundSpiritTag();
    }

    @Override
    public float getStrainFraction() {
        return this.spirit.getStrainFraction();
    }

    @Override
    public float getBindingStrain() {
        return this.spirit.getBindingStrain();
    }

    @Override
    public void setStrainFraction(float fraction) {
        this.spirit.setStrainFraction(fraction);
        setChanged();
        markForUpdate();
    }

    @Override
    public void ventStrain(float amount) {
        if (this.spirit.ventStrain(amount)) {
            setChanged();
            markForUpdate();
        }
    }

    @Override
    public void ventStrainFraction(float fraction) {
        if (this.spirit.ventStrainFraction(fraction)) {
            setChanged();
            markForUpdate();
        }
    }

    public int getRefundsThisJob() {
        return this.refundsThisJob;
    }

    public void addRefunds(int count) {
        this.refundsThisJob += count;
    }

    public int getBonusesThisJob() {
        return this.bonusesThisJob;
    }

    public void addBonuses(int count) {
        this.bonusesThisJob += count;
    }

    public void resetJobCounters() {
        this.refundsThisJob = 0;
        this.bonusesThisJob = 0;
    }

    @Override
    public boolean hasRecalledSpiritCandidate() {
        return this.spirit.hasRecalledSpiritCandidate();
    }

    @Override
    public void bindSpirit(CompoundTag tag, SpiritTier tier) {
        int before = getAcceleratorThreads();
        this.spirit.bind(tag, tier, this.level != null ? this.level.registryAccess() : null);
        adjustClusterThreads(getAcceleratorThreads() - before);
        resetJobCounters();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void unbindSpirit() {
        int before = getAcceleratorThreads();
        this.spirit.unbind();
        adjustClusterThreads(getAcceleratorThreads() - before);
        resetJobCounters();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public void triggerBreach(Level level, BlockPos pos) {
        triggerEscape(level, pos);
    }

    public void triggerEscape(Level level, BlockPos pos) {
        adjustClusterThreads(-getAcceleratorThreads());
        this.spirit.triggerBreach(level, pos);
        resetJobCounters();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
    }

    @Override
    public boolean repairBreach(Level level, BlockPos pos) {
        if (!this.spirit.isBreached()) {
            return false;
        }
        boolean recalled = this.spirit.repairBreach(level, pos);
        adjustClusterThreads(getAcceleratorThreads());
        resetJobCounters();
        setChanged();
        saveChanges();
        updateBlockState();
        markForUpdate();
        return recalled;
    }

    private void adjustClusterThreads(int delta) {
        if (delta != 0 && (Object) getCluster() instanceof MixinCraftingCPUCluster cluster) {
            cluster.appliedDemonology$setAccelerator(Math.max(0, cluster.appliedDemonology$getAccelerator() + delta));
        }
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (this.spirit.isBreached() || this.spirit.getBoundTier() == SpiritTier.NONE) {
            return;
        }

        if (!AppliedDemonologyConfig.SERVER.enableStrain.get()) {
            if (this.spirit.clearStrain()) {
                setChanged();
                markForUpdate();
            }
            return;
        }

        CraftingCPUCluster cluster = getCluster();
        boolean activeCrafting = cluster != null && cluster.isActive() && cluster.isBusy();

        if (activeCrafting) {
            double avgMultiplier = computeClusterAverageStrainMultiplier(cluster);
            double rate = AppliedDemonologyConfig.SERVER.strainPerTick.get() * avgMultiplier;
            this.spirit.addStrain((float) rate);
            float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
            if (this.spirit.getBindingStrain() >= maxStrain) {
                if (AppliedDemonologyConfig.SERVER.enableBreach.get()) {
                    triggerEscape(level, pos);
                    return;
                } else {
                    this.spirit.clampStrain(maxStrain);
                }
            }
        } else {
            this.spirit.decayStrain((float) (double) AppliedDemonologyConfig.SERVER.strainDecayPerTick.get());
        }

        if (this.spirit.syncStrainFraction()) {
            setChanged();
            markForUpdate();
        }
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
        return count > 0 ? sum / count : this.spirit.getBoundTier().getStrainMultiplier();
    }

    private void updateBlockState() {
        if (this.level != null && !this.level.isClientSide) {
            BlockState current = this.level.getBlockState(this.worldPosition);
            boolean breached = this.spirit.isBreached();
            if (current.getBlock() instanceof ContainmentCraftingUnitBlock && current.hasProperty(ContainmentCraftingUnitBlock.BREACHED)) {
                if (current.getValue(ContainmentCraftingUnitBlock.BREACHED) != breached) {
                    this.level.setBlock(this.worldPosition, current.setValue(ContainmentCraftingUnitBlock.BREACHED, breached), 3);
                }
            }
        }
    }

    @Override
    public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder, @Nullable Player player) {
        super.exportSettings(mode, builder, player);
        this.spirit.exportSettings(mode, builder);
    }

    @Override
    public void importSettings(SettingsFrom mode, DataComponentMap input, @Nullable Player player) {
        super.importSettings(mode, input, player);
        if (this.spirit.importSettings(mode, input)) {
            setChanged();
            updateBlockState();
            markForUpdate();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        this.spirit.collectImplicitComponents(components);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        if (this.spirit.applyData(componentInput.get(ModDataComponents.BOUND_SPIRIT.get()))) {
            setChanged();
            updateBlockState();
            markForUpdate();
        }
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        this.spirit.writeToStream(data);
    }

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        this.spirit.readFromStream(data);
        return changed;
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        this.spirit.saveAdditional(data);
        data.putInt("refundsThisJob", this.refundsThisJob);
        data.putInt("bonusesThisJob", this.bonusesThisJob);
    }

    @Override
    public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        this.spirit.loadTag(data, registries);
        this.refundsThisJob = data.getInt("refundsThisJob");
        this.bonusesThisJob = data.getInt("bonusesThisJob");
    }
}
