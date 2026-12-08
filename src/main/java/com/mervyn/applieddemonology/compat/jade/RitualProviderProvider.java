package com.mervyn.applieddemonology.compat.jade;

import java.util.Locale;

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
        ResourceLocation pentacle = logic.getDetectedPentacleId();
        data.putString("pentacle", pentacle != null ? pentacle.toString() : "");
        data.putInt("bowls", logic.getCachedSecondaryBowlPositions().size());
        data.putDouble("speed", be.getTier().getSpeedMultiplier());

        if (logic.isCasting() && !logic.isPaused() && !logic.getCastingItem().isEmpty()) {
            data.putString("status", "casting");
            data.putString("item", BuiltInRegistries.ITEM.getKey(logic.getCastingItem().getItem()).toString());
            data.putInt("progress", Math.round(logic.getProgress() * 100.0f));
        } else if (!logic.getLastRejectReason().isEmpty()) {
            data.putString("status", logic.getLastRejectReason());
            if (!logic.getExpectedPentacleId().isEmpty()) {
                data.putString("expectedPentacle", logic.getExpectedPentacleId());
            }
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
        String pentacle = data.getString("pentacle");
        if (pentacle.isEmpty()) {
            tooltip.add(Component.translatable("jade.applied_demonology.no_pentacle").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.translatable("jade.applied_demonology.pentacle", formatPentacleName(pentacle))
                    .withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("jade.applied_demonology.bowls_found", data.getInt("bowls"))
                .withStyle(ChatFormatting.GRAY));
        double speed = data.getDouble("speed");
        if (speed > 0.0 && speed != 1.0) {
            tooltip.add(Component.translatable("jade.applied_demonology.ritual_speed", String.format(Locale.ROOT, "%.1fx", speed))
                    .withStyle(ChatFormatting.GOLD));
        }

        String status = data.getString("status");
        switch (status) {
            case "casting" -> {
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(data.getString("item")));
                int progress = data.getInt("progress");
                tooltip.add(Component.translatable("jade.applied_demonology.casting_progress", item.getDescription(), progress)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            case "idle" -> tooltip.add(Component.translatable("jade.applied_demonology.idle").withStyle(ChatFormatting.GRAY));
            case "wrong_pentacle" -> {
                String expected = data.getString("expectedPentacle");
                if (!expected.isEmpty()) {
                    tooltip.add(Component.translatable("jade.applied_demonology.wrong_pentacle_expected", formatPentacleName(expected))
                            .withStyle(ChatFormatting.RED));
                } else {
                    tooltip.add(Component.translatable("jade.applied_demonology.wrong_pentacle").withStyle(ChatFormatting.RED));
                }
            }
            default -> tooltip.add(Component.translatable("jade.applied_demonology." + status).withStyle(ChatFormatting.RED));
        }
    }

    private static Component formatPentacleName(String idStr) {
        ResourceLocation id = ResourceLocation.tryParse(idStr);
        if (id == null) {
            return Component.literal(idStr);
        }
        String key = "multiblock." + id.getNamespace() + "." + id.getPath();
        return Component.translatableWithFallback(key, prettify(id.getPath()));
    }

    private static String prettify(String path) {
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
