package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.crafting.BoundSpiritData;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mervyn.applieddemonology.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

public final class ModTooltips {
    private ModTooltips() {
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Item item = stack.getItem();

        BoundSpiritData spiritData = stack.get(ModDataComponents.BOUND_SPIRIT.get());
        if (spiritData != null && !spiritData.isEmpty()) {
            if (spiritData.breached()) {
                event.getToolTip().add(Component.translatable("tooltip.applied_demonology.stored_breached")
                        .withStyle(ChatFormatting.RED));
            } else if (spiritData.tier() != SpiritTier.NONE) {
                Component tierName = Component.translatable("spirit_tier.applied_demonology." + spiritData.tier().getSerializedName());
                if (spiritData.spiritName().isEmpty()) {
                    event.getToolTip().add(Component.translatable("tooltip.applied_demonology.stored_spirit", tierName)
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                } else {
                    event.getToolTip().add(Component.translatable("tooltip.applied_demonology.stored_spirit_named",
                            spiritData.spiritName(), tierName).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
        }

        String shiftKey = getShiftKey(item);
        if (shiftKey == null) {
            return;
        }
        if (Screen.hasShiftDown()) {
            event.getToolTip().add(Component.translatable("tooltip.applied_demonology." + shiftKey)
                    .withStyle(ChatFormatting.GRAY));
        } else {
            event.getToolTip().add(Component.translatable("tooltip.applied_demonology.hold_shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static String getShiftKey(Item item) {
        if (item == ModItems.CONTAINMENT_CRAFTING_UNIT.get()) return "containment_crafting_unit";
        if (item == ModItems.RITUAL_PATTERN_PROVIDER.get()) return "ritual_pattern_provider";
        if (item == ModItems.IESNIUM_RITUAL_PATTERN_PROVIDER.get()) return "iesnium_ritual_pattern_provider";
        if (item == ModItems.ELDRITCH_RITUAL_PATTERN_PROVIDER.get()) return "eldritch_ritual_pattern_provider";
        if (item == ModItems.SPIRIT_PROCESSING_CHAMBER.get()) return "spirit_processing_chamber";
        if (item == ModItems.PACT_STABILIZER.get()) return "pact_stabilizer";
        if (item == ModItems.PACT_TERMINAL.get()) return "pact_terminal";
        if (item == ModItems.PACT_MONITOR.get()) return "pact_monitor";
        if (item == ModItems.BINDING_STRAIN_EMITTER.get()) return "binding_strain_emitter";
        if (item == ModItems.PACT_SEAL.get()) return "pact_seal";
        return null;
    }
}
