package com.lirxowo.supercube.network;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.paint.PaintStroke;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PaintSyncPayload(Identifier dimension, BlockPos pos, boolean replace, List<PaintStroke> strokes) implements CustomPacketPayload {
    public static final Type<PaintSyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SuperCube.MODID, "paint_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaintSyncPayload> STREAM_CODEC = CustomPacketPayload.codec(
            PaintSyncPayload::write, PaintSyncPayload::read);

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeIdentifier(dimension);
        buffer.writeBlockPos(pos);
        buffer.writeBoolean(replace);
        buffer.writeVarInt(strokes.size());
        for (PaintStroke stroke : strokes) stroke.write(buffer);
    }

    private static PaintSyncPayload read(RegistryFriendlyByteBuf buffer) {
        Identifier dimension = buffer.readIdentifier();
        BlockPos pos = buffer.readBlockPos();
        boolean replace = buffer.readBoolean();
        int count = buffer.readVarInt();
        if (count < 0 || count > PaintStroke.MAX_STROKES_PER_BLOCK) throw new IllegalArgumentException("Invalid paint stroke count");
        List<PaintStroke> strokes = new ArrayList<>(count);
        for (int index = 0; index < count; index++) strokes.add(PaintStroke.read(buffer));
        return new PaintSyncPayload(dimension, pos, replace, List.copyOf(strokes));
    }

    @Override
    public Type<PaintSyncPayload> type() {
        return TYPE;
    }
}
