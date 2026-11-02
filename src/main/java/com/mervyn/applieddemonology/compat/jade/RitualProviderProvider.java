package com.mervyn.applieddemonology.compat.jade;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.logic.RitualPatternProviderLogic;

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

public enum RitualProviderProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "ritual_provider");

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof RitualPatternProviderBlockEntity be)) {
            return;
        }
        RitualPatternProviderLogic logic = be.getLogic();
        if (logic.getCachedGoldenBowlPos() == null) {
            logic.scanBowls();
        }
        if (logic.getCachedGoldenBowlPos() == null) {
            data.putString("status", "no_golden_bowl");
        } else if (logic.getCachedOutputBowlPos() == null) {
            data.putString("status", "no_output_bowl");
        } else if (logic.isWaitingForOutput() && !logic.getCastingItem().isEmpty()) {
            data.putString("status", "casting");
            data.putString("item", BuiltInRegistries.ITEM.getKey(logic.getCastingItem().getItem()).toString());
        } else {
            data.putString("status", "idle");
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("status")) {
            return;
        }
        String status = data.getString("status");
        switch (status) {
            case "casting" -> {
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(data.getString("item")));
                tooltip.add(Component.translatable("jade.applied_demonology.casting", item.getDescription())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            case "idle" -> tooltip.add(Component.translatable("jade.applied_demonology.idle").withStyle(ChatFormatting.GRAY));
            default -> tooltip.add(Component.translatable("jade.applied_demonology." + status).withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
