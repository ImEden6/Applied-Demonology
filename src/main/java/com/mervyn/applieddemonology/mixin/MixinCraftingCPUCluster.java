package com.mervyn.applieddemonology.mixin;

import java.util.Iterator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;

@Mixin(CraftingCPUCluster.class)
public abstract class MixinCraftingCPUCluster {
    @Shadow
    public abstract Iterator<CraftingBlockEntity> getBlockEntities();

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void appliedDemonology$checkBreachedContainment(CallbackInfoReturnable<Boolean> cir) {
        Iterator<CraftingBlockEntity> it = getBlockEntities();
        while (it.hasNext()) {
            CraftingBlockEntity be = it.next();
            if (be instanceof ContainmentCraftingBlockEntity cbe && cbe.isBreached()) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
