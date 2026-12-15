package io.github.hcuadrado428.dopplegangling;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/**
 * Lo que el servidor cuenta a los clientes sobre un jugador.
 *
 * @param owner      la identidad que imita; {@code null} si solo cambia la distorsión o termina el disfraz
 * @param model      su modelo de Customizable Player Models, o {@code null}
 * @param distortion de 0 a 3, o {@link #END} si el disfraz ha terminado
 */
public record SyncMessage(UUID player, Owner owner, byte[] model, boolean tab, float distortion) {
    public static final float END = -1;

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeBoolean(owner != null);
        if (owner != null) {
            owner.write(buf);
        }
        buf.writeBoolean(model != null);
        if (model != null) {
            buf.writeByteArray(model);
        }
        buf.writeBoolean(tab);
        buf.writeFloat(distortion);
    }

    public static SyncMessage read(FriendlyByteBuf buf) {
        return new SyncMessage(buf.readUUID(), buf.readBoolean() ? Owner.read(buf) : null,
                buf.readBoolean() ? buf.readByteArray(ModelStore.MAX_BYTES) : null, buf.readBoolean(), buf.readFloat());
    }
}
