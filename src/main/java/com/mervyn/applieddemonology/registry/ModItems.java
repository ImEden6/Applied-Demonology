package com.mervyn.applieddemonology.registry;

import com.mervyn.applieddemonology.AppliedDemonology;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AppliedDemonology.MODID);

    public static final DeferredItem<BlockItem> CONTAINMENT_CRAFTING_UNIT =
            ITEMS.registerSimpleBlockItem("containment_crafting_unit", () -> ModBlocks.CONTAINMENT_CRAFTING_UNIT.get());

    public static final DeferredItem<BlockItem> RITUAL_PATTERN_PROVIDER =
            ITEMS.registerSimpleBlockItem("ritual_pattern_provider", () -> ModBlocks.RITUAL_PATTERN_PROVIDER.get());
}
