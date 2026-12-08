package com.lirxowo.supercube.client.paint;

import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.paint.PaintSurface;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

public final class PaintStrokeBuilder {
    private static final int MAX_SURFACE_SEGMENTS = 256;
    private static final double MIN_POINT_DISTANCE_SQUARED = 1.0 / (128.0 * 128.0);
    private final Consumer<PaintStroke> submit;
    private final List<Vec3> points = new ArrayList<>(PaintStroke.MAX_POINTS);
    private @Nullable PaintTarget previousTarget;
    private @Nullable PaintMesh preview;
    private BlockPos pos = BlockPos.ZERO;
    private BlockState support;
    private Direction face = Direction.UP;
    private AABB box;
    private float width;
    private float offset;
    private double pathDistance;
    private boolean dirty;

    public PaintStrokeBuilder(Consumer<PaintStroke> submit) {
        this.submit = submit;
    }

    public void begin(float width) {
        finish();
        this.width = width;
        pathDistance = 0.0;
    }

    public void append(PaintTarget target, ClientLevel level, Vec3 eye) {
        if (previousTarget == null) {
            appendSegment(target.pos(), target.support(), target.face(), target.box(), target.point(), target.point(), pathDistance);
            previousTarget = target;
            return;
        }
        Vec3 start = previousTarget.worldPoint();
        Vec3 end = target.worldPoint();
        double length = start.distanceTo(end);
        if (length * length < MIN_POINT_DISTANCE_SQUARED && target.pos().equals(previousTarget.pos())
                && target.face() == previousTarget.face()) return;
        boolean coplanar = previousTarget.face() == target.face()
                && normalCell(previousTarget.pos(), target.face()) == normalCell(target.pos(), target.face())
                && Math.abs(PaintSurface.depth(start, target.face()) - PaintSurface.depth(end, target.face()))
                <= PaintStroke.POINT_EPSILON * 2.0;
        if (coplanar) {
            appendAcrossBlocks(level, eye, start, end, target, length);
        } else {
            commit();
        }
        pathDistance += length;
        if (points.isEmpty() || !pos.equals(target.pos()) || face != target.face() || support != target.support()) {
            appendSegment(target.pos(), target.support(), target.face(), target.box(), target.point(), target.point(), pathDistance);
        }
        previousTarget = target;
    }

    private void appendAcrossBlocks(ClientLevel level, Vec3 eye, Vec3 start, Vec3 end, PaintTarget target, double length) {
        Direction face = target.face();
        double startH = PaintSurface.horizontal(start, face);
        double startV = PaintSurface.vertical(start, face);
        double deltaH = PaintSurface.horizontal(end, face) - startH;
        double deltaV = PaintSurface.vertical(end, face) - startV;
        int horizontal = Mth.floor(startH);
        int vertical = Mth.floor(startV);
        int stepH = deltaH > 0.0 ? 1 : deltaH < 0.0 ? -1 : 0;
        int stepV = deltaV > 0.0 ? 1 : deltaV < 0.0 ? -1 : 0;
        if (stepH < 0 && startH == horizontal) horizontal--;
        if (stepV < 0 && startV == vertical) vertical--;
        double boundaryH = stepH == 0 ? Double.POSITIVE_INFINITY : (horizontal + (stepH > 0 ? 1 : 0) - startH) / deltaH;
        double boundaryV = stepV == 0 ? Double.POSITIVE_INFINITY : (vertical + (stepV > 0 ? 1 : 0) - startV) / deltaV;
        double intervalH = stepH == 0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(deltaH);
        double intervalV = stepV == 0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(deltaV);
        int normal = normalCell(target.pos(), face);
        double fraction = 0.0;
        for (int segment = 0; segment < MAX_SURFACE_SEGMENTS && fraction < 1.0; segment++) {
            double next = Math.min(1.0, Math.min(boundaryH, boundaryV));
            if (next > fraction) appendSurfaceSpan(level, eye, start, end, face,
                    surfaceBlock(horizontal, vertical, normal, face), fraction, next, length);
            if (next >= 1.0) break;
            if (boundaryH <= next) {
                horizontal += stepH;
                boundaryH += intervalH;
            }
            if (boundaryV <= next) {
                vertical += stepV;
                boundaryV += intervalV;
            }
            fraction = next;
        }
    }

