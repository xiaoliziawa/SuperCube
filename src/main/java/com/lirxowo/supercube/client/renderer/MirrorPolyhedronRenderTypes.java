package com.lirxowo.supercube.client.renderer;

import com.lirxowo.supercube.SuperCube;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class MirrorPolyhedronRenderTypes {
    public static final float SCENE_RADIUS = 2.1F;
    public static final int INNER_STEP_SHIFT = 4;
    public static final int OUTER_STEP_SHIFT = 11;
    public static final int SAMPLE_SHIFT = 19;
    private static final RenderPipeline.Snippet SNIPPET = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withVertexShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/mirror_polyhedron"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(SuperCube.MODID, "core/mirror_polyhedron"))
            .withShaderDefine("MIRROR_POLYHEDRON_SCENE_RADIUS", SCENE_RADIUS)
            .withShaderDefine("MIRROR_POLYHEDRON_INNER_STEP_SHIFT", INNER_STEP_SHIFT)
            .withShaderDefine("MIRROR_POLYHEDRON_OUTER_STEP_SHIFT", OUTER_STEP_SHIFT)
            .withShaderDefine("MIRROR_POLYHEDRON_SAMPLE_SHIFT", SAMPLE_SHIFT)
            .withVertexBinding(0, VertexFormat.builder(0)
                    .addAttribute(DefaultVertexFormat.POSITION_SEMANTIC_NAME, GpuFormat.RGB32_FLOAT)
                    .addAttribute(DefaultVertexFormat.COLOR_SEMANTIC_NAME, GpuFormat.RGBA8_UNORM)
                    .addAttribute(DefaultVertexFormat.UV0_SEMANTIC_NAME, GpuFormat.RG32_FLOAT)
                    .addAttribute(DefaultVertexFormat.UV3_SEMANTIC_NAME, GpuFormat.RG32_FLOAT).build())
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .buildSnippet();
    public static final RenderPipeline PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/mirror_polyhedron"))
            .withShaderDefine("MIRROR_POLYHEDRON_CORE_PASS")
            .withDepthStencilState(DepthStencilState.DEFAULT)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();
    public static final RenderPipeline GLOW_PIPELINE = RenderPipeline.builder(SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(SuperCube.MODID, "pipeline/mirror_polyhedron_glow"))
            .withShaderDefine("MIRROR_POLYHEDRON_GLOW_PASS")
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();
    public static final OitPipelineSet OIT_PIPELINES = OitPipelineSet.builder(
            Identifier.fromNamespaceAndPath(SuperCube.MODID, "mirror_polyhedron"), RenderPipeline.builder(SNIPPET)).build();
    public static final RenderType MIRROR_POLYHEDRON = RenderType.create("supercube_mirror_polyhedron", RenderSetup.builder(PIPELINE)
            .setOitPipelines(OIT_PIPELINES)
            .sortOnUpload()
            .createRenderSetup());
    public static final RenderType MIRROR_POLYHEDRON_GLOW = RenderType.create("supercube_mirror_polyhedron_glow", RenderSetup.builder(GLOW_PIPELINE)
            .sortOnUpload()
            .createRenderSetup());

    public static int encodeQuality(int bounces, int innerSteps, int outerSteps, int samples) {
        return bounces | innerSteps << INNER_STEP_SHIFT | outerSteps << OUTER_STEP_SHIFT | samples << SAMPLE_SHIFT;
    }
}
