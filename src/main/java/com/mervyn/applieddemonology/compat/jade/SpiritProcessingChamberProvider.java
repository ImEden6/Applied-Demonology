package com.mervyn.applieddemonology.compat.jade;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mervyn.applieddemonology.crafting.StrainBand;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum SpiritProcessingChamberProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "spirit_processing_chamber");

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof SpiritProcessingChamberBlockEntity be) {
            data.putString("tier", be.getBoundTier().getSerializedName());
            data.putString("spiritName", be.getBoundSpiritName());
            data.putBoolean("breached", be.isBreached());
            data.putBoolean("canRecall", be.hasRecalledSpiritCandidate());
            data.putFloat("strain", be.getBindingStrain() / (float) (double) AppliedDemonologyConfig.SERVER.maxBindingStrain.get());
            data.putBoolean("processing", be.isProcessing());
            data.putInt("progress", Math.round(be.getProgress() * 100.0f));
            data.putString("kind", be.getActiveRecipeKind());
            data.putBoolean("outputFull", be.hasPendingOutputs());
            if (!be.getActiveOutput().isEmpty()) {
                data.putString("outputItem", BuiltInRegistries.ITEM.getKey(be.getActiveOutput().getItem()).toString());
            }
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("tier")) {
            return;
        }
        if (data.getBoolean("breached")) {
            tooltip.add(Component.translatable("jade.applied_demonology.breached").withStyle(ChatFormatting.RED));
            tooltip.add(Component.translatable(
                    data.getBoolean("canRecall")
                            ? "jade.applied_demonology.breached_recall_hint"
                            : "jade.applied_demonology.breached_repair_hint"
            ).withStyle(ChatFormatting.GRAY));
            return;
        }

        String tier = data.getString("tier");
        if (tier.equals(SpiritTier.NONE.getSerializedName())) {
            tooltip.add(Component.translatable("jade.applied_demonology.no_spirit").withStyle(ChatFormatting.GRAY));
            return;
        }

        Component tierName = Component.translatable("spirit_tier.applied_demonology." + tier);
        String spiritName = data.getString("spiritName");
        if (spiritName.isEmpty()) {
            tooltip.add(Component.translatable("jade.applied_demonology.spirit", tierName));
        } else {
            tooltip.add(Component.translatable("jade.applied_demonology.spirit_named",
                    Component.literal(spiritName).withStyle(ChatFormatting.LIGHT_PURPLE), tierName));
        }

        float strainFrac = data.getFloat("strain");
        StrainBand band = StrainBand.from(strainFrac, false);
        int strain = Math.round(strainFrac * 100);
        Component bandLabel = Component.translatable("strain_band.applied_demonology." + band.getSerializedName())
                .withStyle(band.getColor());
        tooltip.add(Component.translatable("jade.applied_demonology.strain_band",
                Component.literal(strain + "%").withStyle(band.getColor()), bandLabel));

        if (data.getBoolean("outputFull")) {
            tooltip.add(Component.translatable("jade.applied_demonology.output_full").withStyle(ChatFormatting.RED));
        } else if (data.getBoolean("processing") && data.contains("outputItem")) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(data.getString("outputItem")));
            tooltip.add(Component.translatable("jade.applied_demonology.processing", item.getDescription(), data.getInt("progress"))
                    .withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("jade.applied_demonology.idle").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
