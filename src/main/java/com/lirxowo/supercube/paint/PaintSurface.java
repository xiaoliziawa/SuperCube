package com.lirxowo.supercube.paint;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class PaintSurface {
    public static double depth(Vec3 point, Direction face) {
        return face.getAxis().choose(point.x, point.y, point.z);
    }

    public static double horizontal(Vec3 point, Direction face) {
        return face.getAxis() == Direction.Axis.X ? point.z : point.x;
    }

    public static double vertical(Vec3 point, Direction face) {
        return face.getAxis() == Direction.Axis.Y ? point.z : point.y;
    }

    public static Vec3 point(double horizontal, double vertical, double depth, Direction face) {
        return switch (face.getAxis()) {
            case X -> new Vec3(depth, vertical, horizontal);
            case Y -> new Vec3(horizontal, depth, vertical);
            case Z -> new Vec3(horizontal, vertical, depth);
        };
    }

    public static @Nullable AABB supportingBox(List<AABB> boxes, Direction face, Vec3 start, Vec3 end) {
        for (AABB box : boxes) {
            if (contains(start, face, box) && contains(end, face, box)) return box;
        }
        return null;
    }

    public static double plane(AABB box, Direction face) {
        return face.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? face.getAxis().choose(box.maxX, box.maxY, box.maxZ)
                : face.getAxis().choose(box.minX, box.minY, box.minZ);
    }

    public static double minHorizontal(AABB box, Direction face) {
        return face.getAxis() == Direction.Axis.X ? box.minZ : box.minX;
    }

    public static double maxHorizontal(AABB box, Direction face) {
        return face.getAxis() == Direction.Axis.X ? box.maxZ : box.maxX;
    }

    public static double minVertical(AABB box, Direction face) {
        return face.getAxis() == Direction.Axis.Y ? box.minZ : box.minY;
    }

    public static double maxVertical(AABB box, Direction face) {
        return face.getAxis() == Direction.Axis.Y ? box.maxZ : box.maxY;
    }

    public static boolean contains(Vec3 point, Direction face, AABB box) {
        double tolerance = PaintStroke.POINT_EPSILON * 2.0;
        return Math.abs(depth(point, face) - plane(box, face)) <= tolerance
                && horizontal(point, face) >= minHorizontal(box, face) - tolerance
                && horizontal(point, face) <= maxHorizontal(box, face) + tolerance
                && vertical(point, face) >= minVertical(box, face) - tolerance
                && vertical(point, face) <= maxVertical(box, face) + tolerance;
    }

    public static Vec3 inset(Vec3 point, Direction face, AABB box) {
        double inset = PaintStroke.POINT_EPSILON * 2.0;
        double horizontal = Math.clamp(horizontal(point, face), minHorizontal(box, face) + inset,
                Math.max(minHorizontal(box, face) + inset, maxHorizontal(box, face) - inset));
        double vertical = Math.clamp(vertical(point, face), minVertical(box, face) + inset,
                Math.max(minVertical(box, face) + inset, maxVertical(box, face) - inset));
        return point(quantize(horizontal), quantize(vertical), quantize(plane(box, face)), face);
    }

    public static double quantize(double value) {
        return Math.rint(value / PaintStroke.POINT_EPSILON) * PaintStroke.POINT_EPSILON;
    }
}
