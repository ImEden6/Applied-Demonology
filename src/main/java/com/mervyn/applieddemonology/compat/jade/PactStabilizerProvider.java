package com.mervyn.applieddemonology.compat.jade;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.blockentity.PactStabilizerBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum PactStabilizerProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "pact_stabilizer");

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof PactStabilizerBlockEntity be) {
            data.putBoolean("powered", be.getMainNode().isActive());
            data.putInt("ventCount", be.getActiveVentCount());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains("powered")) {
            return;
        }
        if (!data.getBoolean("powered")) {
            tooltip.add(Component.translatable("jade.applied_demonology.unpowered").withStyle(ChatFormatting.RED));
            return;
        }
        int count = data.getInt("ventCount");
        if (count > 0) {
            tooltip.add(Component.translatable("jade.applied_demonology.stabilizer_venting", count).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("jade.applied_demonology.idle").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
