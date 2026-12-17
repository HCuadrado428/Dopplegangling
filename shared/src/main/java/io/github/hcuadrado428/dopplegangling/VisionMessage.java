package io.github.hcuadrado428.dopplegangling;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Alguien que solo ve un jugador.
 *
 * @param kind {@link #FAR}, {@link #BEHIND} o {@link #DEATH}
 * @param x    dónde están sus pies. En {@link #BEHIND} lo decide el cliente
 */
public record VisionMessage(int kind, Owner owner, double x, double y, double z) {
    /** A lo lejos. */
    public static final int FAR = 0;
    /** Detrás del jugador, la próxima vez que se ponga en tercera persona. */
    public static final int BEHIND = 1;
    /** Junto a quien acaba de morir, hasta que reaparezca. */
    public static final int DEATH = 2;

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        owner.write(buf);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
    }

    public static VisionMessage read(FriendlyByteBuf buf) {
        return new VisionMessage(buf.readVarInt(), Owner.read(buf), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
