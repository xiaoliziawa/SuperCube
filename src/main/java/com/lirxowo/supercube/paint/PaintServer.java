package com.lirxowo.supercube.paint;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.config.BrushConfig;
import com.lirxowo.supercube.network.PaintRequestPayload;
import com.lirxowo.supercube.network.PaintResultPayload;
import com.lirxowo.supercube.network.PaintSyncPayload;
import com.lirxowo.supercube.registry.SuperCubeContent;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = SuperCube.MODID)
public final class PaintServer {
    private static final Map<ServerPlayer, RateLimit> RATES = new WeakHashMap<>();

    public static void handle(PaintRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        boolean accepted = apply(payload, player);
        PacketDistributor.sendToPlayer(player, new PaintResultPayload(payload.requestId(), accepted));
    }

    private static boolean apply(PaintRequestPayload payload, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !player.getAbilities().mayBuild
                || !player.isHolding(SuperCubeContent.PLASMA_BRUSH.get())) return false;
        ServerLevel level = player.level();
        RateLimit rate = RATES.computeIfAbsent(player, ignored -> new RateLimit());
        if (rate.tick != level.getGameTime()) {
            rate.tick = level.getGameTime();
            rate.requests = 0;
        }
        if (++rate.requests > BrushConfig.REQUESTS_PER_TICK.get()) return false;
        PaintStroke stroke = payload.stroke();
        if (!level.hasChunkAt(stroke.pos()) || !level.mayInteract(player, stroke.pos())
                || level.getBlockState(stroke.pos()) != stroke.support() || stroke.support().isAir()) return false;
        List<AABB> boxes = stroke.support().getShape(level, stroke.pos()).toAabbs();
        Vec3 blockOrigin = Vec3.atLowerCornerOf(stroke.pos());
        Vec3 eye = player.getEyePosition();
        double reach = BrushConfig.REACH.get() + 0.5;
        double reachSquared = reach * reach;
        Vec3 previous = stroke.points().getFirst();
        if (PaintSurface.supportingBox(boxes, stroke.face(), previous, previous) == null
                || !visible(player, stroke, blockOrigin.add(previous), eye, reachSquared)) return false;
        for (int index = 1; index < stroke.points().size(); index++) {
            Vec3 point = stroke.points().get(index);
            if (PaintSurface.supportingBox(boxes, stroke.face(), previous, point) == null
                    || !visible(player, stroke, blockOrigin.add(point), eye, reachSquared)
                    || !visible(player, stroke, blockOrigin.add(previous.lerp(point, 0.5)), eye, reachSquared)) return false;
            previous = point;
        }
        PaintSavedData data = PaintSavedData.get(level);
        ChunkPos chunk = ChunkPos.containing(stroke.pos());
        data.prune(level, chunk);
        if (payload.erase()) {
            if (data.erase(stroke.pos(), stroke.face())) syncBlock(level, data, stroke.pos());
        } else if (data.add(stroke, BrushConfig.POINTS_PER_CHUNK.get())) {
            PacketDistributor.sendToPlayersTrackingChunk(level, chunk,
                    new PaintSyncPayload(level.dimension().identifier(), stroke.pos(), false, List.of(stroke)));
        } else {
            player.sendOverlayMessage(Component.translatable("message.supercube.brush.full"));
            return false;
        }
        return true;
    }

    private static boolean visible(ServerPlayer player, PaintStroke stroke, Vec3 point, Vec3 eye, double reachSquared) {
        if (eye.distanceToSqr(point) > reachSquared) return false;
        Vec3 direction = point.subtract(eye).normalize();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, point.add(direction.scale(0.01)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(stroke.pos())
                && hit.getDirection() == stroke.face() && hit.getLocation().distanceToSqr(point) < 0.0001;
    }

    @SubscribeEvent
    public static void sendChunk(ChunkWatchEvent.Sent event) {
        PaintSavedData data = PaintSavedData.get(event.getLevel());
        data.prune(event.getLevel(), event.getPos());
        Set<BlockPos> sent = new HashSet<>();
        for (PaintStroke stroke : data.chunk(event.getPos())) {
            if (sent.add(stroke.pos())) PacketDistributor.sendToPlayer(event.getPlayer(),
                    new PaintSyncPayload(event.getLevel().dimension().identifier(), stroke.pos(), true, data.block(stroke.pos())));
        }
    }

    @SubscribeEvent
    public static void breakBlock(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        PaintSavedData data = PaintSavedData.get(level);
        if (data.removeBlock(event.getPos())) syncBlock(level, data, event.getPos());
    }

    private static void syncBlock(ServerLevel level, PaintSavedData data, BlockPos pos) {
        PacketDistributor.sendToPlayersTrackingChunk(level, ChunkPos.containing(pos),
                new PaintSyncPayload(level.dimension().identifier(), pos, true, data.block(pos)));
    }

    private static final class RateLimit {
        private long tick;
        private int requests;
    }
}
