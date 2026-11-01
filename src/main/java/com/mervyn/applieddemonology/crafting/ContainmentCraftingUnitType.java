package com.mervyn.applieddemonology.crafting;

import java.util.function.Supplier;

import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;

public class ContainmentCraftingUnitType implements ICraftingUnitType {
    private final Supplier<? extends Item> itemSupplier;

    public ContainmentCraftingUnitType(Supplier<? extends Item> itemSupplier) {
        this.itemSupplier = itemSupplier;
    }

    @Override
    public long getStorageBytes() {
        return 0L;
    }

    @Override
    public int getAcceleratorThreads() {
        return 0;
    }

    @Override
    public Item getItemFromType() {
        return itemSupplier.get();
    }
}
