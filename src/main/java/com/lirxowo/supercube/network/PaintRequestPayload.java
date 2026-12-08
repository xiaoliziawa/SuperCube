package com.lirxowo.supercube.network;

import com.lirxowo.supercube.SuperCube;
import com.lirxowo.supercube.paint.PaintStroke;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PaintRequestPayload(int requestId, PaintStroke stroke, boolean erase) implements CustomPacketPayload {
    public static final Type<PaintRequestPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SuperCube.MODID, "paint_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaintRequestPayload> STREAM_CODEC = CustomPacketPayload.codec(
            PaintRequestPayload::write,
            buffer -> new PaintRequestPayload(buffer.readVarInt(), PaintStroke.read(buffer), buffer.readBoolean()));

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(requestId);
        stroke.write(buffer);
        buffer.writeBoolean(erase);
    }

    @Override
    public Type<PaintRequestPayload> type() {
        return TYPE;
    }
}
