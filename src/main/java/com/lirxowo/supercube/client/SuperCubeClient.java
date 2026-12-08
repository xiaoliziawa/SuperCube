package com.lirxowo.supercube.client;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.client.paint.PaintClient;
import com.lirxowo.supercube.client.renderer.BlackHoleRenderer;
import com.lirxowo.supercube.client.renderer.BlackHoleRenderTypes;
import com.lirxowo.supercube.client.renderer.GlassCubeRenderer;
import com.lirxowo.supercube.client.renderer.GlassCubeRenderTypes;
import com.lirxowo.supercube.client.renderer.HypercubeRenderer;
import com.lirxowo.supercube.client.renderer.HypercubeRenderTypes;
import com.lirxowo.supercube.client.renderer.MirrorPolyhedronRenderer;
import com.lirxowo.supercube.client.renderer.MirrorPolyhedronRenderTypes;
import com.lirxowo.supercube.client.renderer.NeonwaveRenderer;
import com.lirxowo.supercube.client.renderer.NeonwaveRenderTypes;
import com.lirxowo.supercube.client.renderer.PaintRenderTypes;
import com.lirxowo.supercube.client.renderer.RubikCubeRenderer;
import com.lirxowo.supercube.client.renderer.RubikCubeRenderTypes;
import com.lirxowo.supercube.client.renderer.gui.MenuBackgroundRenderer;
import com.lirxowo.supercube.client.screen.ProjectionScreen;
import com.lirxowo.supercube.registry.SuperCubeContent;
import com.lirxowo.supercube.network.PaintResultPayload;
import com.lirxowo.supercube.network.PaintSyncPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = SuperCube.MODID, value = Dist.CLIENT)
public final class SuperCubeClient {
    @SubscribeEvent
    public static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(PaintSyncPayload.TYPE, PaintClient::synchronize);
        event.register(PaintResultPayload.TYPE, PaintClient::complete);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(SuperCubeContent.PROJECTION_MENU.get(), ProjectionScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SuperCubeContent.HYPERCUBE_BLOCK_ENTITY.get(), context -> new HypercubeRenderer());
        event.registerBlockEntityRenderer(SuperCubeContent.BLACK_HOLE_BLOCK_ENTITY.get(), context -> new BlackHoleRenderer());
        event.registerBlockEntityRenderer(SuperCubeContent.RUBIK_CUBE_BLOCK_ENTITY.get(), context -> new RubikCubeRenderer());
        event.registerBlockEntityRenderer(SuperCubeContent.NEONWAVE_BLOCK_ENTITY.get(), context -> new NeonwaveRenderer());
        event.registerBlockEntityRenderer(SuperCubeContent.GLASS_CUBE_BLOCK_ENTITY.get(), context -> new GlassCubeRenderer());
        event.registerBlockEntityRenderer(SuperCubeContent.MIRROR_POLYHEDRON_BLOCK_ENTITY.get(), context -> new MirrorPolyhedronRenderer());
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PaintRenderTypes.PIPELINE);
        event.registerOitPipelineSet(PaintRenderTypes.OIT_PIPELINES);
        event.registerPipeline(HypercubeRenderTypes.PIPELINE);
        event.registerPipeline(HypercubeRenderTypes.GLOW_PIPELINE);
        event.registerOitPipelineSet(HypercubeRenderTypes.OIT_PIPELINES);
        event.registerPipeline(HypercubeRenderTypes.BEAM_PIPELINE);
        event.registerOitPipelineSet(HypercubeRenderTypes.BEAM_OIT_PIPELINES);
        event.registerPipeline(BlackHoleRenderTypes.PIPELINE);
        event.registerOitPipelineSet(BlackHoleRenderTypes.OIT_PIPELINES);
        event.registerPipeline(RubikCubeRenderTypes.PIPELINE);
        event.registerOitPipelineSet(RubikCubeRenderTypes.OIT_PIPELINES);
        event.registerPipeline(NeonwaveRenderTypes.PIPELINE);
        event.registerOitPipelineSet(NeonwaveRenderTypes.OIT_PIPELINES);
        event.registerPipeline(GlassCubeRenderTypes.PIPELINE);
        event.registerOitPipelineSet(GlassCubeRenderTypes.OIT_PIPELINES);
        event.registerPipeline(MirrorPolyhedronRenderTypes.PIPELINE);
        event.registerPipeline(MirrorPolyhedronRenderTypes.GLOW_PIPELINE);
        event.registerOitPipelineSet(MirrorPolyhedronRenderTypes.OIT_PIPELINES);
        event.registerPipeline(MenuBackgroundRenderer.STAR_NEST_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.AVATAR_WIND_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.ASCENT_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.PARADISE_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.AVATAR_RIFT_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.PARADISE_GALAXY_PIPELINE);
        event.registerPipeline(MenuBackgroundRenderer.PARADISE_SMOKE_PIPELINE);
    }
}
