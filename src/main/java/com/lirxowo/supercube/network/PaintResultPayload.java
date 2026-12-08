package com.lirxowo.supercube.network;

import com.lirxowo.supercube.SuperCube;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record PaintResultPayload(int requestId, boolean accepted) implements CustomPacketPayload {
    public static final Type<PaintResultPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(SuperCube.MODID, "paint_result"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaintResultPayload> STREAM_CODEC = CustomPacketPayload.codec(
            PaintResultPayload::write, buffer -> new PaintResultPayload(buffer.readVarInt(), buffer.readBoolean()));

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(requestId);
        buffer.writeBoolean(accepted);
    }

    @Override
    public Type<PaintResultPayload> type() {
        return TYPE;
    }
}
