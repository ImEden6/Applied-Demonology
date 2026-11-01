package com.mervyn.applieddemonology.crafting;

import java.util.Locale;
import com.klikli_dev.occultism.Occultism;
import com.klikli_dev.occultism.registry.OccultismEntities;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

public enum SpiritTier implements StringRepresentable {
    NONE(0, 1.0, 1.0),
    FOLIOT(2, 2.0, 1.0),
    DJINNI(4, 1.0, 1.5),
    AFRIT(8, 0.5, 2.0),
    MARID(16, 0.3, 3.0);

    private final int threads;
    private final double defaultTimeMultiplier;
    private final double defaultOutputMultiplier;

    SpiritTier(int threads, double defaultTimeMultiplier, double defaultOutputMultiplier) {
        this.threads = threads;
        this.defaultTimeMultiplier = defaultTimeMultiplier;
        this.defaultOutputMultiplier = defaultOutputMultiplier;
    }

    public int getThreads() {
        return threads;
    }

    public double getTimeMultiplier() {
        try {
            if (Occultism.SERVER_CONFIG != null && Occultism.SERVER_CONFIG.spiritJobs != null) {
                return switch (this) {
                    case FOLIOT -> Occultism.SERVER_CONFIG.spiritJobs.crusherFoliot.timeMultiplier.get();
                    case DJINNI -> Occultism.SERVER_CONFIG.spiritJobs.crusherDjinni.timeMultiplier.get();
                    case AFRIT -> Occultism.SERVER_CONFIG.spiritJobs.crusherAfrit.timeMultiplier.get();
                    case MARID -> Occultism.SERVER_CONFIG.spiritJobs.crusherMarid.timeMultiplier.get();
                    case NONE -> 1.0;
                };
            }
        } catch (Exception ignored) {
        }
        return defaultTimeMultiplier;
    }

    public double getOutputMultiplier() {
        try {
            if (Occultism.SERVER_CONFIG != null && Occultism.SERVER_CONFIG.spiritJobs != null) {
                return switch (this) {
                    case FOLIOT -> Occultism.SERVER_CONFIG.spiritJobs.crusherFoliot.outputMultiplier.get();
                    case DJINNI -> Occultism.SERVER_CONFIG.spiritJobs.crusherDjinni.outputMultiplier.get();
                    case AFRIT -> Occultism.SERVER_CONFIG.spiritJobs.crusherAfrit.outputMultiplier.get();
                    case MARID -> Occultism.SERVER_CONFIG.spiritJobs.crusherMarid.outputMultiplier.get();
                    case NONE -> 1.0;
                };
            }
        } catch (Exception ignored) {
        }
        return defaultOutputMultiplier;
    }

    public double getRefundChance() {
        try {
            if (AppliedDemonologyConfig.SERVER != null) {
                return switch (this) {
                    case FOLIOT -> AppliedDemonologyConfig.SERVER.foliotRefundChance.get();
                    case DJINNI -> AppliedDemonologyConfig.SERVER.djinniRefundChance.get();
                    case AFRIT -> AppliedDemonologyConfig.SERVER.afritRefundChance.get();
                    case MARID -> AppliedDemonologyConfig.SERVER.maridRefundChance.get();
                    case NONE -> 0.0;
                };
            }
        } catch (Exception ignored) {
        }
        return switch (this) {
            case FOLIOT -> 0.10;
            case DJINNI -> 0.20;
            case AFRIT -> 0.35;
            case MARID -> 0.50;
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
        if (type == null) {
            return NONE;
        }
        if (type == OccultismEntities.FOLIOT.get()) {
            return FOLIOT;
        }
        if (type == OccultismEntities.DJINNI.get()) {
            return DJINNI;
        }
        if (type == OccultismEntities.AFRIT.get() || type == OccultismEntities.AFRIT_WILD.get()) {
            return AFRIT;
        }
        if (type == OccultismEntities.MARID.get() || type == OccultismEntities.MARID_UNBOUND.get()) {
            return MARID;
        }
        return NONE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
