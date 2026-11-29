package com.mervyn.applieddemonology.registry;

import java.util.function.Supplier;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.PactStabilizerBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;

import appeng.blockentity.AEBaseBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AppliedDemonology.MODID);

    public static final Supplier<BlockEntityType<ContainmentCraftingBlockEntity>> CONTAINMENT_CRAFTING_UNIT =
            BLOCK_ENTITIES.register("containment_crafting_unit", () -> {
                var type = BlockEntityType.Builder.of(ContainmentCraftingBlockEntity::new, ModBlocks.CONTAINMENT_CRAFTING_UNIT.get()).build(null);
                AEBaseBlockEntity.registerBlockEntityItem(type, ModItems.CONTAINMENT_CRAFTING_UNIT.get());
                ModBlocks.CONTAINMENT_CRAFTING_UNIT.get().setBlockEntity(ContainmentCraftingBlockEntity.class, type, null, null);
                return type;
            });

    public static final Supplier<BlockEntityType<RitualPatternProviderBlockEntity>> RITUAL_PATTERN_PROVIDER =
            BLOCK_ENTITIES.register("ritual_pattern_provider", () -> {
                var type = BlockEntityType.Builder.of(RitualPatternProviderBlockEntity::new, ModBlocks.RITUAL_PATTERN_PROVIDER.get()).build(null);
                AEBaseBlockEntity.registerBlockEntityItem(type, ModItems.RITUAL_PATTERN_PROVIDER.get());
                ModBlocks.RITUAL_PATTERN_PROVIDER.get().setBlockEntity(RitualPatternProviderBlockEntity.class, type, null, null);
                return type;
            });

    public static final Supplier<BlockEntityType<PactStabilizerBlockEntity>> PACT_STABILIZER =
            BLOCK_ENTITIES.register("pact_stabilizer", () -> {
                var type = BlockEntityType.Builder.of(PactStabilizerBlockEntity::new, ModBlocks.PACT_STABILIZER.get()).build(null);
                AEBaseBlockEntity.registerBlockEntityItem(type, ModItems.PACT_STABILIZER.get());
                ModBlocks.PACT_STABILIZER.get().setBlockEntity(PactStabilizerBlockEntity.class, type, null, null);
                return type;
            });
}
