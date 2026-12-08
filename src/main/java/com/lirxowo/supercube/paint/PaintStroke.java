package com.lirxowo.supercube.paint;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public record PaintStroke(BlockPos pos, BlockState support, Direction face, float width, float offset, List<Vec3> points) {
    public static final int MAX_POINTS = 64;
    public static final int MAX_STROKES_PER_BLOCK = 128;
    public static final float MIN_WIDTH = 0.04F;
    public static final float MAX_WIDTH = 0.48F;
    public static final float DEFAULT_WIDTH = 0.16F;
    public static final float MAX_OFFSET = 10000.0F;
    public static final double POINT_EPSILON = 1.0 / 4096.0;
    public static final Codec<PaintStroke> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(PaintStroke::pos),
            BlockState.CODEC.fieldOf("support").forGetter(PaintStroke::support),
            Direction.CODEC.fieldOf("face").forGetter(PaintStroke::face),
            Codec.floatRange(MIN_WIDTH, MAX_WIDTH).fieldOf("width").forGetter(PaintStroke::width),
            Codec.floatRange(0.0F, MAX_OFFSET).fieldOf("offset").forGetter(PaintStroke::offset),
            Vec3.CODEC.listOf(1, MAX_POINTS).fieldOf("points").forGetter(PaintStroke::points)
    ).apply(instance, PaintStroke::new));

    public PaintStroke {
        pos = pos.immutable();
        points = List.copyOf(points);
        if (!Float.isFinite(width) || width < MIN_WIDTH || width > MAX_WIDTH
                || !Float.isFinite(offset) || offset < 0.0F || offset > MAX_OFFSET
                || points.isEmpty() || points.size() > MAX_POINTS) {
            throw new IllegalArgumentException("Invalid paint stroke");
        }
        for (Vec3 point : points) {
            if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)
                    || point.x < -POINT_EPSILON || point.y < -POINT_EPSILON || point.z < -POINT_EPSILON
                    || point.x > 1.0 + POINT_EPSILON || point.y > 1.0 + POINT_EPSILON || point.z > 1.0 + POINT_EPSILON) {
                throw new IllegalArgumentException("Invalid paint point");
            }
        }
    }

    public void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(Block.getId(support));
        buffer.writeEnum(face);
        buffer.writeFloat(width);
        buffer.writeFloat(offset);
        buffer.writeVarInt(points.size());
        for (Vec3 point : points) {
            buffer.writeShort((int) Math.round(point.x / POINT_EPSILON));
            buffer.writeShort((int) Math.round(point.y / POINT_EPSILON));
            buffer.writeShort((int) Math.round(point.z / POINT_EPSILON));
        }
    }

    public static PaintStroke read(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        BlockState support = Block.stateById(buffer.readVarInt());
        Direction face = buffer.readEnum(Direction.class);
        float width = buffer.readFloat();
        float offset = buffer.readFloat();
        int count = buffer.readVarInt();
        if (count < 1 || count > MAX_POINTS) throw new IllegalArgumentException("Invalid paint point count");
        List<Vec3> points = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            points.add(new Vec3(buffer.readShort() * POINT_EPSILON, buffer.readShort() * POINT_EPSILON,
                    buffer.readShort() * POINT_EPSILON));
        }
        return new PaintStroke(pos, support, face, width, offset, points);
    }
}
