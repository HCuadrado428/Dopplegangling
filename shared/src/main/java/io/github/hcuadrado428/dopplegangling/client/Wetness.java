package io.github.hcuadrado428.dopplegangling.client;

import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Cuánto se ha mojado cada enmascarado. Cada cliente lo calcula al dibujarlo, porque solo es un efecto visual. */
final class Wetness {
    static final int DRY = 0, DAMP = 1, SOAKED = 2;
    private static final int DAMP_TICKS = 100, SOAKED_TICKS = 300;
    /** Tarda en secarse el doble que en empaparse. */
    private static final float DRYING = 0.5f;
    private static final Map<LivingEntity, Wetness> ENTITIES = new WeakHashMap<>();

    private int lastTick;
    private float ticks;
    private int stage;

    Wetness(int now) {
        lastTick = now;
    }

    static int stage(LivingEntity entity) {
        return ENTITIES.computeIfAbsent(entity, key -> new Wetness(key.tickCount)).update(entity.tickCount, entity.isInWaterOrRain());
    }

    int update(int now, boolean wet) {
        int passed = Math.max(0, now - lastTick);
        lastTick = now;
        ticks = wet ? Math.min(SOAKED_TICKS, ticks + passed) : Math.max(0, ticks - passed * DRYING);
        // Mojándose cambia a los 5 y a los 15 segundos; secándose, a los 20 y a los 30.
        int soaked = wet || stage < SOAKED ? SOAKED_TICKS : DAMP_TICKS;
        int damp = wet || stage < DAMP ? DAMP_TICKS : 1;
        stage = ticks >= soaked ? SOAKED : ticks >= damp ? DAMP : DRY;
        return stage;
    }
}
