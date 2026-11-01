package com.mervyn.applieddemonology.mixin;

import java.util.Iterator;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mervyn.applieddemonology.AppliedDemonologyConfig;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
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

    @WrapOperation(
            method = "executeCrafting",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/api/networking/crafting/ICraftingProvider;pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"
            )
    )
    private boolean appliedDemonology$handlePushPatternRefunds(
            ICraftingProvider provider,
            IPatternDetails details,
            KeyCounter[] craftingContainer,
            Operation<Boolean> original) {
        boolean success = original.call(provider, details, craftingContainer);
        if (success && craftingContainer != null) {
            appliedDemonology$rollInputRefunds(craftingContainer);
        }
        return success;
    }

    @WrapOperation(
            method = "insert",
            at = @At(
                    value = "INVOKE",
                    target = "Lappeng/crafting/inv/ListCraftingInventory;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;)J"
            )
    )
    private long appliedDemonology$handleBonusByproducts(
            ListCraftingInventory inv,
            AEKey what,
            long amount,
            Actionable mode,
            Operation<Long> original) {
        long inserted = original.call(inv, what, amount, mode);
        if (mode == Actionable.MODULATE && this.job != null) {
            appliedDemonology$rollBonusOutputs(what, amount);
        }
        return inserted;
    }

    @Inject(method = "finishJob", at = @At("HEAD"))
    private void appliedDemonology$onFinishJob(boolean success, CallbackInfo ci) {
        ContainmentCraftingBlockEntity cbe = appliedDemonology$getContainmentUnit();
        if (cbe != null) {
            cbe.resetJobRefunds();
        }
    }

    private void appliedDemonology$rollInputRefunds(KeyCounter[] craftingContainer) {
        ContainmentCraftingBlockEntity cbe = appliedDemonology$getContainmentUnit();
        if (cbe == null || !cbe.hasBoundSpirit() || cbe.isBreached()) {
            return;
        }

        SpiritTier tier = cbe.getBoundTier();
        double chance = tier.getRefundChance();
        if (chance <= 0.0) {
            return;
        }

        int maxRefunds = AppliedDemonologyConfig.SERVER != null ?
                AppliedDemonologyConfig.SERVER.maxRefundsPerJob.get() : 64;

        for (KeyCounter counter : craftingContainer) {
            if (counter == null) {
                continue;
            }
            for (var entry : counter) {
                AEKey key = entry.getKey();
                long count = entry.getLongValue();
                for (long i = 0; i < count; i++) {
                    if (cbe.getRefundsThisJob() >= maxRefunds) {
                        return;
                    }
                    if (Math.random() < chance) {
                        this.inventory.insert(key, 1, Actionable.MODULATE);
                        cbe.addRefunds(1);
                    }
                }
            }
        }
    }

    private void appliedDemonology$rollBonusOutputs(AEKey what, long amount) {
        if (this.job == null) {
            return;
        }

        ContainmentCraftingBlockEntity cbe = appliedDemonology$getContainmentUnit();
        if (cbe == null || !cbe.hasBoundSpirit() || cbe.isBreached()) {
            return;
        }

        Map<IPatternDetails, ?> tasks =
                ((ExecutingCraftingJobAccessor) (Object) this.job).appliedDemonology$getTasks();
        if (tasks == null || tasks.isEmpty()) {
            return;
        }

        boolean isDeclaredSecondary = false;
        for (IPatternDetails details : tasks.keySet()) {
            var outputs = details.getOutputs();
            for (int i = 1; i < outputs.size(); i++) {
                if (outputs.get(i).what().equals(what)) {
                    isDeclaredSecondary = true;
                    break;
                }
            }
            if (isDeclaredSecondary) {
                break;
            }
        }

        if (!isDeclaredSecondary) {
            return;
        }

        SpiritTier tier = cbe.getBoundTier();
        RandomSource random = RandomSource.create();
        long totalBonus = 0;
        for (long i = 0; i < amount; i++) {
            totalBonus += tier.calculateBonusOutputs(random);
        }

        if (totalBonus > 0) {
            this.inventory.insert(what, totalBonus, Actionable.MODULATE);
        }
    }

    @Nullable
    private ContainmentCraftingBlockEntity appliedDemonology$getContainmentUnit() {
        if (this.cluster == null) {
            return null;
        }
        Iterator<CraftingBlockEntity> it = this.cluster.getBlockEntities();
        while (it.hasNext()) {
            CraftingBlockEntity be = it.next();
            if (be instanceof ContainmentCraftingBlockEntity cbe) {
                return cbe;
            }
        }
        return null;
    }
}
