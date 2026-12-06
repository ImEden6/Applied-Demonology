package com.mervyn.applieddemonology.registry;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.item.PactSealItem;
import com.mervyn.applieddemonology.item.PactWandItem;
import com.mervyn.applieddemonology.part.BindingStrainEmitterPart;
import com.mervyn.applieddemonology.part.PactMonitorPart;
import com.mervyn.applieddemonology.part.PactTerminalPart;

import appeng.block.AEBaseBlockItem;
import appeng.items.parts.PartItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AppliedDemonology.MODID);

    public static final DeferredItem<BlockItem> CONTAINMENT_CRAFTING_UNIT =
            ITEMS.register("containment_crafting_unit",
                    () -> new AEBaseBlockItem(ModBlocks.CONTAINMENT_CRAFTING_UNIT.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> RITUAL_PATTERN_PROVIDER =
            ITEMS.register("ritual_pattern_provider",
                    () -> new AEBaseBlockItem(ModBlocks.RITUAL_PATTERN_PROVIDER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> IESNIUM_RITUAL_PATTERN_PROVIDER =
            ITEMS.register("iesnium_ritual_pattern_provider",
                    () -> new AEBaseBlockItem(ModBlocks.IESNIUM_RITUAL_PATTERN_PROVIDER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> ELDRITCH_RITUAL_PATTERN_PROVIDER =
            ITEMS.register("eldritch_ritual_pattern_provider",
                    () -> new AEBaseBlockItem(ModBlocks.ELDRITCH_RITUAL_PATTERN_PROVIDER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> PACT_STABILIZER =
            ITEMS.register("pact_stabilizer",
                    () -> new AEBaseBlockItem(ModBlocks.PACT_STABILIZER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> SPIRIT_PROCESSING_CHAMBER =
            ITEMS.register("spirit_processing_chamber",
                    () -> new AEBaseBlockItem(ModBlocks.SPIRIT_PROCESSING_CHAMBER.get(), new Item.Properties()));

    public static final DeferredItem<PactSealItem> PACT_SEAL =
            ITEMS.register("pact_seal", PactSealItem::new);

    public static final DeferredItem<PactWandItem> PACT_WAND =
            ITEMS.register("pact_wand", PactWandItem::new);

    public static final DeferredItem<PartItem<PactMonitorPart>> PACT_MONITOR =
            ITEMS.register("pact_monitor",
                    () -> new PartItem<>(new Item.Properties(), PactMonitorPart.class, PactMonitorPart::new));

    public static final DeferredItem<PartItem<PactTerminalPart>> PACT_TERMINAL =
            ITEMS.register("pact_terminal",
                    () -> new PartItem<>(new Item.Properties(), PactTerminalPart.class, PactTerminalPart::new));

    public static final DeferredItem<PartItem<BindingStrainEmitterPart>> BINDING_STRAIN_EMITTER =
            ITEMS.register("binding_strain_emitter",
                    () -> new PartItem<>(new Item.Properties(), BindingStrainEmitterPart.class, BindingStrainEmitterPart::new));
}
