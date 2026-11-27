package com.mervyn.applieddemonology.crafting;

import java.util.Locale;

import com.klikli_dev.occultism.Occultism;
import com.klikli_dev.occultism.registry.OccultismEntities;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

public enum SpiritTier implements StringRepresentable {
    NONE(0, 0.0, 1.0, 1.0, 0x888888),
    FOLIOT(2, 0.5, 2.0, 1.0, 0xF5A623),
    DJINNI(4, 1.0, 1.0, 1.5, 0x38E8D8),
    AFRIT(8, 2.0, 0.5, 2.0, 0xFF4526),
    MARID(16, 3.5, 0.3, 3.0, 0x9D4EDD);

    private final int threads;
    private final double defaultStrainMultiplier;
    private final double defaultTimeMultiplier;
    private final double defaultOutputMultiplier;
    private final int color;

    SpiritTier(int threads, double defaultStrainMultiplier, double defaultTimeMultiplier, double defaultOutputMultiplier, int color) {
        this.threads = threads;
        this.defaultStrainMultiplier = defaultStrainMultiplier;
        this.defaultTimeMultiplier = defaultTimeMultiplier;
        this.defaultOutputMultiplier = defaultOutputMultiplier;
        this.color = color;
    }

    public int getColor() {
        return color;
    }

    public int getTierIndex() {
        return switch (this) {
            case FOLIOT -> 1;
            case DJINNI -> 2;
            case AFRIT -> 3;
            case MARID -> 4;
            case NONE -> 0;
        };
    }

    public int getThreads() {
        if (AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            return switch (this) {
                case FOLIOT -> AppliedDemonologyConfig.SERVER.foliotThreads.get();
                case DJINNI -> AppliedDemonologyConfig.SERVER.djinniThreads.get();
                case AFRIT -> AppliedDemonologyConfig.SERVER.afritThreads.get();
                case MARID -> AppliedDemonologyConfig.SERVER.maridThreads.get();
                case NONE -> 0;
            };
        }
        return threads;
    }

    public double getStrainMultiplier() {
        if (AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            return switch (this) {
                case FOLIOT -> AppliedDemonologyConfig.SERVER.foliotStrainMultiplier.get();
                case DJINNI -> AppliedDemonologyConfig.SERVER.djinniStrainMultiplier.get();
                case AFRIT -> AppliedDemonologyConfig.SERVER.afritStrainMultiplier.get();
                case MARID -> AppliedDemonologyConfig.SERVER.maridStrainMultiplier.get();
                case NONE -> 0.0;
            };
        }
        return defaultStrainMultiplier;
    }

    public boolean shouldSpawnHostileOnBreach() {
        if (!AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            return this != FOLIOT && this != NONE;
        }
        if (!AppliedDemonologyConfig.SERVER.spawnHostileOnBreach.get()) {
            return false;
        }
        return switch (this) {
            case FOLIOT -> AppliedDemonologyConfig.SERVER.foliotHostileOnBreach.get();
            case DJINNI -> AppliedDemonologyConfig.SERVER.djinniHostileOnBreach.get();
            case AFRIT -> AppliedDemonologyConfig.SERVER.afritHostileOnBreach.get();
            case MARID -> AppliedDemonologyConfig.SERVER.maridHostileOnBreach.get();
            case NONE -> false;
        };
    }

    public EntityType<?> getEntityType() {
        return switch (this) {
            case FOLIOT -> OccultismEntities.FOLIOT.get();
            case DJINNI -> OccultismEntities.DJINNI.get();
            case AFRIT -> OccultismEntities.AFRIT.get();
            case MARID -> OccultismEntities.MARID.get();
            case NONE -> null;
        };
    }

    public double getDefaultTimeMultiplier() {
        return defaultTimeMultiplier;
    }

    public double getTimeMultiplier() {
        if (Occultism.SERVER_CONFIG != null && Occultism.SERVER_CONFIG.spiritJobs != null) {
            return switch (this) {
                case FOLIOT -> Occultism.SERVER_CONFIG.spiritJobs.crusherFoliot.timeMultiplier.get();
                case DJINNI -> Occultism.SERVER_CONFIG.spiritJobs.crusherDjinni.timeMultiplier.get();
                case AFRIT -> Occultism.SERVER_CONFIG.spiritJobs.crusherAfrit.timeMultiplier.get();
                case MARID -> Occultism.SERVER_CONFIG.spiritJobs.crusherMarid.timeMultiplier.get();
                case NONE -> 1.0;
            };
        }
        return defaultTimeMultiplier;
    }

    public double getOutputMultiplier() {
        if (Occultism.SERVER_CONFIG != null && Occultism.SERVER_CONFIG.spiritJobs != null) {
            return switch (this) {
                case FOLIOT -> Occultism.SERVER_CONFIG.spiritJobs.crusherFoliot.outputMultiplier.get();
                case DJINNI -> Occultism.SERVER_CONFIG.spiritJobs.crusherDjinni.outputMultiplier.get();
                case AFRIT -> Occultism.SERVER_CONFIG.spiritJobs.crusherAfrit.outputMultiplier.get();
                case MARID -> Occultism.SERVER_CONFIG.spiritJobs.crusherMarid.outputMultiplier.get();
                case NONE -> 1.0;
            };
        }
        return defaultOutputMultiplier;
    }

    public double getRefundChance() {
        if (!AppliedDemonologyConfig.SERVER_SPEC.isLoaded()) {
            return switch (this) {
                case FOLIOT -> 0.05;
                case DJINNI -> 0.10;
                case AFRIT -> 0.15;
                case MARID -> 0.25;
                case NONE -> 0.0;
            };
        }
        return switch (this) {
            case FOLIOT -> AppliedDemonologyConfig.SERVER.foliotRefundChance.get();
            case DJINNI -> AppliedDemonologyConfig.SERVER.djinniRefundChance.get();
            case AFRIT -> AppliedDemonologyConfig.SERVER.afritRefundChance.get();
            case MARID -> AppliedDemonologyConfig.SERVER.maridRefundChance.get();
            case NONE -> 0.0;
        };
    }

    public int calculateBonusOutputs(RandomSource random) {
        double mult = getOutputMultiplier();
        if (mult <= 1.0) {
            return 0;
        }
        int base = (int) Math.floor(mult - 1.0);
        double frac = (mult - 1.0) - base;
        if (frac > 0 && random.nextDouble() < frac) {
            base++;
        }
        return Math.max(0, base);
    }

    public static SpiritTier fromEntityType(EntityType<?> type) {
        if (type == OccultismEntities.FOLIOT.get()) {
            return FOLIOT;
        } else if (type == OccultismEntities.DJINNI.get()) {
            return DJINNI;
        } else if (type == OccultismEntities.AFRIT.get() || type == OccultismEntities.AFRIT_WILD.get()) {
            return AFRIT;
        } else if (type == OccultismEntities.MARID.get() || type == OccultismEntities.MARID_UNBOUND.get()) {
            return MARID;
        }
        return NONE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
