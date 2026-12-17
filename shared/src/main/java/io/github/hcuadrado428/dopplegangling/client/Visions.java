package io.github.hcuadrado428.dopplegangling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.hcuadrado428.dopplegangling.Owner;
import io.github.hcuadrado428.dopplegangling.VisionMessage;
import io.github.hcuadrado428.dopplegangling.compat.ClientCompat;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Alguien quieto a lo lejos que te mira. No es una entidad: solo se dibuja, así que no se le puede pegar ni sale en los
 * minimapas. Desaparece al acercarse o al dejar de mirarlo. También puede salir detrás del jugador en tercera persona, o a
 * su lado al morir.
 */
public final class Visions {
    private static final float EYES = 1.62f;
    /** Coseno del ángulo hasta el que cuenta como verlo. */
    private static final double VIEW = 0.6;
    private static final int STEPS = 3, STEP_TICKS = 7;
    private static final int PATIENCE = 600, TILT = 70, SMILE = 170, STARE = 240;
    /** En la oscuridad total se le distingue un poco. */
    private static final int MIN_LIGHT = 4;

    private static final double BEHIND = 1.3;

    private static Vision current;
    /** Quién saldrá detrás la próxima vez que el jugador se ponga en tercera persona, o {@code null}. */
    private static Owner waiting;
    private static boolean wasFirstPerson = true;

    /** Lo que le pasa en cada tick. No depende del juego, salvo por las posiciones. */
    static final class Vision {
        final int kind;
        final Owner owner;
        final Vec3 feet;
        final double start;
        private final ClientLevel level;
        private PlayerModel<AbstractClientPlayer> model;
        private boolean slim;
        int age, seen, away;

        Vision(int kind, Owner owner, Vec3 feet, double start, ClientLevel level) {
            this.kind = kind;
            this.owner = owner;
            this.feet = feet;
            this.start = start;
            this.level = level;
        }

        /** @return si sigue ahí */
        boolean tick(double distance, boolean visible) {
            age++;
            if (visible) {
                seen++;
                away = 0;
            } else {
                away++;
            }
            boolean noticed = seen > 5;
            return distance > Math.max(6, start * 0.6) && distance < 80 && seen < STARE && (noticed ? away < 4 : age < PATIENCE);
        }

        /** Detrás en tercera persona: hasta que se vuelve a la primera, se aleja el jugador o pasan ocho segundos. */
        boolean tickBehind(double distance, boolean firstPerson) {
            return !firstPerson && distance < 4 && ++age < 160;
        }

        /** Junto al muerto, hasta que reaparece. El aviso puede llegar antes que la propia muerte. */
        boolean tickDeath(double distance, boolean dead) {
            seen++;
            return distance < 12 && (dead || ++age < 20);
        }

        /** Si se le mira un rato, ladea la cabeza. */
        float tilt() {
            return 0.55f * Mth.clamp((seen - TILT) / 30f, 0, 1);
        }

        boolean smiles() {
            return seen > SMILE;
        }
    }

    private Visions() {
    }

    static void accept(VisionMessage message) {
        Minecraft client = Minecraft.getInstance();
        if (message.kind() == VisionMessage.BEHIND) {
            waiting = message.owner();
        } else if (client.level != null && client.player != null && (current == null || message.kind() == VisionMessage.DEATH)) {
            Vec3 feet = new Vec3(message.x(), message.y(), message.z());
            current = new Vision(message.kind(), message.owner(), feet, client.player.position().distanceTo(feet), client.level);
        }
    }

    static void clear() {
        current = null;
        waiting = null;
    }

