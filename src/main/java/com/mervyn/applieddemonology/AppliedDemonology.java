package com.mervyn.applieddemonology;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import com.mervyn.applieddemonology.network.PactSnapshotPayload;
import com.mervyn.applieddemonology.part.BindingStrainEmitterPart;
import com.mervyn.applieddemonology.part.PactMonitorPart;
import com.mervyn.applieddemonology.part.PactTerminalPart;
import com.mervyn.applieddemonology.registry.ModBlockEntities;
import com.mervyn.applieddemonology.registry.ModBlocks;
import com.mervyn.applieddemonology.registry.ModDataComponents;
import com.mervyn.applieddemonology.registry.ModItems;
import com.mervyn.applieddemonology.registry.ModMenus;

import appeng.api.AECapabilities;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.parts.PartModels;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AppliedDemonology.MODID)
public class AppliedDemonology {
    public static final String MODID = "applied_demonology";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            CREATIVE_MODE_TABS.register("tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.applied_demonology"))
                    .icon(() -> ModItems.CONTAINMENT_CRAFTING_UNIT.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ModItems.CONTAINMENT_CRAFTING_UNIT.get());
                        output.accept(ModItems.RITUAL_PATTERN_PROVIDER.get());
                        output.accept(ModItems.IESNIUM_RITUAL_PATTERN_PROVIDER.get());
                        output.accept(ModItems.ELDRITCH_RITUAL_PATTERN_PROVIDER.get());
                        output.accept(ModItems.SPIRIT_PROCESSING_CHAMBER.get());
                        output.accept(ModItems.PACT_STABILIZER.get());
                        output.accept(ModItems.PACT_TERMINAL.get());
                        output.accept(ModItems.PACT_MONITOR.get());
                        output.accept(ModItems.BINDING_STRAIN_EMITTER.get());
                        output.accept(ModItems.PACT_SEAL.get());
                        output.accept(ModItems.PACT_WAND.get());
                    })
                    .build());

    public AppliedDemonology(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        PartModels.registerModels(
                PactMonitorPart.MODEL_FRONT_OFF,
                PactMonitorPart.MODEL_FRONT_ON,
                PactTerminalPart.MODEL_FRONT_OFF,
                PactTerminalPart.MODEL_FRONT_ON,
                BindingStrainEmitterPart.MODEL_OFF,
                BindingStrainEmitterPart.MODEL_ON
        );

        modContainer.registerConfig(ModConfig.Type.SERVER, AppliedDemonologyConfig.SERVER_SPEC);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                PactSnapshotPayload.TYPE,
                PactSnapshotPayload.STREAM_CODEC,
                PactSnapshotPayload::handleClient
        );
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModBlockEntities.CONTAINMENT_CRAFTING_UNIT.get(),
                (be, context) -> (IInWorldGridNodeHost) be
        );

        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(),
                (be, context) -> (IInWorldGridNodeHost) be
        );

        event.registerBlockEntity(
                AECapabilities.GENERIC_INTERNAL_INV,
                ModBlockEntities.RITUAL_PATTERN_PROVIDER.get(),
                (be, context) -> be.getLogic().getReturnInv()
        );

        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModBlockEntities.PACT_STABILIZER.get(),
                (be, context) -> (IInWorldGridNodeHost) be
        );

        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                ModBlockEntities.SPIRIT_PROCESSING_CHAMBER.get(),
                (be, context) -> (IInWorldGridNodeHost) be
        );

        event.registerBlockEntity(
                AECapabilities.CRAFTING_MACHINE,
                ModBlockEntities.SPIRIT_PROCESSING_CHAMBER.get(),
                (be, context) -> be
        );
    }
}
