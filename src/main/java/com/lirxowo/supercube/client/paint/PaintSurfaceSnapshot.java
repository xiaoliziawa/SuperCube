package com.lirxowo.supercube.client.paint;

import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.paint.PaintSurface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class PaintSurfaceSnapshot {
    private static final int NEIGHBOR_RADIUS = 1;
    private static final int DIAMETER = NEIGHBOR_RADIUS * 2 + 1;
    private static final int CENTER_INDEX = NEIGHBOR_RADIUS * DIAMETER + NEIGHBOR_RADIUS;
    private final BlockPos pos;
    private final BlockPos[] positions = new BlockPos[DIAMETER * DIAMETER];
    private final BlockState[] states = new BlockState[positions.length];
    private final List<List<AABB>> boxes = new ArrayList<>(Collections.nCopies(positions.length, List.of()));
    private final Map<SurfacePlane, List<AABB>> surfaces = new HashMap<>();
    private long checkedTick = Long.MIN_VALUE;
    private int revision;

    public PaintSurfaceSnapshot(BlockPos pos, Direction.Axis axis) {
        this.pos = pos.immutable();
        int index = 0;
        for (int vertical = -NEIGHBOR_RADIUS; vertical <= NEIGHBOR_RADIUS; vertical++) {
            for (int horizontal = -NEIGHBOR_RADIUS; horizontal <= NEIGHBOR_RADIUS; horizontal++) {
                positions[index++] = switch (axis) {
                    case X -> pos.offset(0, vertical, horizontal);
                    case Y -> pos.offset(horizontal, 0, vertical);
                    case Z -> pos.offset(horizontal, vertical, 0);
                };
            }
        }
    }

    public void refresh(ClientLevel level) {
        long tick = level.getGameTime();
        if (checkedTick == tick) return;
        checkedTick = tick;
        boolean changed = false;
        for (int index = 0; index < positions.length; index++) {
            BlockPos neighbor = positions[index];
            BlockState state = level.hasChunkAt(neighbor) ? level.getBlockState(neighbor) : null;
            if (states[index] == state) continue;
            states[index] = state;
            List<AABB> shape = state == null ? List.of() : state.getShape(level, neighbor).toAabbs();
            if (index != CENTER_INDEX && !shape.isEmpty()) {
                List<AABB> translated = new ArrayList<>(shape.size());
                int x = neighbor.getX() - pos.getX();
                int y = neighbor.getY() - pos.getY();
                int z = neighbor.getZ() - pos.getZ();
                for (AABB box : shape) translated.add(box.move(x, y, z));
                shape = translated;
            }
            boxes.set(index, shape);
            changed = true;
        }
        if (changed) {
            revision++;
            surfaces.clear();
        }
    }

    public List<AABB> supportBoxes() {
        return boxes.get(CENTER_INDEX);
    }

    public List<AABB> surfaces(Direction face, double plane) {
        SurfacePlane key = new SurfacePlane(face, plane);
        List<AABB> cached = surfaces.get(key);
        if (cached != null) return cached;
        List<AABB> result = new ArrayList<>();
        for (List<AABB> shape : boxes) {
            for (AABB box : shape) {
                if (Math.abs(PaintSurface.plane(box, face) - plane) <= PaintStroke.POINT_EPSILON * 2.0) result.add(box);
            }
        }
        cached = List.copyOf(result);
        surfaces.put(key, cached);
        return cached;
    }

    public int revision() {
        return revision;
    }

    private record SurfacePlane(Direction face, double depth) {}
}
