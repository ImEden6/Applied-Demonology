package com.mervyn.applieddemonology;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

public class AppliedDemonologyConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ServerConfig SERVER;

    static {
        var pair = new ModConfigSpec.Builder().configure(ServerConfig::new);
        SERVER_SPEC = pair.getRight();
        SERVER = pair.getLeft();
    }

    public static class ServerConfig {
        public final ModConfigSpec.BooleanValue enableStrain;
        public final ModConfigSpec.BooleanValue enableBreach;
        public final ModConfigSpec.BooleanValue spawnHostileOnBreach;
        public final ModConfigSpec.BooleanValue foliotHostileOnBreach;
        public final ModConfigSpec.BooleanValue djinniHostileOnBreach;
        public final ModConfigSpec.BooleanValue afritHostileOnBreach;
        public final ModConfigSpec.BooleanValue maridHostileOnBreach;
        public final ModConfigSpec.BooleanValue enableBonusOutputs;
        public final ModConfigSpec.BooleanValue scaleThreadsWithOccultism;
        public final ModConfigSpec.IntValue maxThreadsPerUnit;
        public final ModConfigSpec.DoubleValue maxBindingStrain;
        public final ModConfigSpec.DoubleValue strainPerTick;
        public final ModConfigSpec.DoubleValue strainDecayPerTick;
        public final ModConfigSpec.IntValue maxRefundsPerJob;
        public final ModConfigSpec.IntValue foliotThreads;
        public final ModConfigSpec.IntValue djinniThreads;
        public final ModConfigSpec.IntValue afritThreads;
        public final ModConfigSpec.IntValue maridThreads;
        public final ModConfigSpec.DoubleValue foliotStrainMultiplier;
        public final ModConfigSpec.DoubleValue djinniStrainMultiplier;
        public final ModConfigSpec.DoubleValue afritStrainMultiplier;
        public final ModConfigSpec.DoubleValue maridStrainMultiplier;
        public final ModConfigSpec.DoubleValue foliotRefundChance;
        public final ModConfigSpec.DoubleValue djinniRefundChance;
        public final ModConfigSpec.DoubleValue afritRefundChance;
        public final ModConfigSpec.DoubleValue maridRefundChance;

        public final ModConfigSpec.DoubleValue pactStabilizerVentPerTick;
        public final ModConfigSpec.DoubleValue pactStabilizerAePerTick;

        public final ModConfigSpec.DoubleValue pactSealVentFraction;
        public final ModConfigSpec.DoubleValue pactSealRecallRadius;

        public final ModConfigSpec.ConfigValue<List<? extends Integer>> emitterPresets;

        public final ModConfigSpec.DoubleValue processingChamberAePerTick;
        public final ModConfigSpec.DoubleValue processingChamberStrainMultiplier;

        public final ModConfigSpec.DoubleValue ritualProviderTier1Speed;
        public final ModConfigSpec.DoubleValue ritualProviderTier2Speed;
        public final ModConfigSpec.DoubleValue ritualProviderTier3Speed;

        public ServerConfig(ModConfigSpec.Builder builder) {
            builder.push("containment_crafting_unit");

            enableStrain = builder.define("enableStrain", true);
            enableBreach = builder.define("enableBreach", true);
            spawnHostileOnBreach = builder.define("spawnHostileOnBreach", true);
            foliotHostileOnBreach = builder.define("foliotHostileOnBreach", false);
            djinniHostileOnBreach = builder.define("djinniHostileOnBreach", true);
            afritHostileOnBreach = builder.define("afritHostileOnBreach", true);
            maridHostileOnBreach = builder.define("maridHostileOnBreach", true);
            enableBonusOutputs = builder.define("enableBonusOutputs", true);
            scaleThreadsWithOccultism = builder.define("scaleThreadsWithOccultism", true);
            maxThreadsPerUnit = builder.defineInRange("maxThreadsPerUnit", 16, 1, 64);

            maxBindingStrain = builder.defineInRange("maxBindingStrain", 1200.0, 10.0, 100000.0);
            strainPerTick = builder.defineInRange("strainPerTick", 1.0, 0.0, 1000.0);
            strainDecayPerTick = builder.defineInRange("strainDecayPerTick", 0.5, 0.0, 1000.0);
            maxRefundsPerJob = builder.defineInRange("maxRefundsPerJob", 64, 0, Integer.MAX_VALUE);

            foliotThreads = builder.defineInRange("foliotThreads", 2, 0, 64);
            djinniThreads = builder.defineInRange("djinniThreads", 4, 0, 64);
            afritThreads = builder.defineInRange("afritThreads", 8, 0, 64);
            maridThreads = builder.defineInRange("maridThreads", 16, 0, 64);

            foliotStrainMultiplier = builder.defineInRange("foliotStrainMultiplier", 0.5, 0.0, 100.0);
            djinniStrainMultiplier = builder.defineInRange("djinniStrainMultiplier", 1.0, 0.0, 100.0);
            afritStrainMultiplier = builder.defineInRange("afritStrainMultiplier", 2.0, 0.0, 100.0);
            maridStrainMultiplier = builder.defineInRange("maridStrainMultiplier", 3.5, 0.0, 100.0);

            foliotRefundChance = builder.defineInRange("foliotRefundChance", 0.05, 0.0, 1.0);
            djinniRefundChance = builder.defineInRange("djinniRefundChance", 0.10, 0.0, 1.0);
            afritRefundChance = builder.defineInRange("afritRefundChance", 0.15, 0.0, 1.0);
            maridRefundChance = builder.defineInRange("maridRefundChance", 0.25, 0.0, 1.0);

            builder.pop();

            builder.push("pact_stabilizer");
            pactStabilizerVentPerTick = builder.defineInRange("ventPerTick", 1.5, 0.0, 1000.0);
            pactStabilizerAePerTick = builder.defineInRange("aePerTick", 16.0, 0.0, 10000.0);
            builder.pop();

            builder.push("pact_seal");
            pactSealVentFraction = builder.defineInRange("ventFraction", 0.5, 0.0, 1.0);
            pactSealRecallRadius = builder.defineInRange("recallRadius", 32.0, 1.0, 256.0);
            builder.pop();

            builder.push("binding_strain_emitter");
            emitterPresets = builder.defineListAllowEmpty(
                    "presets",
                    () -> List.of(25, 50, 75, 90),
                    () -> 50,
                    obj -> obj instanceof Integer v && v >= 1 && v <= 100
            );
            builder.pop();

            builder.push("spirit_processing_chamber");
            processingChamberAePerTick = builder.defineInRange("aePerTick", 32.0, 0.0, 10000.0);
            processingChamberStrainMultiplier = builder.defineInRange("strainMultiplier", 1.0, 0.0, 100.0);
            builder.pop();

            builder.push("ritual_pattern_provider");
            ritualProviderTier1Speed = builder.defineInRange("tier1SpeedMultiplier", 1.0, 0.1, 100.0);
            ritualProviderTier2Speed = builder.defineInRange("tier2SpeedMultiplier", 2.0, 0.1, 100.0);
            ritualProviderTier3Speed = builder.defineInRange("tier3SpeedMultiplier", 4.0, 0.1, 100.0);
            builder.pop();
        }
    }
}
