package com.lirxowo.supercube.client.renderer.gui;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.config.MenuTheme;
import com.lirxowo.supercube.config.StarNestConfig;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

public final class MenuBackgroundRenderer {
    public static final int VOLUME_STEP_SHIFT = 5;
    private static final long ANIMATION_START_MILLIS = Util.getMillis();
    private static final MenuTextureSet WIND_TEXTURES = new MenuTextureSet("avatar_perlin.png", "avatar_wind.png", "avatar_watercolor.png");
    private static final MenuTextureSet ASCENT_TEXTURES = new MenuTextureSet("avatar_perlin.png", null, null);
    private static final MenuTextureSet RIFT_TEXTURES = new MenuTextureSet("rift_noise.png", "avatar_watercolor.png", null);
    private static final MenuTextureSet PARADISE_TEXTURES = new MenuTextureSet("paradise_kaliset.png", "paradise_noise.png", "paradise_sky.png");
    private static final MenuTextureSet GALAXY_TEXTURES = new MenuTextureSet("paradise_galaxy.png", null, null);
    private static final MenuTextureSet SMOKE_TEXTURES = new MenuTextureSet("paradise_fog.png", null, null);
    private static final RenderPipeline.Snippet SNIPPET = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withVertexShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/star_nest"))
            .withVertexBinding(0, VertexFormat.builder(0)
                    .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
                    .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
                    .addAttribute(DefaultVertexFormat.UV3_SEMANTIC_NAME, GpuFormat.RG32_FLOAT).build())
            .withCull(false)
            .buildSnippet();
    private static final RenderPipeline.Snippet SPRITE_SNIPPET = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withVertexShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/menu_sprite"))
            .withVertexBinding(0, VertexFormat.builder(0)
                    .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
                    .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
                    .addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT)
                    .addAttribute(DefaultVertexFormat.UV3_SEMANTIC_NAME, GpuFormat.RG32_FLOAT).build())
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .buildSnippet();
    public static final RenderPipeline STAR_NEST_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/star_nest"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/star_nest"))
            .withShaderDefine("STAR_NEST_VOLUME_STEP_SHIFT", VOLUME_STEP_SHIFT)
            .build();
    public static final RenderPipeline AVATAR_WIND_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/avatar_wind"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/avatar_wind"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .build();
    public static final RenderPipeline ASCENT_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/ascent"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/ascent"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .build();
    public static final RenderPipeline PARADISE_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/paradise"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/paradise"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .build();
    public static final RenderPipeline AVATAR_RIFT_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/avatar_rift"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/avatar_rift"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
            .build();
    public static final RenderPipeline PARADISE_GALAXY_PIPELINE = RenderPipeline.builder(SPRITE_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/paradise_galaxy"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/paradise_galaxy"))
            .build();
    public static final RenderPipeline PARADISE_SMOKE_PIPELINE = RenderPipeline.builder(SPRITE_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/paradise_smoke"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/paradise_smoke"))
            .build();
    private static @Nullable ScreenRectangle cachedBounds;

    public static boolean extractRenderState(GuiGraphicsExtractor graphics) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        if (width <= 0 || height <= 0) {
            return false;
        }
        ScreenRectangle bounds = cachedBounds;
        if (bounds == null || bounds.width() != width || bounds.height() != height) {
            cachedBounds = bounds = new ScreenRectangle(0, 0, width, height);
        }
        MenuTheme theme = StarNestConfig.THEME.get();
        long animationMillis = Util.getMillis() - ANIMATION_START_MILLIS;
        if (theme != MenuTheme.STAR_NEST) {
            animationMillis %= 3_600_000L;
        }
        float time = animationMillis / 1000.0F * StarNestConfig.ANIMATION_SPEED.get().floatValue();
        int quality = theme == MenuTheme.STAR_NEST
                ? StarNestConfig.ITERATIONS.get() | StarNestConfig.VOLUME_STEPS.get() << VOLUME_STEP_SHIFT : 0;
        RenderPipeline pipeline = switch (theme) {
            case AVATAR_WIND -> AVATAR_WIND_PIPELINE;
            case ASCENT -> ASCENT_PIPELINE;
            case PARADISE -> PARADISE_PIPELINE;
            case AVATAR_RIFT -> AVATAR_RIFT_PIPELINE;
            case STAR_NEST -> STAR_NEST_PIPELINE;
        };
        TextureSetup textures = switch (theme) {
            case AVATAR_WIND -> WIND_TEXTURES.get();
            case ASCENT -> ASCENT_TEXTURES.get();
            case PARADISE -> PARADISE_TEXTURES.get();
            case AVATAR_RIFT -> RIFT_TEXTURES.get();
            case STAR_NEST -> TextureSetup.noTexture();
        };
        graphics.submitGuiElementRenderState(new MenuBackgroundRenderState(pipeline, textures, bounds, time, quality));
        graphics.nextStratum();
        if (theme == MenuTheme.PARADISE) {
            graphics.submitGuiElementRenderState(new ParadiseParticlesRenderState(PARADISE_SMOKE_PIPELINE, SMOKE_TEXTURES.get(), bounds, time, false));
            graphics.submitGuiElementRenderState(new ParadiseParticlesRenderState(PARADISE_GALAXY_PIPELINE, GALAXY_TEXTURES.get(), bounds, time, true));
            graphics.nextStratum();
        }
        return true;
    }
}
