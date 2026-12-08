package com.lirxowo.supercube.client.paint;

import com.lirxowo.supercube.paint.PaintStroke;
import com.lirxowo.supercube.paint.PaintSurface;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public record PaintTarget(BlockPos pos, BlockState support, Direction face, Vec3 point, AABB box) {
    public static @Nullable PaintTarget fromHit(ClientLevel level, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        BlockState support = level.getBlockState(pos);
        Vec3 point = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        List<AABB> boxes = support.getShape(level, pos).toAabbs();
        AABB box = PaintSurface.supportingBox(boxes, hit.getDirection(), point, point);
        return box == null ? null : new PaintTarget(pos, support, hit.getDirection(), PaintSurface.inset(point, hit.getDirection(), box), box);
    }

    public Vec3 worldPoint() {
        return point.add(pos.getX(), pos.getY(), pos.getZ());
    }

    public PaintStroke dot(float width) {
        return new PaintStroke(pos, support, face, width, 0.0F, List.of(point));
    }
}
