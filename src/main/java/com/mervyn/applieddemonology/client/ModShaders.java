package com.mervyn.applieddemonology.client;

import java.io.IOException;

import org.jetbrains.annotations.Nullable;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

public final class ModShaders {
    @Nullable
    private static ShaderInstance spiritWispShader;
    @Nullable
    private static ShaderInstance occultGlowShader;

    private ModShaders() {
    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "spirit_wisp"),
                            DefaultVertexFormat.POSITION_TEX_COLOR
                    ),
                    loaded -> spiritWispShader = loaded
            );
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(AppliedDemonology.MODID, "occult_glow"),
                            DefaultVertexFormat.POSITION_TEX_COLOR
                    ),
                    loaded -> occultGlowShader = loaded
            );
        } catch (IOException e) {
            AppliedDemonology.LOGGER.error("Failed to register Applied Demonology shaders", e);
        }
    }

    @Nullable
    public static ShaderInstance getSpiritWispShader() {
        return spiritWispShader;
    }

    @Nullable
    public static ShaderInstance getOccultGlowShader() {
        return occultGlowShader;
    }
}
