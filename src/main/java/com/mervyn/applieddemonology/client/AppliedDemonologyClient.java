package com.mervyn.applieddemonology.client;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mervyn.applieddemonology.registry.ModBlockEntities;
import com.mervyn.applieddemonology.registry.ModMenus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = AppliedDemonology.MODID, dist = Dist.CLIENT)
public class AppliedDemonologyClient {
    public AppliedDemonologyClient(IEventBus modEventBus) {
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(this::registerAdditionalModels);
        modEventBus.addListener(this::registerScreens);
        modEventBus.addListener(ModShaders::registerShaders);
        NeoForge.EVENT_BUS.addListener(PactWandHighlightRenderer::onRenderLevelStage);
        NeoForge.EVENT_BUS.addListener(ModTooltips::onItemTooltip);
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.PACT_TERMINAL.get(), PactTerminalScreen::new);
    }

    private void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(CastingItemRenderer.ELDRITCH_RING_MODEL);
    }

    private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(), SpiritWispRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPIRIT_PROCESSING_CHAMBER.get(), SpiritWispRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(), CastingItemRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PACT_STABILIZER.get(), PactStabilizerRenderer::new);
    }
}
