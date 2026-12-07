package com.mervyn.applieddemonology.crafting;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

public interface IBoundSpiritMachine {
    boolean hasBoundSpirit();

    boolean isBreached();

    SpiritTier getBoundTier();

    String getBoundSpiritName();

    @Nullable
    CompoundTag getBoundSpiritTag();

    float getBindingStrain();

    float getStrainFraction();

    void setStrainFraction(float fraction);

    default StrainBand getStrainBand() {
        return StrainBand.from(getStrainFraction(), isBreached());
    }

    void bindSpirit(CompoundTag tag, SpiritTier tier);

    void unbindSpirit();

    void ventStrain(float amount);

    void ventStrainFraction(float fraction);

    void triggerBreach(Level level, BlockPos pos);

    boolean repairBreach(Level level, BlockPos pos);

    default boolean canExtractSpirit() {
        return true;
    }

    default boolean hasRecalledSpiritCandidate() {
        return false;
    }
}
