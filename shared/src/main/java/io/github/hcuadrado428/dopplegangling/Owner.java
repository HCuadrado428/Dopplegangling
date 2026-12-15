package io.github.hcuadrado428.dopplegangling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** A quién pertenece un pelo: identidad y skin en el momento del corte. */
public record Owner(UUID id, String name, String texture, String signature) {
    private static final int MAX = 32767;

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putString("Name", name);
        tag.putString("Texture", texture);
        tag.putString("Signature", signature);
        return tag;
    }

    /** @return el dueño guardado, o {@code null} si los datos no valen */
    public static Owner load(CompoundTag tag) {
        if (!tag.hasUUID("Id") || tag.getString("Name").isEmpty()) {
            return null;
        }
        return new Owner(tag.getUUID("Id"), tag.getString("Name"), tag.getString("Texture"), tag.getString("Signature"));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUtf(name, 64);
        buf.writeUtf(texture, MAX);
        buf.writeUtf(signature, MAX);
    }

    public static Owner read(FriendlyByteBuf buf) {
        return new Owner(buf.readUUID(), buf.readUtf(64), buf.readUtf(MAX), buf.readUtf(MAX));
    }
}
