package com.mervyn.applieddemonology.compat.jade;

import com.mervyn.applieddemonology.block.ContainmentCraftingUnitBlock;
import com.mervyn.applieddemonology.block.PactStabilizerBlock;
import com.mervyn.applieddemonology.block.RitualPatternProviderBlock;
import com.mervyn.applieddemonology.block.SpiritProcessingChamberBlock;
import com.mervyn.applieddemonology.blockentity.ContainmentCraftingBlockEntity;
import com.mervyn.applieddemonology.blockentity.PactStabilizerBlockEntity;
import com.mervyn.applieddemonology.blockentity.RitualPatternProviderBlockEntity;
import com.mervyn.applieddemonology.blockentity.SpiritProcessingChamberBlockEntity;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class AppliedDemonologyJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(ContainmentUnitProvider.INSTANCE, ContainmentCraftingBlockEntity.class);
        registration.registerBlockDataProvider(RitualProviderProvider.INSTANCE, RitualPatternProviderBlockEntity.class);
        registration.registerBlockDataProvider(PactStabilizerProvider.INSTANCE, PactStabilizerBlockEntity.class);
        registration.registerBlockDataProvider(SpiritProcessingChamberProvider.INSTANCE, SpiritProcessingChamberBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ContainmentUnitProvider.INSTANCE, ContainmentCraftingUnitBlock.class);
        registration.registerBlockComponent(RitualProviderProvider.INSTANCE, RitualPatternProviderBlock.class);
        registration.registerBlockComponent(PactStabilizerProvider.INSTANCE, PactStabilizerBlock.class);
        registration.registerBlockComponent(SpiritProcessingChamberProvider.INSTANCE, SpiritProcessingChamberBlock.class);
    }
}
