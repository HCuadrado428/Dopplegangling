package io.github.hcuadrado428.dopplegangling;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ajustes del servidor, en config/dopplegangling.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance = new Config();

    public boolean hairCutting = true;
    public int hairCooldownSeconds = 300;
    public double backAngleDegrees = 120;
    public int potionSeconds = 180;
    public int longPotionSeconds = 480;
    public double flickerDistance = 16;
    public double warpDistance = 8;
    public double monsterDistance = 4;
    public float monsterDamageMultiplier = 1.5f;
    public int shedSkinSeconds = 120;
    /** Probabilidad de 0 a 1 de que al cepillar una muda salga un pelo. */
    public double brushHairChance = 0.5;
    public int maskEncounters = 10;
    public double maskEncounterDistance = 8;
    public double maskResetDistance = 16;
    public int maskExposedSeconds = 5;
    public double hidingMaskStepDistance = 4;
    public double hidingMaskMobSight = 0.5;
    public boolean maskTearing = true;
    public double petWarnDistance = 8;
    /** Cada cuántos minutos de noche o bajo tierra aparece el doble, de media. Baja con cada poción bebida. */
    public double doubleMinutes = 30;
    public double strangeSkinMinutes = 45;
    /** Probabilidad de 0 a 1 de que una muda ajena con la skin del jugador tenga su diario al lado. */
    public double diaryChance = 0.35;
    public double extraStepMinutes = 12;
    public double behindMinutes = 25;
    public double joinMessageMinutes = 120;
    /** Probabilidad de 0 a 1 de encontrarse una puerta abierta al volver. */
    public double openDoorChance = 0.1;
    public double deathDoubleChance = 0.35;
    public boolean changeChatName = true;
    public boolean changeTabList = true;

    public static Config get() {
        return instance;
    }

    static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(Dopplegangling.ID + ".json");
        try {
            if (Files.exists(file)) {
                Config read = GSON.fromJson(Files.readString(file), Config.class);
                instance = read == null ? new Config() : read;
            }
            instance.fix();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(instance));
        } catch (IOException | RuntimeException e) {
            // Un archivo mal escrito no debe impedir que arranque el servidor, ni perderse.
            instance = new Config();
            Dopplegangling.LOG.error("No se pudo leer {}. Se usan los valores por defecto.", file, e);
        }
    }

    private void fix() {
        hairCooldownSeconds = Math.max(0, hairCooldownSeconds);
        backAngleDegrees = Math.min(360, Math.max(1, backAngleDegrees));
        potionSeconds = Math.max(1, potionSeconds);
        longPotionSeconds = Math.max(1, longPotionSeconds);
        monsterDamageMultiplier = Math.max(0, monsterDamageMultiplier);
        shedSkinSeconds = Math.max(0, shedSkinSeconds);
        maskEncounters = Math.max(1, maskEncounters);
        maskEncounterDistance = Math.max(0, maskEncounterDistance);
        maskResetDistance = Math.max(maskEncounterDistance, maskResetDistance);
        maskExposedSeconds = Math.max(0, maskExposedSeconds);
        hidingMaskStepDistance = Math.max(0, hidingMaskStepDistance);
        brushHairChance = Math.min(1, Math.max(0, brushHairChance));
        hidingMaskMobSight = Math.min(1, Math.max(0, hidingMaskMobSight));
        doubleMinutes = Math.max(0, doubleMinutes);
        strangeSkinMinutes = Math.max(0, strangeSkinMinutes);
        petWarnDistance = Math.max(0, petWarnDistance);
        monsterDistance = Math.max(0, monsterDistance);
        warpDistance = Math.max(monsterDistance + 0.1, warpDistance);
        flickerDistance = Math.max(warpDistance + 0.1, flickerDistance);
    }
}
