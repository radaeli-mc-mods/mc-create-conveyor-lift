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

    private static final VoxelShaper COLUMN_SHAPE = shaper(Block.box(1.0, 0.0, 0.0, 15.0, 16.0, 16.0));
    private static final VoxelShape HEAD_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 25.0, 16.0);
    /** Head of a lift that is two blocks tall. The mouth of the bottom reaches up in front of it. */
    private static final VoxelShaper LOW_HEAD_SHAPE = shaper(
            Block.box(0.0, 9.0, 0.0, 16.0, 25.0, 16.0),
            Block.box(0.0, 4.0, 1.0, 16.0, 9.0, 16.0)
    );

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
        return switch (state.getValue(LiftBlockProperties1201.PART)) {
            case BOTTOM -> super.getShape(state, level, pos, context);
            case MIDDLE -> COLUMN_SHAPE.get(state.getValue(FACING));
            case TOP -> state.getValue(HOOD) ? LOW_HEAD_SHAPE.get(state.getValue(TRACK)) : HEAD_SHAPE;
        };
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