    private void appendSurfaceSpan(ClientLevel level, Vec3 eye, Vec3 start, Vec3 end, Direction face, BlockPos blockPos,
                                    double fraction, double next, double length) {
        if (!level.hasChunkAt(blockPos)) {
            commit();
            return;
        }
        BlockState state = level.getBlockState(blockPos);
        Vec3 origin = Vec3.atLowerCornerOf(blockPos);
        Vec3 localStart = start.lerp(end, fraction).subtract(origin);
        Vec3 localEnd = start.lerp(end, next).subtract(origin);
        List<AABB> boxes = state.getShape(level, blockPos).toAabbs();
        AABB supportBox = PaintSurface.supportingBox(boxes, face, localStart, localEnd);
        if (supportBox == null) {
            commit();
            return;
        }
        Vec3 surfaceStart = PaintSurface.inset(localStart, face, supportBox);
        Vec3 surfaceEnd = PaintSurface.inset(localEnd, face, supportBox);
        if (visible(level, eye, blockPos, face, origin.add(surfaceStart.lerp(surfaceEnd, 0.5)))) {
            appendSegment(blockPos, state, face, supportBox, surfaceStart, surfaceEnd, pathDistance + length * fraction);
        } else {
            commit();
        }
    }

    private void appendSegment(BlockPos pos, BlockState support, Direction face, AABB box,
                                Vec3 start, Vec3 end, double distance) {
        if (!points.isEmpty() && (!this.pos.equals(pos) || this.support != support || this.face != face || !this.box.equals(box)
                || points.getLast().distanceToSqr(start) > MIN_POINT_DISTANCE_SQUARED)) commit();
        if (points.isEmpty()) {
            this.pos = pos.immutable();
            this.support = support;
            this.face = face;
            this.box = box;
            offset = (float) (distance % PaintStroke.MAX_OFFSET);
            points.add(start);
            dirty = true;
        }
        if (points.getLast().distanceToSqr(end) <= PaintStroke.POINT_EPSILON * PaintStroke.POINT_EPSILON) return;
        if (points.size() == PaintStroke.MAX_POINTS) {
            Vec3 last = points.getLast();
            commit();
            offset = (float) (distance % PaintStroke.MAX_OFFSET);
            points.add(last);
        }
        points.add(end);
        dirty = true;
    }

    private static boolean visible(ClientLevel level, Vec3 eye, BlockPos pos, Direction face, Vec3 point) {
        Vec3 direction = point.subtract(eye).normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, point.add(direction.scale(0.01)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos) && hit.getDirection() == face
                && hit.getLocation().distanceToSqr(point) < 0.0001;
    }

    private static int normalCell(BlockPos pos, Direction face) {
        return face.getAxis().choose(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos surfaceBlock(int horizontal, int vertical, int normal, Direction face) {
        return switch (face.getAxis()) {
            case X -> new BlockPos(normal, vertical, horizontal);
            case Y -> new BlockPos(horizontal, normal, vertical);
            case Z -> new BlockPos(horizontal, vertical, normal);
        };
    }

    public void commit() {
        if (points.isEmpty()) return;
        submit.accept(new PaintStroke(pos, support, face, width, offset, points));
        points.clear();
        preview = null;
        dirty = false;
    }

    public void finish() {
        commit();
        previousTarget = null;
    }

    public void discard() {
        points.clear();
        previousTarget = null;
        preview = null;
        dirty = false;
    }

    public @Nullable PaintMesh preview(ClientLevel level) {
        if (dirty && !points.isEmpty()) {
            preview = PaintMesh.create(new PaintStroke(pos, support, face, width, offset, points), level, 0);
            dirty = false;
        }
        if (preview != null) preview = preview.refresh(level);
        return preview;
    }
}
