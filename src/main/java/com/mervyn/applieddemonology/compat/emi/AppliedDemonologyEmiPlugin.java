package com.mervyn.applieddemonology.compat.emi;

import java.util.List;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.registry.ModItems;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

@EmiEntrypoint
public class AppliedDemonologyEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        addInfo(registry, ModItems.CONTAINMENT_CRAFTING_UNIT.get(), "containment_crafting_unit");
        addInfo(registry, ModItems.RITUAL_PATTERN_PROVIDER.get(), "ritual_pattern_provider");
        addInfo(registry, ModItems.IESNIUM_RITUAL_PATTERN_PROVIDER.get(), "iesnium_ritual_pattern_provider");
        addInfo(registry, ModItems.ELDRITCH_RITUAL_PATTERN_PROVIDER.get(), "eldritch_ritual_pattern_provider");
        addInfo(registry, ModItems.SPIRIT_PROCESSING_CHAMBER.get(), "spirit_processing_chamber");
        addInfo(registry, ModItems.PACT_STABILIZER.get(), "pact_stabilizer");
        addInfo(registry, ModItems.PACT_TERMINAL.get(), "pact_terminal");
        addInfo(registry, ModItems.PACT_MONITOR.get(), "pact_monitor");
        addInfo(registry, ModItems.BINDING_STRAIN_EMITTER.get(), "binding_strain_emitter");
        addInfo(registry, ModItems.PACT_SEAL.get(), "pact_seal");
        addInfo(registry, ModItems.PACT_WAND.get(), "pact_wand");
    }

    private static void addInfo(EmiRegistry registry, ItemLike item, String key) {
        registry.addRecipe(new EmiInfoRecipe(
                List.of(EmiStack.of(item)),
                List.of(Component.translatable("emi.info.applied_demonology." + key)),
                ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "/info/" + key)
        ));
    }
}
