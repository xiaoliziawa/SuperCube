package com.lirxowo.supercube;

import com.lirxowo.supercube.config.BlackHoleConfig;
import com.lirxowo.supercube.config.BrushClientConfig;
import com.lirxowo.supercube.config.BrushConfig;
import com.lirxowo.supercube.config.GlassCubeConfig;
import com.lirxowo.supercube.config.HypercubeConfig;
import com.lirxowo.supercube.config.MirrorPolyhedronConfig;
import com.lirxowo.supercube.config.NeonwaveConfig;
import com.lirxowo.supercube.config.RubikCubeConfig;
import com.lirxowo.supercube.config.StarNestConfig;
import com.lirxowo.supercube.network.UpdateProjectionPayload;
import com.lirxowo.supercube.network.PaintRequestPayload;
import com.lirxowo.supercube.network.PaintResultPayload;
import com.lirxowo.supercube.network.PaintSyncPayload;
import com.lirxowo.supercube.paint.PaintServer;
import com.lirxowo.supercube.registry.SuperCubeContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(SuperCube.MODID)
public class SuperCube {
    public static final String MODID = "supercube";

    public SuperCube(IEventBus modBus, ModContainer container) {
        SuperCubeContent.register(modBus);
        modBus.addListener(SuperCube::registerPayloads);
        container.registerConfig(ModConfig.Type.CLIENT, HypercubeConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, BlackHoleConfig.SPEC, "supercube-black-hole-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, RubikCubeConfig.SPEC, "supercube-rubik-cube-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, NeonwaveConfig.SPEC, "supercube-neonwave-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, GlassCubeConfig.SPEC, "supercube-glass-cube-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, MirrorPolyhedronConfig.SPEC, "supercube-mirror-polyhedron-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, StarNestConfig.SPEC, "supercube-star-nest-client.toml");
        container.registerConfig(ModConfig.Type.CLIENT, BrushClientConfig.SPEC, "supercube-brush-client.toml");
        container.registerConfig(ModConfig.Type.SYNCED, BrushConfig.SPEC, "supercube-brush-synced.toml");
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(UpdateProjectionPayload.TYPE, UpdateProjectionPayload.STREAM_CODEC, UpdateProjectionPayload::handle);
        registrar.playToServer(PaintRequestPayload.TYPE, PaintRequestPayload.STREAM_CODEC, PaintServer::handle);
        registrar.playToClient(PaintSyncPayload.TYPE, PaintSyncPayload.STREAM_CODEC);
        registrar.playToClient(PaintResultPayload.TYPE, PaintResultPayload.STREAM_CODEC);
    }
}
