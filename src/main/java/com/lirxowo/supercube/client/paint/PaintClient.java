package com.lirxowo.supercube.client.paint;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.client.renderer.PaintRenderTypes;
import com.lirxowo.supercube.client.renderer.state.PaintRenderState;
import com.lirxowo.supercube.client.screen.BrushScreen;
import com.lirxowo.supercube.config.BrushClientConfig;
import com.lirxowo.supercube.config.BrushConfig;
import com.lirxowo.supercube.network.PaintRequestPayload;
import com.lirxowo.supercube.network.PaintResultPayload;
import com.lirxowo.supercube.network.PaintSyncPayload;
import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.registry.SuperCubeContent;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = SuperCube.MODID, value = Dist.CLIENT)
public final class PaintClient {
    private static final int MAX_PENDING_REQUESTS = 128;
    private static final int RESPONSE_TIMEOUT_TICKS = 200;
    private static final double ANIMATION_PERIOD = Math.PI * 200.0;
    private static final ContextKey<PaintRenderState> RENDER_STATE = new ContextKey<>(
            Identifier.fromNamespaceAndPath(SuperCube.MODID, "plasma_paint"));
    private static final Long2ObjectOpenHashMap<List<PaintMesh>> BLOCKS = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<LongSet> CHUNKS = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<PaintSurfaceSnapshot[]> SURFACES = new Long2ObjectOpenHashMap<>();
    private static final Int2ObjectLinkedOpenHashMap<PendingPaint> PENDING = new Int2ObjectLinkedOpenHashMap<>();
    private static final ArrayDeque<PaintRequestPayload> REQUESTS = new ArrayDeque<>();
    private static @Nullable ClientLevel level;
    private static int nextRequestId;
    private static boolean openRequested;

