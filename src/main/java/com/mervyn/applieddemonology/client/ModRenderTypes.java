package com.mervyn.applieddemonology.client;

import java.util.OptionalDouble;
import java.util.function.Function;

import com.mervyn.applieddemonology.AppliedDemonology;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class ModRenderTypes extends RenderType {
    private static final ShaderStateShard SPIRIT_WISP_SHADER = new ShaderStateShard(ModShaders::getSpiritWispShader);
    private static final ShaderStateShard OCCULT_GLOW_SHADER = new ShaderStateShard(ModShaders::getOccultGlowShader);
    private static final ShaderStateShard BEACON_BEAM_SHADER = new ShaderStateShard(GameRenderer::getRendertypeBeaconBeamShader);
    private static final ShaderStateShard LIGHTNING_SHADER = new ShaderStateShard(GameRenderer::getRendertypeLightningShader);

    private static final Function<ResourceLocation, RenderType> SPIRIT_WISP_VANILLA = Util.memoize(texture ->
            create(
                    AppliedDemonology.MODID + ":spirit_wisp_vanilla",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    CompositeState.builder()
                            .setShaderState(SPIRIT_WISP_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .createCompositeState(false)
            ));

    private static final Function<ResourceLocation, RenderType> OCCULT_GLOW_VANILLA = Util.memoize(texture ->
            create(
                    AppliedDemonology.MODID + ":occult_glow_vanilla",
                    DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    CompositeState.builder()
                            .setShaderState(OCCULT_GLOW_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .createCompositeState(false)
            ));

    private static final Function<ResourceLocation, RenderType> BEACON_IRIS_FALLBACK = Util.memoize(texture ->
            create(
                    AppliedDemonology.MODID + ":beacon_glow_iris",
                    DefaultVertexFormat.BLOCK,
                    VertexFormat.Mode.QUADS,
                    256,
                    false,
                    true,
                    CompositeState.builder()
                            .setShaderState(BEACON_BEAM_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .createCompositeState(false)
            ));

    private static final RenderType SIPHON_BEAM = create(
            AppliedDemonology.MODID + ":siphon_beam",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(LIGHTNING_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );

    private static final RenderType XRAY_LINES = create(
            AppliedDemonology.MODID + ":xray_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            256,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(3.0)))
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .createCompositeState(false)
    );

    private ModRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
            boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static boolean useIrisFallback() {
        return IrisCompat.isShaderPackInUse() || ModShaders.getSpiritWispShader() == null || ModShaders.getOccultGlowShader() == null;
    }

    public static RenderType spiritWisp(ResourceLocation texture) {
        if (useIrisFallback()) {
            return BEACON_IRIS_FALLBACK.apply(texture);
        }
        return SPIRIT_WISP_VANILLA.apply(texture);
    }

    public static RenderType occultGlow(ResourceLocation texture) {
        if (useIrisFallback()) {
            return BEACON_IRIS_FALLBACK.apply(texture);
        }
        return OCCULT_GLOW_VANILLA.apply(texture);
    }

    public static RenderType siphonBeam() {
        return SIPHON_BEAM;
    }

    public static RenderType xrayLines() {
        return XRAY_LINES;
    }

    public static void emitGlowVertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z,
            float u, float v, int r, int g, int b, int a, boolean irisFallback) {
        if (irisFallback) {
            vc.addVertex(pose, x, y, z)
                    .setColor(r, g, b, a)
                    .setUv(u, v)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0, 1, 0);
        } else {
            vc.addVertex(pose, x, y, z)
                    .setUv(u, v)
                    .setColor(r, g, b, a);
        }
    }
}
