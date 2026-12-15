package io.github.hcuadrado428.dopplegangling.compat;

import io.github.hcuadrado428.dopplegangling.SyncMessage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncPayload(SyncMessage message) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(Compat.id("sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.message.write(buf), buf -> new SyncPayload(SyncMessage.read(buf)));

    @Override
    public Type<SyncPayload> type() {
        return TYPE;
    }
}
