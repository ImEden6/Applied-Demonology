package com.mervyn.applieddemonology.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.me.cluster.implementations.CraftingCPUCluster;

@Mixin(CraftingCPUCluster.class)
public interface MixinCraftingCPUCluster {
    @Accessor(value = "accelerator", remap = false)
    int appliedDemonology$getAccelerator();

    @Accessor(value = "accelerator", remap = false)
    void appliedDemonology$setAccelerator(int accelerator);
}
