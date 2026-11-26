package com.mervyn.applieddemonology.command;

import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.klikli_dev.occultism.registry.OccultismItems;
import com.klikli_dev.occultism.util.TextUtil;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.crafting.SpiritTier;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class DevCommands {
    private static final List<String> TIERS = List.of("foliot", "djinni", "afrit", "marid");
    private static final SuggestionProvider<CommandSourceStack> TIER_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(TIERS, builder);

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("ad")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("bind")
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests(TIER_SUGGESTIONS)
                                .executes(ctx -> bind(ctx.getSource(), StringArgumentType.getString(ctx, "tier"), null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> bind(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "tier"),
                                                BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))))
                .then(Commands.literal("unbind")
                        .executes(ctx -> unbind(ctx.getSource(), null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> unbind(ctx.getSource(),
                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                .then(Commands.literal("strain")
                        .then(Commands.argument("percent", FloatArgumentType.floatArg(0.0f, 100.0f))
                                .executes(ctx -> setStrain(ctx.getSource(),
                                        FloatArgumentType.getFloat(ctx, "percent"), null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(ctx -> setStrain(ctx.getSource(),
                                                FloatArgumentType.getFloat(ctx, "percent"),
                                                BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))))
                .then(Commands.literal("breach")
                        .executes(ctx -> breach(ctx.getSource(), null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> breach(ctx.getSource(),
                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                .then(Commands.literal("gem")
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests(TIER_SUGGESTIONS)
                                .executes(ctx -> giveGem(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "tier")))))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource(), null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> info(ctx.getSource(),
                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
                .then(Commands.literal("setup")
                        .executes(ctx -> DevSetup.run(ctx.getSource(), null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> DevSetup.run(ctx.getSource(),
                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))));
    }

    private static int bind(CommandSourceStack source, String tierName, @Nullable BlockPos explicitPos) {
        SpiritTier tier = parseTier(tierName);
        if (tier == SpiritTier.NONE) {
            source.sendFailure(Component.literal("Unknown spirit tier: " + tierName));
            return 0;
        }
        ContainmentCraftingBlockEntity be = resolveUnit(source, explicitPos);
        if (be == null) {
            return 0;
        }
        CompoundTag tag = createSpiritTag(source.getLevel(), tier);
        if (tag == null) {
            source.sendFailure(Component.literal("Failed to create spirit NBT for " + tierName));
            return 0;
        }
        be.bindSpirit(tag, tier);
        source.sendSuccess(() -> Component.literal("Bound " + tier.getSerializedName() + " at " + be.getBlockPos().toShortString()), false);
        return 1;
    }

    private static int unbind(CommandSourceStack source, @Nullable BlockPos explicitPos) {
        ContainmentCraftingBlockEntity be = resolveUnit(source, explicitPos);
        if (be == null) {
            return 0;
        }
        be.unbindSpirit();
        source.sendSuccess(() -> Component.literal("Reset containment unit at " + be.getBlockPos().toShortString()), false);
        return 1;
    }

    private static int setStrain(CommandSourceStack source, float percent, @Nullable BlockPos explicitPos) {
        ContainmentCraftingBlockEntity be = resolveUnit(source, explicitPos);
        if (be == null) {
            return 0;
        }
        if (!be.hasBoundSpirit() || be.isBreached()) {
            source.sendFailure(Component.literal("No active spirit bound at " + be.getBlockPos().toShortString()));
            return 0;
        }
        be.setStrainFraction(percent / 100.0f);
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "Set strain to %.1f%% at %s", percent, be.getBlockPos().toShortString())), false);
        return 1;
    }

    private static int breach(CommandSourceStack source, @Nullable BlockPos explicitPos) {
        ContainmentCraftingBlockEntity be = resolveUnit(source, explicitPos);
        if (be == null) {
            return 0;
        }
        if (!be.hasBoundSpirit() || be.isBreached()) {
            source.sendFailure(Component.literal("No active spirit to breach at " + be.getBlockPos().toShortString()));
            return 0;
        }
        be.triggerEscape(source.getLevel(), be.getBlockPos());
        source.sendSuccess(() -> Component.literal("Breached containment unit at " + be.getBlockPos().toShortString()), false);
        return 1;
    }

    private static int giveGem(CommandSourceStack source, String tierName) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Must be run by a player"));
            return 0;
        }
        SpiritTier tier = parseTier(tierName);
        if (tier == SpiritTier.NONE) {
            source.sendFailure(Component.literal("Unknown spirit tier: " + tierName));
            return 0;
        }
        CompoundTag tag = createSpiritTag(source.getLevel(), tier);
        if (tag == null) {
            source.sendFailure(Component.literal("Failed to create spirit NBT for " + tierName));
            return 0;
        }
        ItemStack stack = new ItemStack(OccultismItems.SOUL_GEM_ITEM.get());
        stack.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("Gave " + tier.getSerializedName() + " soul gem"), false);
        return 1;
    }

    private static int info(CommandSourceStack source, @Nullable BlockPos explicitPos) {
        ContainmentCraftingBlockEntity be = resolveUnit(source, explicitPos);
        if (be == null) {
            return 0;
        }
        double max = AppliedDemonologyConfig.SERVER.maxBindingStrain.get();
        CraftingCPUCluster cluster = be.getCluster();
        String clusterState = cluster == null ? "none"
                : String.format(Locale.ROOT, "active=%s busy=%s accel=%d",
                cluster.isActive(), cluster.isBusy(), cluster.getCoProcessors());
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "SCCU @ %s | spirit=%s (%s) threads=%d breached=%s strain=%.1f/%.1f (%.0f%%) refunds=%d/%d | cluster: %s",
                be.getBlockPos().toShortString(),
                be.getBoundSpiritName().isEmpty() ? "-" : be.getBoundSpiritName(),
                be.getBoundTier().getSerializedName(),
                be.getAcceleratorThreads(),
                be.isBreached(),
                be.getBindingStrain(),
                max,
                (be.getBindingStrain() / max) * 100.0,
                be.getRefundsThisJob(),
                AppliedDemonologyConfig.SERVER.maxRefundsPerJob.get(),
                clusterState)), false);
        return 1;
    }

    @Nullable
    private static ContainmentCraftingBlockEntity resolveUnit(CommandSourceStack source, @Nullable BlockPos explicitPos) {
        BlockPos pos = explicitPos;
        if (pos == null) {
            ServerPlayer player = source.getPlayer();
            if (player == null) {
                source.sendFailure(Component.literal("Specify a block position when not run by a player"));
                return null;
            }
            HitResult hit = player.pick(10.0, 0.0f, false);
            if (hit.getType() != HitResult.Type.BLOCK) {
                source.sendFailure(Component.literal("Look at a Spirit Containment Crafting Unit or pass [pos]"));
                return null;
            }
            pos = ((BlockHitResult) hit).getBlockPos();
        }
        if (source.getLevel().getBlockEntity(pos) instanceof ContainmentCraftingBlockEntity be) {
            return be;
        }
        BlockPos failPos = pos;
        source.sendFailure(Component.literal("No Spirit Containment Crafting Unit at " + failPos.toShortString()));
        return null;
    }

    private static SpiritTier parseTier(String name) {
        try {
            return SpiritTier.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return SpiritTier.NONE;
        }
    }

    @Nullable
    private static CompoundTag createSpiritTag(ServerLevel level, SpiritTier tier) {
        EntityType<?> type = tier.getEntityType();
        if (type == null) {
            return null;
        }
        Entity entity = type.create(level);
        if (entity == null) {
            return null;
        }
        entity.setCustomName(Component.literal(TextUtil.generateName()));
        CompoundTag tag = new CompoundTag();
        entity.save(tag);
        return tag;
    }
}
