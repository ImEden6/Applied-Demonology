package com.mervyn.applieddemonology.crafting;

import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.registry.ModDataComponents;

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
import net.minecraft.world.level.Level;

public class BoundSpiritState {
    @Nullable
    private CompoundTag boundSpiritTag;
    private SpiritTier boundTier = SpiritTier.NONE;
    private String boundSpiritName = "";
    private float bindingStrain = 0.0f;
    private float strainFraction = 0.0f;
    private boolean breached = false;

    @Nullable
    private UUID escapedSpiritUuid;
    @Nullable
    private CompoundTag escapedSpiritTag;
    private SpiritTier escapedTier = SpiritTier.NONE;
    private String escapedSpiritName = "";

    public boolean hasBoundSpirit() {
        return this.boundSpiritTag != null && this.boundTier != SpiritTier.NONE;
    }

    public boolean isBreached() {
        return this.breached;
    }

    public SpiritTier getBoundTier() {
        return this.boundTier;
    }

    public String getBoundSpiritName() {
        return this.boundSpiritName;
    }

    @Nullable
    public CompoundTag getBoundSpiritTag() {
        return this.boundSpiritTag;
    }

    public float getBindingStrain() {
        return this.bindingStrain;
    }

    public float getStrainFraction() {
        return this.strainFraction;
    }

    public boolean hasRecalledSpiritCandidate() {
        return this.breached && this.escapedSpiritUuid != null && this.escapedSpiritTag != null && this.escapedTier != SpiritTier.NONE;
    }

    public void setStrainFraction(float fraction) {
        float clamped = Math.max(0.0f, Math.min(1.0f, fraction));
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = clamped * max;
        this.strainFraction = clamped;
    }

    public boolean ventStrain(float amount) {
        if (this.breached || !hasBoundSpirit() || amount <= 0.0f || this.bindingStrain <= 0.0f) {
            return false;
        }
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - amount);
        return syncStrainFraction();
    }

    public boolean ventStrainFraction(float fraction) {
        if (this.breached || !hasBoundSpirit() || fraction <= 0.0f) {
            return false;
        }
        float max = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - max * fraction);
        this.strainFraction = this.bindingStrain / max;
        return true;
    }

    public void addStrain(float delta) {
        this.bindingStrain += delta;
    }

    public void clampStrain(float maxStrain) {
        this.bindingStrain = maxStrain;
    }

    public boolean decayStrain(float amount) {
        if (this.bindingStrain <= 0.0f) {
            return false;
        }
        this.bindingStrain = Math.max(0.0f, this.bindingStrain - amount);
        return true;
    }

    public boolean clearStrain() {
        if (this.bindingStrain <= 0.0f && this.strainFraction <= 0.0f) {
            return false;
        }
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        return true;
    }

    public boolean syncStrainFraction() {
        float maxStrain = (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        float fraction = maxStrain > 0.0f ? Math.min(1.0f, this.bindingStrain / maxStrain) : 0.0f;
        if (!this.breached && (Math.round(fraction * 100) != Math.round(this.strainFraction * 100)
                || (fraction == 0.0f && this.strainFraction != 0.0f))) {
            this.strainFraction = fraction;
            return true;
        }
        return false;
    }

    public void bind(CompoundTag tag, SpiritTier tier, @Nullable HolderLookup.Provider registries) {
        this.boundSpiritTag = tag;
        this.boundTier = tier;
        this.boundSpiritName = SpiritBreachHelper.extractSpiritName(tag, registries);
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
    }

    public void unbind() {
        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.breached = false;
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        clearEscapedData();
    }

    private void clearEscapedData() {
        this.escapedSpiritUuid = null;
        this.escapedSpiritTag = null;
        this.escapedTier = SpiritTier.NONE;
        this.escapedSpiritName = "";
    }

    public void triggerBreach(Level level, BlockPos pos) {
        SpiritTier previousTier = this.boundTier;
        String previousName = this.boundSpiritName;
        CompoundTag previousTag = this.boundSpiritTag != null ? this.boundSpiritTag.copy() : null;

        this.boundSpiritTag = null;
        this.boundTier = SpiritTier.NONE;
        this.boundSpiritName = "";
        this.bindingStrain = 0.0f;
        this.strainFraction = 0.0f;
        this.breached = true;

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
    }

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
        clearEscapedData();
        return recalled;
    }

    public BoundSpiritData toData() {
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

    public boolean applyData(@Nullable BoundSpiritData data) {
        if (data == null || data.isEmpty()) {
            return false;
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
        return true;
    }

    public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder) {
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            BoundSpiritData data = toData();
            if (!data.isEmpty()) {
                builder.set(ModDataComponents.BOUND_SPIRIT.get(), data);
            }
        }
    }

    public boolean importSettings(SettingsFrom mode, DataComponentMap input) {
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            return applyData(input.get(ModDataComponents.BOUND_SPIRIT.get()));
        }
        return false;
    }

    public void collectImplicitComponents(DataComponentMap.Builder components) {
        BoundSpiritData data = toData();
        if (!data.isEmpty()) {
            components.set(ModDataComponents.BOUND_SPIRIT.get(), data);
        }
    }

    public void writeToStream(RegistryFriendlyByteBuf data) {
        data.writeEnum(this.boundTier);
        data.writeUtf(this.boundSpiritName);
        data.writeBoolean(this.breached);
        data.writeFloat(this.breached ? 0.0f : this.strainFraction);
    }

    public void readFromStream(RegistryFriendlyByteBuf data) {
        this.boundTier = data.readEnum(SpiritTier.class);
        this.boundSpiritName = data.readUtf();
        this.breached = data.readBoolean();
        this.strainFraction = data.readFloat();
    }

    public void saveAdditional(CompoundTag data) {
        data.putBoolean("breached", this.breached);
        data.putFloat("bindingStrain", this.bindingStrain);
        data.putString("boundTier", this.boundTier.name());
        data.putString("boundSpiritName", this.boundSpiritName);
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

    public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        this.breached = data.getBoolean("breached");
        this.bindingStrain = data.getFloat("bindingStrain");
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
