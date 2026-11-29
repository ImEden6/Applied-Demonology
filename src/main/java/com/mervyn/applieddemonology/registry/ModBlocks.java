package com.mervyn.applieddemonology.registry;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.block.PactStabilizerBlock;
import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.crafting.ContainmentCraftingUnitType;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AppliedDemonology.MODID);

    public static final ContainmentCraftingUnitType CONTAINMENT_UNIT_TYPE =
            new ContainmentCraftingUnitType(ModItems.CONTAINMENT_CRAFTING_UNIT);

    public static final DeferredBlock<ContainmentCraftingUnitBlock> CONTAINMENT_CRAFTING_UNIT =
            BLOCKS.register("containment_crafting_unit", () -> new ContainmentCraftingUnitBlock(CONTAINMENT_UNIT_TYPE));

    public static final DeferredBlock<RitualPatternProviderBlock> RITUAL_PATTERN_PROVIDER =
            BLOCKS.register("ritual_pattern_provider", RitualPatternProviderBlock::new);

    public static final DeferredBlock<PactStabilizerBlock> PACT_STABILIZER =
            BLOCKS.register("pact_stabilizer", PactStabilizerBlock::new);
}
