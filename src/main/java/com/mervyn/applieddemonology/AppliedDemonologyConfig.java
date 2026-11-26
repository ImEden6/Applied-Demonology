package com.mervyn.applieddemonology;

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
        public final ModConfigSpec.BooleanValue spawnHostileOnBreach;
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

        public ServerConfig(ModConfigSpec.Builder builder) {
            builder.push("containment_crafting_unit");

            enableStrain = builder.define("enableStrain", true);
            spawnHostileOnBreach = builder.define("spawnHostileOnBreach", true);
            enableBonusOutputs = builder.define("enableBonusOutputs", true);
            scaleThreadsWithOccultism = builder.define("scaleThreadsWithOccultism", true);
            maxThreadsPerUnit = builder.defineInRange("maxThreadsPerUnit", 16, 1, 64);

            maxBindingStrain = builder
                    .defineInRange("maxBindingStrain", 1200.0, 10.0, 100000.0);
            strainPerTick = builder
                    .defineInRange("strainPerTick", 1.0, 0.0, 1000.0);
            strainDecayPerTick = builder
                    .defineInRange("strainDecayPerTick", 0.5, 0.0, 1000.0);
            maxRefundsPerJob = builder
                    .defineInRange("maxRefundsPerJob", 64, 0, Integer.MAX_VALUE);

            foliotThreads = builder.defineInRange("foliotThreads", 2, 0, 64);
            djinniThreads = builder.defineInRange("djinniThreads", 4, 0, 64);
            afritThreads = builder.defineInRange("afritThreads", 8, 0, 64);
            maridThreads = builder.defineInRange("maridThreads", 16, 0, 64);

            foliotStrainMultiplier = builder.defineInRange("foliotStrainMultiplier", 1.0, 0.0, 100.0);
            djinniStrainMultiplier = builder.defineInRange("djinniStrainMultiplier", 1.0, 0.0, 100.0);
            afritStrainMultiplier = builder.defineInRange("afritStrainMultiplier", 1.0, 0.0, 100.0);
            maridStrainMultiplier = builder.defineInRange("maridStrainMultiplier", 1.0, 0.0, 100.0);

            foliotRefundChance = builder
                    .defineInRange("foliotRefundChance", 0.10, 0.0, 1.0);
            djinniRefundChance = builder
                    .defineInRange("djinniRefundChance", 0.20, 0.0, 1.0);
            afritRefundChance = builder
                    .defineInRange("afritRefundChance", 0.35, 0.0, 1.0);
            maridRefundChance = builder
                    .defineInRange("maridRefundChance", 0.50, 0.0, 1.0);

            builder.pop();
        }
    }
}
