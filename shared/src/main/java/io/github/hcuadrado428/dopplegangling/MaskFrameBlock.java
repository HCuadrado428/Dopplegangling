package io.github.hcuadrado428.dopplegangling;

import io.github.hcuadrado428.dopplegangling.compat.VersionedFrameBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Un marco de pared para una careta o una máscara de jugador. */
public final class MaskFrameBlock extends VersionedFrameBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, Block.box(0, 0, 11, 16, 16, 16),
            Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 5),
            Direction.WEST, Block.box(11, 0, 0, 16, 16, 16),
            Direction.EAST, Block.box(0, 0, 0, 5, 16, 16));

    /** Cuánto sale la careta de su sitio para no chocar con el marco, en píxeles. */
    public final float push;
    /** Si tiene una chapa con el nombre. */
    public final boolean plate;

    public MaskFrameBlock(Properties properties, float push, boolean plate) {
        super(properties);
        this.push = push;
        this.plate = plate;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static boolean fits(ItemStack stack) {
        return stack.getItem() instanceof HidingMaskItem || stack.is(Dopplegangling.MASK);
    }

    /**
     * Con una máscara en la mano, la cuelga o la cambia. Con la mano vacía se pone la colgada y cuelga la que llevaba;
     * agachado, o si lleva un casco, la coge con la mano.
     */
    @Override
    protected InteractionResult interact(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.mayBuild() || !(level.getBlockEntity(pos) instanceof MaskFrameEntity frame)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand), hung = frame.getMask(), worn = player.getItemBySlot(EquipmentSlot.HEAD);
        boolean swapHand = fits(held);
        if (!swapHand && (!held.isEmpty() || hung.isEmpty() && !fits(worn))) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (swapHand) {
            frame.setMask(held.copy());
            player.setItemInHand(hand, hung);
        } else if (!hung.isEmpty() && (player.isShiftKeyDown() || !worn.isEmpty() && !fits(worn))) {
            frame.setMask(ItemStack.EMPTY);
            player.setItemInHand(hand, hung);
        } else {
            frame.setMask(worn.copy());
            player.setItemSlot(EquipmentSlot.HEAD, hung);
        }
        SoundEvent sound = frame.getMask().isEmpty() ? SoundEvents.ITEM_FRAME_REMOVE_ITEM : SoundEvents.ITEM_FRAME_ADD_ITEM;
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction looking : context.getNearestLookingDirections()) {
            if (looking.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, looking.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof MaskFrameEntity frame) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), frame.getMask());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MaskFrameEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, MaskFrameEntity.TYPE, (where, pos, block, frame) -> frame.look()) : null;
    }
}
