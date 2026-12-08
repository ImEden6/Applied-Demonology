package com.mervyn.applieddemonology.crafting;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.klikli_dev.occultism.common.entity.spirit.AfritWildEntity;
import com.klikli_dev.occultism.common.entity.spirit.DjinniEntity;
import com.klikli_dev.occultism.common.entity.spirit.FoliotEntity;
import com.klikli_dev.occultism.common.entity.spirit.MaridUnboundEntity;
import com.klikli_dev.occultism.common.item.tool.SoulGemItem;
import com.klikli_dev.occultism.registry.OccultismEntities;
import com.klikli_dev.occultism.util.EntityUtil;

import com.mervyn.applieddemonology.AppliedDemonology;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public final class SpiritBreachHelper {
    private static final DustParticleOptions CRITICAL_SPARK = new DustParticleOptions(new Vector3f(1.0f, 0.35f, 0.25f), 0.75f);
    private static final DustParticleOptions STRAINED_SPARK = new DustParticleOptions(new Vector3f(0.95f, 0.7f, 0.25f), 0.6f);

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

    public static void animateStrainTick(Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof IBoundSpiritMachine be) || be.isBreached() || !be.hasBoundSpirit()) {
            return;
        }
        StrainBand band = be.getStrainBand();
        float strain = be.getStrainFraction();
        if (band == StrainBand.STRAINED) {
            if (random.nextFloat() < 0.35f) {
                Direction face = Direction.getRandom(random);
                double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
                double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
                double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
                level.addParticle(STRAINED_SPARK, x, y, z, 0, 0.02, 0);
            }
            if (random.nextFloat() < 0.06f) {
                level.playLocalSound(pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.25f, 0.55f + random.nextFloat() * 0.1f, false);
            }
        } else if (band == StrainBand.CRITICAL) {
            int sparks = 2 + (int) ((strain - 0.75f) * 20);
            for (int i = 0; i < sparks; i++) {
                Direction face = Direction.getRandom(random);
                double x = pos.getX() + 0.5 + face.getStepX() * 0.52 + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
                double y = pos.getY() + 0.5 + face.getStepY() * 0.52 + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
                double z = pos.getZ() + 0.5 + face.getStepZ() * 0.52 + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
                level.addParticle(CRITICAL_SPARK, x, y, z, face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05);
            }
            if (random.nextFloat() < 0.18f) {
                level.playLocalSound(pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.45f, 1.4f + random.nextFloat() * 0.4f, false);
            }
            if (random.nextFloat() < 0.12f) {
                level.playLocalSound(pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5f, 1.6f + random.nextFloat() * 0.3f, false);
            }
        }
    }

    @Nullable
    public static ItemInteractionResult tryHandleSoulGem(ItemStack heldItem, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof IBoundSpiritMachine machine) || !(heldItem.getItem() instanceof SoulGemItem)) {
            return null;
        }
        boolean client = level.isClientSide;
        boolean bound = client ? machine.getBoundTier() != SpiritTier.NONE : machine.hasBoundSpirit();
        if (heldItem.has(DataComponents.ENTITY_DATA)) {
            if (machine.isBreached()) {
                if (!client) {
                    player.displayClientMessage(Component.translatable("message.applied_demonology.must_repair_first"), true);
                }
                return ItemInteractionResult.sidedSuccess(client);
            }
            if (bound) {
                return null;
            }
            CustomData customData = heldItem.get(DataComponents.ENTITY_DATA);
            if (customData == null) {
                return null;
            }
            CompoundTag tag = customData.copyTag();
            SpiritTier tier = SpiritTier.fromEntityType(EntityUtil.entityTypeFromNbt(tag));
            if (tier == SpiritTier.NONE) {
                return null;
            }
            if (client) {
                return ItemInteractionResult.sidedSuccess(true);
            }
            machine.bindSpirit(tag, tier);
            if (tier == SpiritTier.MARID) {
                awardAdvancement(player, "marid_bound", "bound_marid");
            }
            heldItem.remove(DataComponents.ENTITY_DATA);
            player.setItemInHand(hand, heldItem);
            Component tierLabel = Component.translatable("spirit_tier.applied_demonology." + tier.getSerializedName());
            String spiritName = machine.getBoundSpiritName();
            Component msg = spiritName.isEmpty()
                    ? Component.translatable("message.applied_demonology.spirit_bound", tierLabel)
                    : Component.translatable("message.applied_demonology.spirit_bound_named", spiritName, tierLabel);
            player.displayClientMessage(msg, true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        if (!bound || machine.isBreached()) {
            return null;
        }
        if (!machine.canExtractSpirit()) {
            if (!client) {
                player.displayClientMessage(Component.translatable("message.applied_demonology.machine_busy"), true);
            }
            return ItemInteractionResult.sidedSuccess(client);
        }
        if (client) {
            return ItemInteractionResult.sidedSuccess(true);
        }
        CompoundTag tag = machine.getBoundSpiritTag();
        if (tag != null) {
            heldItem.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
            machine.unbindSpirit();
            player.setItemInHand(hand, heldItem);
            player.displayClientMessage(Component.translatable("message.applied_demonology.spirit_extracted"), true);
            return ItemInteractionResult.sidedSuccess(false);
        }
        return null;
    }
}