    @SubscribeEvent
    public static void useBrush(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isUseItem() || minecraft.gui.screen() != null || minecraft.player == null
                || !minecraft.player.isAlive() || minecraft.player.isSpectator()
                || !minecraft.player.isHolding(SuperCubeContent.PLASMA_BRUSH.get())) return;
        ensureLevel(minecraft.level);
        event.setCanceled(true);
        event.setSwingHand(false);
        openRequested = true;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ensureLevel(minecraft.level);
        if (level == null) return;
        if (openRequested) {
            openRequested = false;
            if (minecraft.gui.screen() == null && minecraft.player != null && minecraft.player.isAlive()
                    && !minecraft.player.isSpectator() && minecraft.player.isHolding(SuperCubeContent.PLASMA_BRUSH.get())) {
                minecraft.gui.setScreen(new BrushScreen());
            }
        }
        for (int count = 0; count < BrushConfig.REQUESTS_PER_TICK.get() && !REQUESTS.isEmpty(); count++) {
            PaintRequestPayload request = REQUESTS.removeFirst();
            PendingPaint pending = PENDING.get(request.requestId());
            if (pending == null) continue;
            pending.sentAt = level.getGameTime();
            ClientPacketDistributor.sendToServer(request);
        }
        PENDING.values().removeIf(pending -> pending.sentAt >= 0 && level.getGameTime() - pending.sentAt > RESPONSE_TIMEOUT_TICKS);
    }

    public static void submit(PaintStroke stroke, boolean erase) {
        Minecraft minecraft = Minecraft.getInstance();
        ensureLevel(minecraft.level);
        if (level == null || minecraft.player == null) return;
        if (PENDING.size() >= MAX_PENDING_REQUESTS) {
            showStatus("message.supercube.brush.busy");
            return;
        }
        int requestId = nextRequestId = nextRequestId == Integer.MAX_VALUE ? 1 : nextRequestId + 1;
        PaintRequestPayload request = new PaintRequestPayload(requestId, stroke, erase);
        PaintMesh mesh = erase ? null : PaintMesh.create(stroke, level, 0);
        PENDING.put(requestId, new PendingPaint(request, mesh));
        REQUESTS.addLast(request);
    }

    public static void synchronize(PaintSyncPayload payload, IPayloadContext context) {
        ensureLevel(Minecraft.getInstance().level);
        if (level == null || !level.dimension().identifier().equals(payload.dimension())) return;
        long key = payload.pos().asLong();
        List<PaintMesh> meshes = BLOCKS.get(key);
        if (payload.replace()) {
            removeBlock(payload.pos());
            meshes = null;
        }
        if (!payload.strokes().isEmpty()) {
            if (meshes == null) {
                meshes = new ArrayList<>();
                BLOCKS.put(key, meshes);
                CHUNKS.computeIfAbsent(ChunkPos.pack(payload.pos()), ignored -> new LongOpenHashSet()).add(key);
            }
            for (PaintStroke stroke : payload.strokes()) {
                if (!stroke.pos().equals(payload.pos()) || meshes.size() >= PaintStroke.MAX_STROKES_PER_BLOCK) continue;
                meshes.add(PaintMesh.create(stroke, level, 0));
                PENDING.values().removeIf(pending -> !pending.request.erase() && pending.request.stroke().equals(stroke));
            }
        }
    }

    public static void complete(PaintResultPayload payload, IPayloadContext context) {
        PendingPaint pending = PENDING.remove(payload.requestId());
        if (pending != null && !payload.accepted()) showStatus("message.supercube.brush.rejected");
    }

    private static void showStatus(String key) {
        Minecraft minecraft = Minecraft.getInstance();
        Component message = Component.translatable(key);
        if (minecraft.gui.screen() instanceof BrushScreen screen) screen.showStatus(message);
        else if (minecraft.player != null) minecraft.player.sendOverlayMessage(message);
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        ensureLevel(event.getLevel());
        Minecraft minecraft = Minecraft.getInstance();
        BrushScreen screen = minecraft.gui.screen() instanceof BrushScreen brush ? brush : null;
        if (screen != null) {
            screen.updateCamera(event.getCamera());
            event.getRenderState().blockOutlineRenderState = null;
        }
        if (BLOCKS.isEmpty() && PENDING.isEmpty() && screen == null) return;
        Vec3 camera = event.getCamera().position();
        double distance = BrushClientConfig.VIEW_DISTANCE.get();
        double distanceSquared = distance * distance;
        List<PaintMesh> visible = new ArrayList<>();
        var blocks = BLOCKS.long2ObjectEntrySet().iterator();
        while (blocks.hasNext()) {
            var entry = blocks.next();
            List<PaintMesh> meshes = entry.getValue();
            if (meshes.isEmpty()) continue;
            PaintMesh first = meshes.getFirst();
            if (first.bounds().distanceToSqr(camera) > distanceSquared || !event.getFrustum().isVisible(first.bounds())) continue;
            BlockState support = level.getBlockState(first.stroke().pos());
            meshes.removeIf(mesh -> mesh.stroke().support() != support);
            if (meshes.isEmpty()) {
                removeChunkIndex(first.stroke().pos());
                blocks.remove();
                continue;
            }
            for (int index = 0; index < meshes.size(); index++) {
                PaintMesh mesh = meshes.get(index);
                meshes.set(index, mesh.refresh(level));
            }
            visible.addAll(meshes);
        }
        for (PendingPaint pending : PENDING.values()) {
            PaintMesh mesh = pending.mesh;
            if (mesh != null && mesh.bounds().distanceToSqr(camera) <= distanceSquared
                    && event.getFrustum().isVisible(mesh.bounds()) && level.getBlockState(mesh.stroke().pos()) == mesh.stroke().support()) {
                pending.mesh = mesh.refresh(level);
                visible.add(pending.mesh);
            }
        }
        if (screen != null) {
            PaintMesh preview = screen.preview();
            if (preview != null) visible.add(preview);
            PaintMesh cursor = screen.cursor();
            if (cursor != null) visible.add(cursor);
        }
        if (visible.isEmpty()) return;
        double animationTime = (event.getRenderState().gameTime + event.getRenderState().worldPartialTicks) / 20.0
                * BrushClientConfig.ANIMATION_SPEED.get();
        event.getRenderState().setRenderData(RENDER_STATE, new PaintRenderState(visible, camera,
                (float) Math.IEEEremainder(animationTime, ANIMATION_PERIOD), 0xFF000000 | BrushClientConfig.COLOR.get()));
    }

    @SubscribeEvent
    public static void submitGeometry(SubmitCustomGeometryEvent event) {
        PaintRenderState state = event.getLevelRenderState().getRenderData(RENDER_STATE);
        if (state != null) event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), PaintRenderTypes.PAINT, state);
    }

    @SubscribeEvent
    public static void lockCamera(ViewportEvent.ComputeCameraAngles event) {
        if (Minecraft.getInstance().gui.screen() instanceof BrushScreen screen) {
            event.setYaw(screen.lockedYaw());
            event.setPitch(screen.lockedPitch());
            event.setRoll(0.0F);
        }
    }

    @SubscribeEvent
    public static void hideHud(RenderGuiEvent.Pre event) {
        if (Minecraft.getInstance().gui.screen() instanceof BrushScreen) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void hideHand(RenderHandEvent event) {
        if (Minecraft.getInstance().gui.screen() instanceof BrushScreen) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void unloadChunk(ChunkEvent.Unload event) {
        if (event.getLevel() != level) return;
        long key = event.getChunk().getPos().pack();
        LongSet positions = CHUNKS.remove(key);
        if (positions != null) positions.forEach((long pos) -> BLOCKS.remove(pos));
        PENDING.values().removeIf(pending -> ChunkPos.pack(pending.request.stroke().pos()) == key);
        REQUESTS.removeIf(request -> !PENDING.containsKey(request.requestId()));
        var surfaces = SURFACES.long2ObjectEntrySet().iterator();
        while (surfaces.hasNext()) {
            if (ChunkPos.pack(BlockPos.of(surfaces.next().getLongKey())) == key) surfaces.remove();
        }
    }

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ensureLevel(null);
        openRequested = false;
    }

    private static void removeBlock(BlockPos pos) {
        BLOCKS.remove(pos.asLong());
        removeChunkIndex(pos);
    }

    private static void removeChunkIndex(BlockPos pos) {
        long key = ChunkPos.pack(pos);
        LongSet positions = CHUNKS.get(key);
        if (positions == null) return;
        positions.remove(pos.asLong());
        if (positions.isEmpty()) CHUNKS.remove(key);
    }

    private static void ensureLevel(@Nullable ClientLevel current) {
        if (level == current) return;
        level = current;
        BLOCKS.clear();
        CHUNKS.clear();
        SURFACES.clear();
        PENDING.clear();
        REQUESTS.clear();
        openRequested = false;
    }

    public static PaintSurfaceSnapshot surfaces(ClientLevel current, BlockPos pos, Direction face) {
        ensureLevel(current);
        PaintSurfaceSnapshot[] snapshots = SURFACES.computeIfAbsent(pos.asLong(),
                ignored -> new PaintSurfaceSnapshot[Direction.Axis.values().length]);
        int axis = face.getAxis().ordinal();
        PaintSurfaceSnapshot snapshot = snapshots[axis];
        if (snapshot == null) {
            snapshot = new PaintSurfaceSnapshot(pos, face.getAxis());
            snapshots[axis] = snapshot;
        }
        snapshot.refresh(current);
        return snapshot;
    }

    private static final class PendingPaint {
        private final PaintRequestPayload request;
        private @Nullable PaintMesh mesh;
        private long sentAt = -1;

        private PendingPaint(PaintRequestPayload request, @Nullable PaintMesh mesh) {
            this.request = request;
            this.mesh = mesh;
        }
    }
}
