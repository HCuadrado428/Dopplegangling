package io.github.hcuadrado428.dopplegangling.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Métodos de Block cuya firma cambia entre versiones. */
public abstract class VersionedFrameBlock extends BaseEntityBlock {
    protected VersionedFrameBlock(Properties properties) {
        super(properties);
    }

    protected abstract InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand);

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return interact(level, pos, player, hand);
    }
}
