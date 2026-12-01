package com.mervyn.applieddemonology.crafting;

import java.util.Locale;

import com.mervyn.applieddemonology.AppliedDemonologyConfig;

import net.minecraft.util.StringRepresentable;

public enum RitualProviderTier implements StringRepresentable {
    BASE(1, 1.0),
    IESNIUM(2, 2.0),
    ELDRITCH(3, 4.0);

    private final int level;
    private final double defaultSpeedMultiplier;

    RitualProviderTier(int level, double defaultSpeedMultiplier) {
        this.level = level;
        this.defaultSpeedMultiplier = defaultSpeedMultiplier;
    }

    public int getLevel() {
        return level;
    }

    public double getSpeedMultiplier() {
        if (AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            return switch (this) {
                case BASE -> AppliedDemonologyConfig.SERVER.ritualProviderTier1Speed.get();
                case IESNIUM -> AppliedDemonologyConfig.SERVER.ritualProviderTier2Speed.get();
                case ELDRITCH -> AppliedDemonologyConfig.SERVER.ritualProviderTier3Speed.get();
            };
        }
        return defaultSpeedMultiplier;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
