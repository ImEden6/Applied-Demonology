package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.registry.ModBlockEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = AppliedDemonology.MODID, dist = Dist.CLIENT)
public class AppliedDemonologyClient {
    public AppliedDemonologyClient(IEventBus modEventBus) {
        modEventBus.addListener(this::registerRenderers);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), SpiritWispRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(), CastingItemRenderer::new);
    }
}
