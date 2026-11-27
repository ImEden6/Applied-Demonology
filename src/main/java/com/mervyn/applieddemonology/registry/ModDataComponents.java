package com.mervyn.applieddemonology.registry;

import java.util.function.Supplier;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.crafting.BoundSpiritData;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AppliedDemonology.MODID);

    public static final Supplier<DataComponentType<BoundSpiritData>> BOUND_SPIRIT =
            DATA_COMPONENTS.registerComponentType("bound_spirit", builder -> builder
                    .persistent(BoundSpiritData.CODEC)
                    .networkSynchronized(BoundSpiritData.STREAM_CODEC));

    public static final Supplier<DataComponentType<GlobalPos>> WAND_TARGET =
            DATA_COMPONENTS.registerComponentType("wand_target", builder -> builder
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC));
}
