package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Completa los objetos que no guardan la skin de su dueño, como los creados con /give. */
public final class ClientOwners {
    private ClientOwners() {
    }

    /** @return el mismo dueño, con su skin actual si no tenía ninguna y está conectado */
    public static Owner withSkin(Owner owner) {
        if (!owner.texture().isEmpty()) {
            return owner;
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(owner.id());
        return info == null ? owner : Compat.ownerOf(info.getProfile());
    }
}
