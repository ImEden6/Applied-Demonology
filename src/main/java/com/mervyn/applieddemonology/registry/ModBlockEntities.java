package com.mervyn.applieddemonology.registry;

import java.util.function.Supplier;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AppliedDemonology.MODID);

    public static final Supplier<BlockEntityType<ContainmentCraftingBlockEntity>> CONTAINMENT_CRAFTING_UNIT =
            BLOCK_ENTITIES.register("containment_crafting_unit", () ->
                    BlockEntityType.Builder.of(ContainmentCraftingBlockEntity::new, ModBlocks.CONTAINMENT_CRAFTING_UNIT.get()).build(null));

    public static final Supplier<BlockEntityType<RitualPatternProviderBlockEntity>> RITUAL_PATTERN_PROVIDER =
            BLOCK_ENTITIES.register("ritual_pattern_provider", () ->
                    BlockEntityType.Builder.of(RitualPatternProviderBlockEntity::new, ModBlocks.RITUAL_PATTERN_PROVIDER.get()).build(null));
}
