package io.github.hcuadrado428.dopplegangling.compat;

import io.github.hcuadrado428.dopplegangling.VisionMessage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record VisionPayload(VisionMessage message) implements CustomPacketPayload {
    public static final Type<VisionPayload> TYPE = new Type<>(Compat.id("vision"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VisionPayload> CODEC = StreamCodec.of(
            (buf, payload) -> payload.message.write(buf), buf -> new VisionPayload(VisionMessage.read(buf)));

    @Override
    public Type<VisionPayload> type() {
        return TYPE;
    }
}
