package io.github.hcuadrado428.dopplegangling.client;

import io.github.hcuadrado428.dopplegangling.Dopplegangling;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** Las gotas de piel que caen de un disfraz que se acaba, con los colores de la skin copiada. */
final class Dripping {
    /** Dónde están en la skin las partes de las que cae: el pecho, un brazo y una pierna. */
    private static final int[][] AREAS = {{20, 20, 8, 12}, {44, 20, 3, 12}, {4, 20, 4, 12}};

    private Dripping() {
    }

    static void tick(Minecraft client) {
        if (client.level == null || client.isPaused()) {
            return;
        }
        for (UUID id : ClientDisguises.players()) {
            float progress = ClientDisguises.ending(id);
            Player player = progress == 0 ? null : client.level.getPlayerByUUID(id);
            if (player != null && !player.isInvisible() && player.getRandom().nextFloat() < 0.1f + 0.6f * progress) {
                drop(client, player, ClientDisguises.owner(id));
            }
        }
    }

    private static void drop(Minecraft client, Player player, Owner owner) {
        int[] skin = SkinPixels.get(ClientCompat.skinTexture(owner));
        if (skin == null) {
            return;
        }
        RandomSource random = player.getRandom();
        int[] area = AREAS[random.nextInt(AREAS.length)];
        int color = skin[(area[1] + random.nextInt(area[3])) * 64 + area[0] + random.nextInt(area[2])];
        // El pelo usa una textura lisa, así que sirve para gotas de cualquier color.
        Particle drop = client.particleEngine.createParticle(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Dopplegangling.HAIR)),
                player.getRandomX(0.45), player.getY() + 0.2 + random.nextFloat() * 1.1, player.getRandomZ(0.45), 0, -0.05, 0);
        if (drop != null) {
            drop.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        }
    }
}
