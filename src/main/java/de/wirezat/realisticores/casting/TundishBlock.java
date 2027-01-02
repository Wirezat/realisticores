package de.wirezat.realisticores.casting;

import com.mojang.serialization.MapCodec;
import de.wirezat.realisticores.smelter.SmelterBlock;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A vat beside a furnace that takes its metal on the left, gives it away below and hands foreign metal on. */
public class TundishBlock extends BaseEntityBlock {
    public static final MapCodec<TundishBlock> CODEC = simpleCodec(TundishBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty GATE_LEFT = BooleanProperty.create("gate_left");
    public static final BooleanProperty GATE_RIGHT = BooleanProperty.create("gate_right");
    public static final BooleanProperty BYPASS_LEFT = BooleanProperty.create("bypass_left");
    public static final BooleanProperty BYPASS_RIGHT = BooleanProperty.create("bypass_right");
    public static final BooleanProperty INTAKE = BooleanProperty.create("intake");
    private static final VoxelShape SHAPE = Shapes.or(box(0, 3, 0, 16, 13, 16), box(6, 0, 6, 10, 3, 10));

    /**
     * Creates the block. The gates are true while they are open.
     *
     * @param properties block properties
     */
    public TundishBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GATE_LEFT, false)
                .setValue(GATE_RIGHT, false).setValue(BYPASS_LEFT, false).setValue(BYPASS_RIGHT, false)
                .setValue(INTAKE, false));
    }

    /**
     * Gives the side metal comes from.
     *
     * @param facing the front of a tundish
     * @return its left side as seen from the front
     */
    static Direction left(Direction facing) {
        return facing.getClockWise();
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GATE_LEFT, GATE_RIGHT, BYPASS_LEFT, BYPASS_RIGHT, INTAKE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, facing(context.getLevel(), context.getClickedPos(),
                context.getHorizontalDirection().getOpposite()));
    }

    /**
     * Gives the direction a new tundish looks in: that of a furnace or tundish beside it, best of one whose metal it
     * can take.
     *
     * @param level the world
     * @param pos position of the tundish
     * @param otherwise direction without such a neighbour
     * @return the front
     */
    static Direction facing(BlockGetter level, BlockPos pos, Direction otherwise) {
        return Direction.Plane.HORIZONTAL.stream()
                .filter(side -> isStation(level.getBlockState(pos.relative(side))))
                .min(Comparator.comparing(
                        side -> left(level.getBlockState(pos.relative(side)).getValue(FACING)) != side))
                .map(side -> level.getBlockState(pos.relative(side)).getValue(FACING)).orElse(otherwise);
    }

    /**
     * Tells whether a block can stand in a row with a tundish.
     *
     * @param state the block
     * @return true for our furnaces and tundishes
     */
    private static boolean isStation(BlockState state) {
        return state.getBlock() instanceof SmelterBlock || state.getBlock() instanceof TundishBlock;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TundishBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModCasting.TUNDISH_BLOCK_ENTITY.get(), TundishBlockEntity::tick);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TundishBlockEntity tundish) {
            tundish.dropSlag();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
