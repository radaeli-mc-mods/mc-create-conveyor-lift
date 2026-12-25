package com.radaeli.createconveyorlift.shared1201;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lift with a cabin around the trays and a cover over the return track. Middle segments can have windows. */
public class EnclosedConveyorLiftBlock1201 extends ConveyorLiftBlock1201 {
    public static final BooleanProperty WINDOW = BooleanProperty.create("window");
    /** Whether the mouth at the bottom of the lift reaches up into this segment. */
    public static final BooleanProperty HOOD = BooleanProperty.create("hood");

    private static final VoxelShaper COLUMN_SHAPE = shaper(Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.5));
    private static final VoxelShaper HEAD_SHAPE = shaper(Block.box(0.0, 0.0, 0.0, 16.0, 24.0, 16.0));

    public EnclosedConveyorLiftBlock1201(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WINDOW, true).setValue(HOOD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WINDOW, HOOD);
    }

    @Override
    public BlockState segmentState(int index, int height, Direction bottomFacing, Direction topFacing) {
        return super.segmentState(index, height, bottomFacing, topFacing).setValue(HOOD, index == 1);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean head = state.getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.TOP;
        return (head ? HEAD_SHAPE : COLUMN_SHAPE).get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult onMiddleWrenched(BlockState state, Level level, BlockPos pos) {
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(WINDOW), Block.UPDATE_ALL);
            IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
