package com.mervyn.applieddemonology.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.crafting.DupeGuard;
import com.mervyn.applieddemonology.crafting.SpiritTier;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.util.RandomSource;

@Mixin(CraftingCpuLogic.class)
public abstract class MixinCraftingCpuLogic {
    @Shadow
    @Final
    private ListCraftingInventory inventory;

    @Shadow
    @Final
    private CraftingCPUCluster cluster;

    @Shadow
    @Nullable
    private ExecutingCraftingJob job;

    @Unique
    private final Map<AEKey, Long> appliedDemonology$pendingBonus = new HashMap<>();

    @WrapOperation(
            method = "executeCrafting",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/api/networking/crafting/ICraftingProvider;pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"
            )
    )
    private boolean appliedDemonology$handlePushPattern(
            ICraftingProvider provider,
            IPatternDetails details,
            KeyCounter[] craftingContainer,
            Operation<Boolean> original) {
        boolean success = original.call(provider, details, craftingContainer);
        if (success) {
            if (craftingContainer != null && DupeGuard.allowsRefunds(details, this.cluster.getLevel())) {
                appliedDemonology$rollInputRefunds(craftingContainer);
            }
            if (DupeGuard.allowsBonus(details, this.cluster.getLevel())) {
                for (var output : details.getOutputs()) {
                    appliedDemonology$pendingBonus.merge(output.what(), output.amount(), Long::sum);
                }
            }
        }
        return success;
    }

    @Inject(method = "insert", at = @At("RETURN"))
    private void appliedDemonology$handleBonusOutputs(AEKey what, long amount, Actionable type, CallbackInfoReturnable<Long> cir) {
        long accepted = cir.getReturnValueJ();
        if (type == Actionable.MODULATE && this.job != null && what != null && accepted > 0) {
            Long pending = appliedDemonology$pendingBonus.get(what);
            if (pending != null && pending > 0) {
                long eligible = Math.min(accepted, pending);
                if (pending <= eligible) {
                    appliedDemonology$pendingBonus.remove(what);
                } else {
                    appliedDemonology$pendingBonus.put(what, pending - eligible);
                }
                appliedDemonology$rollBonusOutputs(what, eligible);
            }
        }
    }

    @Inject(method = "finishJob", at = @At("HEAD"))
    private void appliedDemonology$onFinishJob(boolean success, CallbackInfo ci) {
        appliedDemonology$pendingBonus.clear();
        for (ContainmentCraftingBlockEntity cbe : appliedDemonology$getContainmentUnits()) {
            cbe.resetJobCounters();
        }
    }

    @Unique
    private void appliedDemonology$rollInputRefunds(KeyCounter[] craftingContainer) {
        List<ContainmentCraftingBlockEntity> units = appliedDemonology$getContainmentUnits();
        if (units.isEmpty()) {
            return;
        }

        SpiritTier tier = appliedDemonology$getBestTier(units);
        double chance = tier.getRefundChance();
        if (chance <= 0.0) {
            return;
        }

        long remaining = AppliedDemonologyConfig.SERVER.maxRefundsPerJob.get()
                - units.stream().mapToInt(ContainmentCraftingBlockEntity::getRefundsThisJob).sum();
        RandomSource random = RandomSource.create();

        for (KeyCounter counter : craftingContainer) {
            if (counter == null) {
                continue;
            }
            for (var entry : counter) {
                if (remaining <= 0) {
                    return;
                }
                double expected = entry.getLongValue() * chance;
                long refunds = (long) expected;
                if (random.nextDouble() < expected - refunds) {
                    refunds++;
                }
                refunds = Math.min(refunds, remaining);
                if (refunds > 0) {
                    this.inventory.insert(entry.getKey(), refunds, Actionable.MODULATE);
                    units.get(0).addRefunds((int) refunds);
                    remaining -= refunds;
                }
            }
        }
    }

    @Unique
    private void appliedDemonology$rollBonusOutputs(AEKey what, long amount) {
        if (!AppliedDemonologyConfig.SERVER.enableBonusOutputs.get()) {
            return;
        }
        List<ContainmentCraftingBlockEntity> units = appliedDemonology$getContainmentUnits();
        if (units.isEmpty()) {
            return;
        }

        long remaining = AppliedDemonologyConfig.SERVER.maxBonusPerJob.get()
                - units.stream().mapToInt(ContainmentCraftingBlockEntity::getBonusesThisJob).sum();
        if (remaining <= 0) {
            return;
        }

        SpiritTier tier = appliedDemonology$getBestTier(units);
        RandomSource random = RandomSource.create();
        long totalBonus = 0;
        for (long i = 0; i < amount && totalBonus < remaining; i++) {
            totalBonus += tier.calculateBonusOutputs(random);
        }
        totalBonus = Math.min(totalBonus, remaining);

        if (totalBonus > 0) {
            this.inventory.insert(what, totalBonus, Actionable.MODULATE);
            units.get(0).addBonuses((int) totalBonus);
        }
    }

    @Unique
    private List<ContainmentCraftingBlockEntity> appliedDemonology$getContainmentUnits() {
        if (this.cluster == null) {
            return List.of();
        }
        List<ContainmentCraftingBlockEntity> list = new ArrayList<>();
        Iterator<CraftingBlockEntity> it = this.cluster.getBlockEntities();
        while (it.hasNext()) {
            CraftingBlockEntity be = it.next();
            if (be instanceof ContainmentCraftingBlockEntity cbe && cbe.hasBoundSpirit() && !cbe.isBreached()) {
                list.add(cbe);
            }
        }
        return list;
    }

    @Unique
    private SpiritTier appliedDemonology$getBestTier(List<ContainmentCraftingBlockEntity> units) {
        return units.stream()
                .map(ContainmentCraftingBlockEntity::getBoundTier)
                .max(Comparator.naturalOrder())
                .orElse(SpiritTier.NONE);
    }
}
