package com.lirxowo.supercube.client.paint;

import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.paint.PaintSurface;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PaintMesh {
    public static final int VERTEX_STRIDE = 7;
    private static final double SURFACE_OFFSET = 1.0 / 1024.0;
    private final PaintStroke stroke;
    private final float[] vertices;
    private final AABB bounds;
    private final int tint;
    private final PaintSurfaceSnapshot surfaces;
    private final int surfaceRevision;

    private PaintMesh(PaintStroke stroke, float[] vertices, int tint, PaintSurfaceSnapshot surfaces) {
        this.stroke = stroke;
        this.vertices = vertices;
        this.tint = tint;
        this.surfaces = surfaces;
        surfaceRevision = surfaces.revision();
        bounds = new AABB(stroke.pos()).inflate(PaintStroke.MAX_WIDTH / Math.sqrt(2.0) + SURFACE_OFFSET);
    }

    public static PaintMesh create(PaintStroke stroke, ClientLevel level, int tint) {
        return create(stroke, PaintClient.surfaces(level, stroke.pos(), stroke.face()), tint);
    }

    private static PaintMesh create(PaintStroke stroke, PaintSurfaceSnapshot surfaces, int tint) {
        FloatArrayList vertices = new FloatArrayList();
        double[] original = new double[8];
        double[] polygon = new double[32];
        double[] scratch = new double[32];
        List<AABB> supportBoxes = surfaces.supportBoxes();
        Vec3 firstPoint = stroke.points().getFirst();
        AABB firstBox = PaintSurface.supportingBox(supportBoxes, stroke.face(), firstPoint, firstPoint);
        List<AABB> paintSurfaces = firstBox == null ? List.of()
                : surfaces.surfaces(stroke.face(), PaintSurface.plane(firstBox, stroke.face()));
        float offset = stroke.offset();
        int segments = Math.max(1, stroke.points().size() - 1);
        for (int index = 0; index < segments; index++) {
            Vec3 start = stroke.points().get(index);
            Vec3 end = stroke.points().get(Math.min(index + 1, stroke.points().size() - 1));
            AABB box = PaintSurface.supportingBox(supportBoxes, stroke.face(), start, end);
            double length = start.distanceTo(end);
            if (box != null) {
                addSegment(vertices, original, polygon, scratch, stroke.face(), paintSurfaces,
                        box, start, end, stroke.width(), offset);
            }
            offset += (float) length;
        }
        return new PaintMesh(stroke, vertices.toFloatArray(), tint, surfaces);
    }

    private static void addSegment(FloatArrayList vertices, double[] original, double[] polygon, double[] scratch, Direction face,
                                   List<AABB> surfaces, AABB support, Vec3 start, Vec3 end, float width, float offset) {
        double startH = PaintSurface.horizontal(start, face);
        double startV = PaintSurface.vertical(start, face);
        double deltaH = PaintSurface.horizontal(end, face) - startH;
        double deltaV = PaintSurface.vertical(end, face) - startV;
        double length = Math.hypot(deltaH, deltaV);
        double tangentH = length > PaintStroke.POINT_EPSILON ? deltaH / length : 1.0;
        double tangentV = length > PaintStroke.POINT_EPSILON ? deltaV / length : 0.0;
        double radius = width * 0.5;
        double minH = Double.POSITIVE_INFINITY;
        double maxH = Double.NEGATIVE_INFINITY;
        double minV = Double.POSITIVE_INFINITY;
        double maxV = Double.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 4; corner++) {
            double along = corner == 1 || corner == 2 ? length + radius : -radius;
            double across = corner < 2 ? -radius : radius;
            double horizontal = startH + tangentH * along - tangentV * across;
            double vertical = startV + tangentV * along + tangentH * across;
            original[corner * 2] = horizontal;
            original[corner * 2 + 1] = vertical;
            minH = Math.min(minH, horizontal);
            maxH = Math.max(maxH, horizontal);
            minV = Math.min(minV, vertical);
            maxV = Math.max(maxV, vertical);
        }
        double depth = PaintSurface.plane(support, face) + SURFACE_OFFSET * face.getAxisDirection().getStep();
        for (AABB box : surfaces) {
            if (maxH <= PaintSurface.minHorizontal(box, face) || minH >= PaintSurface.maxHorizontal(box, face)
                    || maxV <= PaintSurface.minVertical(box, face) || minV >= PaintSurface.maxVertical(box, face)) continue;
            System.arraycopy(original, 0, polygon, 0, original.length);
            int count = 4;
            for (int edge = 0; edge < 4 && count >= 3; edge++) {
                int axis = edge / 2;
                boolean minimum = (edge & 1) == 0;
                double boundary = axis == 0
                        ? minimum ? PaintSurface.minHorizontal(box, face) : PaintSurface.maxHorizontal(box, face)
                        : minimum ? PaintSurface.minVertical(box, face) : PaintSurface.maxVertical(box, face);
                count = clip(polygon, count, scratch, axis, boundary, minimum);
                double[] swap = polygon;
                polygon = scratch;
                scratch = swap;
            }
            for (int triangle = 1; triangle < count - 1; triangle++) {
                addVertex(vertices, polygon, 0, face, depth, startH, startV, tangentH, tangentV, length, offset);
                addVertex(vertices, polygon, triangle, face, depth, startH, startV, tangentH, tangentV, length, offset);
                addVertex(vertices, polygon, triangle + 1, face, depth, startH, startV, tangentH, tangentV, length, offset);
            }
        }
    }

    public PaintMesh refresh(ClientLevel level) {
        surfaces.refresh(level);
        return surfaceRevision == surfaces.revision() ? this : create(stroke, surfaces, tint);
    }

    private static int clip(double[] polygon, int count, double[] output, int axis, double boundary, boolean minimum) {
        int result = 0;
        int previous = count - 1;
        boolean previousInside = minimum ? polygon[previous * 2 + axis] >= boundary : polygon[previous * 2 + axis] <= boundary;
        for (int current = 0; current < count; current++) {
            boolean inside = minimum ? polygon[current * 2 + axis] >= boundary : polygon[current * 2 + axis] <= boundary;
            if (inside != previousInside) {
                double fraction = (boundary - polygon[previous * 2 + axis])
                        / (polygon[current * 2 + axis] - polygon[previous * 2 + axis]);
                output[result * 2] = polygon[previous * 2] + (polygon[current * 2] - polygon[previous * 2]) * fraction;
                output[result * 2 + 1] = polygon[previous * 2 + 1] + (polygon[current * 2 + 1] - polygon[previous * 2 + 1]) * fraction;
                result++;
            }
            if (inside) {
                output[result * 2] = polygon[current * 2];
                output[result * 2 + 1] = polygon[current * 2 + 1];
                result++;
            }
            previous = current;
            previousInside = inside;
        }
        return result;
    }

    private static void addVertex(FloatArrayList vertices, double[] polygon, int index, Direction face, double depth,
                                  double startH, double startV, double tangentH, double tangentV, double length, float offset) {
        double horizontal = polygon[index * 2];
        double vertical = polygon[index * 2 + 1];
        switch (face.getAxis()) {
            case X -> {
                vertices.add((float) depth);
                vertices.add((float) vertical);
                vertices.add((float) horizontal);
            }
            case Y -> {
                vertices.add((float) horizontal);
                vertices.add((float) depth);
                vertices.add((float) vertical);
            }
            case Z -> {
                vertices.add((float) horizontal);
                vertices.add((float) vertical);
                vertices.add((float) depth);
            }
        }
        double deltaH = horizontal - startH;
        double deltaV = vertical - startV;
        vertices.add((float) (deltaH * tangentH + deltaV * tangentV));
        vertices.add((float) (-deltaH * tangentV + deltaV * tangentH));
        vertices.add((float) length);
        vertices.add(offset);
    }

    public PaintStroke stroke() {
        return stroke;
    }

    public float[] vertices() {
        return vertices;
    }

    public AABB bounds() {
        return bounds;
    }

    public int tint() {
        return tint;
    }
}
