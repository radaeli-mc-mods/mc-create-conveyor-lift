package com.radaeli.createconveyorlift.shared1201;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lift with a cabin around the trays and a cover over the return track. Middle segments can have windows. */
public class EnclosedConveyorLiftBlock1201 extends ConveyorLiftBlock1201 {
    public static final BooleanProperty WINDOW = BooleanProperty.create("window");

    private static final VoxelShaper COLUMN_SHAPE = shaper(Block.box(1.0, 0.0, 0.0, 15.0, 16.0, 16.0));
    private static final VoxelShaper COLUMN_BRACKET_SHAPE = shaper(Block.box(1.0, 0.0, 0.0, 15.0, 16.0, 16.0), BRACKET_SHAPE);
    private static final VoxelShape HEAD_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 32.0, 16.0);
    /** Head of a lift that is two blocks tall. The mouth of the bottom reaches up in front of it. */
    private static final VoxelShaper LOW_HEAD_SHAPE = shaper(
            Block.box(0.0, 9.0, 0.0, 16.0, 32.0, 16.0),
            Block.box(0.0, 4.0, 1.0, 16.0, 9.0, 16.0)
    );

    public EnclosedConveyorLiftBlock1201(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WINDOW, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WINDOW);
    }

    /** The head has a frame of its own all around, so it never needs a rail. */
    @Override
    protected boolean continues(BlockState state, BlockState below) {
        return state.getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.TOP
                || super.continues(state, below) && state.getValue(WINDOW) == below.getValue(WINDOW);
    }

    @Override
    protected VoxelShape segmentShape(BlockState state) {
        return switch (state.getValue(LiftBlockProperties1201.PART)) {
            case BOTTOM -> super.segmentShape(state);
            case MIDDLE -> (hasBracket(state) ? COLUMN_BRACKET_SHAPE : COLUMN_SHAPE).get(state.getValue(FACING));
            case TOP -> state.getValue(HOOD) ? LOW_HEAD_SHAPE.get(state.getValue(TRACK)) : HEAD_SHAPE;
        };
    }

    @Override
    protected InteractionResult onMiddleWrenched(BlockState state, Level level, BlockPos pos) {
        if (!level.isClientSide) {
            setSkin(level, pos, state.cycle(WINDOW));
            IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