    static void tick(Minecraft client) {
        boolean firstPerson = client.options.getCameraType().isFirstPerson();
        if (wasFirstPerson && !firstPerson && waiting != null && current == null && client.player != null) {
            standBehind(client.player);
        }
        wasFirstPerson = firstPerson;
        Vision vision = current;
        if (vision == null || client.isPaused()) {
            return;
        }
        Entity eyes = client.getCameraEntity();
        if (eyes == null || client.level != vision.level) {
            current = null;
            return;
        }
        double distance = eyes.position().distanceTo(vision.feet);
        if (vision.kind != VisionMessage.FAR) {
            if (!(vision.kind == VisionMessage.BEHIND ? vision.tickBehind(distance, firstPerson) : vision.tickDeath(distance, client.player != null && client.player.isDeadOrDying()))) {
                current = null;
            }
            return;
        }
        if (vision.age % STEP_TICKS == 0 && vision.age < STEPS * STEP_TICKS) {
            step(vision);
        }
        Vec3 from = eyes.getEyePosition(), face = vision.feet.add(0, EYES, 0);
        boolean visible = eyes.getViewVector(1).dot(face.subtract(from).normalize()) > VIEW
                && client.level.clip(new ClipContext(from, face, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eyes)).getType() == HitResult.Type.MISS;
        if (!vision.tick(distance, visible)) {
            current = null;
        }
    }

    /** Si no hay sitio, lo intentará la próxima vez. */
    private static void standBehind(LocalPlayer player) {
        Vec3 feet = player.position().subtract(Vec3.directionFromRotation(0, player.yBodyRot).scale(BEHIND));
        boolean ground = !player.clientLevel.noCollision(AABB.ofSize(feet, 0.4, 0.2, 0.4));
        if (player.onGround() && ground && player.clientLevel.noCollision(AABB.ofSize(feet.add(0, 0.95, 0), 0.5, 1.7, 0.5))) {
            current = new Vision(VisionMessage.BEHIND, waiting, feet, BEHIND, player.clientLevel);
            waiting = null;
        }
    }

    /** Unos pasos en su sitio, para que el jugador se gire. */
    private static void step(Vision vision) {
        SoundType ground = vision.level.getBlockState(BlockPos.containing(vision.feet).below()).getSoundType();
        // Con más volumen el sonido llega más lejos, no más fuerte.
        float volume = (float) Math.max(1, vision.start / 11);
        vision.level.playLocalSound(vision.feet.x, vision.feet.y, vision.feet.z, ground.getStepSound(), SoundSource.AMBIENT, volume, ground.getPitch() * 0.8f, false);
    }

    static void render(WorldRenderContext context) {
        Vision vision = current;
        if (vision == null || context.world() != vision.level || context.matrixStack() == null || context.consumers() == null) {
            return;
        }
        boolean slim = ClientCompat.isSlim(vision.owner);
        if (vision.model == null || vision.slim != slim) {
            vision.slim = slim;
            vision.model = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
            vision.model.young = false;
        }
        ResourceLocation skin = ClientCompat.skinTexture(vision.owner);
        if (vision.smiles()) {
            skin = MonsterTextures.warped(skin, slim, 2);
        }
        Vec3 camera = context.camera().getPosition();
        int light = LevelRenderer.getLightColor(vision.level, BlockPos.containing(vision.feet.add(0, 1, 0)));
        light = LightTexture.pack(Math.max(MIN_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        PoseStack pose = context.matrixStack();
        pose.pushPose();
        pose.translate(vision.feet.x - camera.x, vision.feet.y - camera.y, vision.feet.z - camera.z);
        // El de detrás no mira a la cámara, sino a la nuca del jugador.
        Entity target = Minecraft.getInstance().player;
        Vec3 look = vision.kind == VisionMessage.BEHIND && target != null ? target.getEyePosition() : camera;
        place(pose, vision.model, look.subtract(vision.feet), vision.tilt());
        ClientCompat.render(vision.model, pose, context.consumers().getBuffer(RenderType.entityTranslucent(skin)), light);
        pose.popPose();
    }

    /** Lo pone de pie mirando a un punto, dado desde sus pies. */
    static void place(PoseStack pose, PlayerModel<?> model, Vec3 target, float tilt) {
        pose.mulPose(Axis.YP.rotationDegrees(180 + (float) Math.toDegrees(Math.atan2(target.x, target.z))));
        pose.scale(-0.9375f, -0.9375f, 0.9375f);
        pose.translate(0, -1.501f, 0);
        model.head.xRot = (float) -Math.atan2(target.y - EYES, Math.sqrt(target.x * target.x + target.z * target.z));
        model.head.zRot = tilt;
        model.hat.copyFrom(model.head);
    }
}
