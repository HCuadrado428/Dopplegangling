package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.VersionedFrameEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que cuelga de un marco. La mirada solo existe en el cliente. */
public final class MaskFrameEntity extends VersionedFrameEntity {
    public static final BlockEntityType<MaskFrameEntity> TYPE = FabricBlockEntityTypeBuilder.create(MaskFrameEntity::new,
            Dopplegangling.TROPHY_PLAQUE, Dopplegangling.MASK_THEATRE, Dopplegangling.MASK_HOOK).build();
    private static final double RANGE = 6;
    private static final float MAX_YAW = 18, MAX_PITCH = 12, SPEED = 0.12f;

    private float yaw, pitch, previousYaw, previousPitch;

    public MaskFrameEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }

    /** Gira poco a poco hacia quien esté más cerca. No mira a quien lleva una careta: lo toma por una de las suyas. */
    void look() {
        previousYaw = yaw;
        previousPitch = pitch;
        float wantedYaw = 0, wantedPitch = 0;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.5, z = worldPosition.getZ() + 0.5;
        Player seen = getMask().isEmpty() ? null : level.getNearestPlayer(x, y, z, RANGE,
                entity -> !entity.isSpectator() && !entity.isInvisible() && !HidingMaskItem.hides(entity));
        if (seen != null) {
            Direction facing = getBlockState().getValue(MaskFrameBlock.FACING);
            double dx = seen.getX() - x, dz = seen.getZ() - z;
            double front = dx * facing.getStepX() + dz * facing.getStepZ();
            double side = dx * facing.getStepZ() - dz * facing.getStepX();
            if (front > 0) {
                wantedYaw = Mth.clamp((float) Math.toDegrees(Math.atan2(side, front)), -MAX_YAW, MAX_YAW);
                wantedPitch = Mth.clamp((float) Math.toDegrees(Math.atan2(seen.getEyeY() - y, Math.sqrt(dx * dx + dz * dz))), -MAX_PITCH, MAX_PITCH);
            }
        }
        yaw += (wantedYaw - yaw) * SPEED;
        pitch += (wantedPitch - pitch) * SPEED;
    }

    /** Grados hacia la derecha de quien mira el marco de frente. */
    public float yaw(float partialTick) {
        return Mth.lerp(partialTick, previousYaw, yaw);
    }

    /** Grados hacia arriba. */
    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, previousPitch, pitch);
    }
}
