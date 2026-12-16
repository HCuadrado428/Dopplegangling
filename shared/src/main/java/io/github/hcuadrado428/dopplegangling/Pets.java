package io.github.hcuadrado428.dopplegangling;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;

/** Los lobos y los gatos reconocen a quien se hace pasar por su dueño. */
final class Pets {
    private static final int CHECK_EVERY = 20;
    /** Avisan de media una vez cada tantas comprobaciones. */
    private static final int QUIET = 3;

    private Pets() {
    }

    static void tick(ServerPlayer impostor, Owner owner, int now) {
        double range = Config.get().petWarnDistance;
        if (now % CHECK_EVERY != 0 || range == 0 || impostor.isSpectator()) {
            return;
        }
        for (TamableAnimal pet : impostor.level().getEntitiesOfClass(TamableAnimal.class, impostor.getBoundingBox().inflate(range),
                pet -> (pet instanceof Wolf || pet instanceof Cat) && pet.isAlive() && pet.isTame() && owner.id().equals(pet.getOwnerUUID()))) {
            pet.getLookControl().setLookAt(impostor, 30, 30);
            if (pet.getRandom().nextInt(QUIET) == 0) {
                warn(pet, impostor);
            }
        }
    }

    private static void warn(TamableAnimal pet, ServerPlayer impostor) {
        if (pet instanceof Wolf) {
            pet.playSound(SoundEvents.WOLF_GROWL, 1, 1);
            Awards.grant(impostor, "good_boy");
        } else {
            pet.playSound(SoundEvents.CAT_HISS, 1, 1);
        }
    }
}
