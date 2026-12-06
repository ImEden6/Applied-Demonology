package com.mervyn.applieddemonology.crafting;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.common.entity.spirit.AfritWildEntity;
import com.klikli_dev.occultism.common.entity.spirit.DjinniEntity;
import com.klikli_dev.occultism.common.entity.spirit.FoliotEntity;
import com.klikli_dev.occultism.common.entity.spirit.MaridUnboundEntity;
import com.klikli_dev.occultism.registry.OccultismEntities;

import com.mervyn.applieddemonology.AppliedDemonology;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class SpiritBreachHelper {
    private SpiritBreachHelper() {
    }

    @Nullable
    public static UUID spawnHostileSpirit(ServerLevel level, BlockPos pos, SpiritTier tier, String spiritName) {
        if (!tier.shouldSpawnHostileOnBreach()) {
            return null;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.0;
        double z = pos.getZ() + 0.5;
        Component customName = spiritName.isEmpty() ? null : Component.literal(spiritName);

        switch (tier) {
            case MARID -> {
                MaridUnboundEntity marid = OccultismEntities.MARID_UNBOUND.get().create(level);
                if (marid != null) {
                    if (customName != null) {
                        marid.setCustomName(customName);
                    }
                    marid.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(marid);
                    return marid.getUUID();
                }
            }
            case AFRIT -> {
                AfritWildEntity afrit = OccultismEntities.AFRIT_WILD.get().create(level);
                if (afrit != null) {
                    if (customName != null) {
                        afrit.setCustomName(customName);
                    }
                    afrit.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(afrit);
                    return afrit.getUUID();
                }
            }
            case DJINNI -> {
                DjinniEntity djinni = OccultismEntities.DJINNI.get().create(level);
                if (djinni != null) {
                    if (customName != null) {
                        djinni.setCustomName(customName);
                    }
                    djinni.setTame(false, false);
                    djinni.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    Player nearest = level.getNearestPlayer(djinni, 16.0);
                    if (nearest != null) {
                        djinni.setTarget(nearest);
                    }
                    level.addFreshEntity(djinni);
                    return djinni.getUUID();
                }
            }
            case FOLIOT -> {
                FoliotEntity foliot = OccultismEntities.FOLIOT.get().create(level);
                if (foliot != null) {
                    if (customName != null) {
                        foliot.setCustomName(customName);
                    }
                    foliot.setTame(false, false);
                    foliot.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
                    Player nearest = level.getNearestPlayer(foliot, 16.0);
                    if (nearest != null) {
                        foliot.setTarget(nearest);
                    }
                    level.addFreshEntity(foliot);
                    return foliot.getUUID();
                }
            }
            case NONE -> {
            }
        }
        return null;
    }

    public static boolean tryRecallEscapedEntity(ServerLevel level, BlockPos origin, @Nullable UUID escapedUuid, double radius) {
        if (escapedUuid == null) {
            return false;
        }
        Entity entity = level.getEntity(escapedUuid);
        if (entity instanceof LivingEntity living && living.isAlive()) {
            double maxDistSq = radius * radius;
            if (living.distanceToSqr(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5) <= maxDistSq) {
                living.discard();
                return true;
            }
        }
        return false;
    }

    public static String extractSpiritName(@Nullable CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        if (tag == null || !tag.contains("CustomName", CompoundTag.TAG_STRING)) {
            return "";
        }
        String raw = tag.getString("CustomName");
        if (raw.isEmpty()) {
            return "";
        }
        if (registries != null) {
            try {
                Component parsed = Component.Serializer.fromJson(raw, registries);
                if (parsed != null) {
                    return parsed.getString();
                }
            } catch (Exception ignored) {
            }
        }
        if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
            return raw.substring(1, raw.length() - 1);
        }
        return raw;
    }

    public static void awardAdvancement(@Nullable Player player, String advancementPath, String criterion) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, advancementPath);
            AdvancementHolder holder = serverPlayer.getServer().getAdvancements().get(id);
            if (holder != null) {
                serverPlayer.getAdvancements().award(holder, criterion);
            }
        }
    }
}
