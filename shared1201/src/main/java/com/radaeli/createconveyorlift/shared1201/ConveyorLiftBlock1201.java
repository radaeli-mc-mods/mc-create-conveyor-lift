package com.radaeli.createconveyorlift.shared1201;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.block.IBE;
import java.util.Collections;
import java.util.List;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One segment of an open lift: two tracks, with the trays carrying in front and returning folded behind.
 * The tracks follow the bottom of the lift. The mouth at the top turns on its own.
 */
public class ConveyorLiftBlock1201 extends KineticBlock
        implements IBE<ConveyorLiftBlockEntity1201>, SpecialBlockItemRequirement {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Side the trays carry on, which is where the bottom faces. */
    public static final DirectionProperty TRACK = DirectionProperty.create("track", Direction.Plane.HORIZONTAL);

    private static final VoxelShape TRACKS = Block.box(1.0, 0.0, 9.0, 15.0, 16.0, 15.0);
    /** The walls of the cabinet reach 4 px into the segment above. */
    private static final VoxelShaper BOTTOM_SHAPE = shaper(
            Block.box(0.0, 0.0, 0.0, 16.0, 13.0, 16.0),
            Block.box(0.0, 13.0, 0.0, 16.0, 16.0, 1.0),
            Block.box(0.0, 13.0, 1.0, 1.0, 20.0, 15.0),
            Block.box(15.0, 13.0, 1.0, 16.0, 20.0, 15.0),
            Block.box(0.0, 13.0, 15.0, 16.0, 20.0, 16.0),
            TRACKS
    );
    private static final VoxelShaper MIDDLE_SHAPE = shaper(TRACKS, Block.box(4.0, 0.0, 2.0, 12.0, 16.0, 9.0));
    private static final VoxelShaper TOP_TRACK_SHAPE = shaper(TRACKS, Block.box(4.0, 0.0, 2.0, 12.0, 9.0, 9.0));
    private static final VoxelShaper TOP_PORT_SHAPE = shaper(
            Block.box(0.0, 9.0, 0.0, 16.0, 25.0, 16.0),
            Block.box(0.0, 4.0, 4.0, 1.0, 9.0, 12.0),
            Block.box(15.0, 4.0, 4.0, 16.0, 9.0, 12.0)
    );
    private static final VoxelShape[] TOP_SHAPES = topShapes();

    private static final ThreadLocal<Boolean> DESTROYING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public ConveyorLiftBlock1201(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(LiftBlockProperties1201.PART, LiftBlockProperties1201.Part.BOTTOM)
                .setValue(FACING, Direction.NORTH)
                .setValue(TRACK, Direction.NORTH)
                .setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LiftBlockProperties1201.PART, FACING, TRACK, LiftBlockProperties1201.CASING);
        super.createBlockStateDefinition(builder);
    }

    /** State of a segment of a new lift, counted from the bottom. */
    public BlockState segmentState(int index, int height, Direction bottomFacing, Direction topFacing) {
        LiftBlockProperties1201.Part part = index == 0 ? LiftBlockProperties1201.Part.BOTTOM
                : index == height - 1 ? LiftBlockProperties1201.Part.TOP : LiftBlockProperties1201.Part.MIDDLE;
        return defaultBlockState()
                .setValue(LiftBlockProperties1201.PART, part)
                .setValue(TRACK, bottomFacing)
                .setValue(FACING, part == LiftBlockProperties1201.Part.TOP ? topFacing : bottomFacing);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)))
                .setValue(TRACK, rotation.rotate(state.getValue(TRACK)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(TRACK, mirror.mirror(state.getValue(TRACK)));
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        LiftBlockProperties1201.Part part = state.getValue(LiftBlockProperties1201.PART);
        if (part == LiftBlockProperties1201.Part.MIDDLE) {
            return Direction.Axis.Y;
        }
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        LiftBlockProperties1201.Part part = state.getValue(LiftBlockProperties1201.PART);
        if (part == LiftBlockProperties1201.Part.MIDDLE) {
            return false;
        }
        return face.getAxis() == getRotationAxis(state);
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        if (oldState.getBlock() != newState.getBlock()) {
            return false;
        }
        LiftBlockProperties1201.Part oldPart = oldState.getValue(LiftBlockProperties1201.PART);
        LiftBlockProperties1201.Part newPart = newState.getValue(LiftBlockProperties1201.PART);
        if (oldPart != newPart) {
            return false;
        }
        if (oldPart == LiftBlockProperties1201.Part.MIDDLE) {
            return true;
        }
        return oldState.getValue(FACING) == newState.getValue(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return switch (state.getValue(LiftBlockProperties1201.PART)) {
            case BOTTOM -> BOTTOM_SHAPE.get(facing);
            case MIDDLE -> MIDDLE_SHAPE.get(facing);
            case TOP -> TOP_SHAPES[state.getValue(TRACK).get2DDataValue() * 4 + facing.get2DDataValue()];
        };
    }

    /** Turns boxes drawn for a segment that faces north. */
    protected static VoxelShaper shaper(VoxelShape first, VoxelShape... others) {
        return VoxelShaper.forHorizontal(Shapes.or(first, others), Direction.NORTH);
    }

    private static VoxelShape[] topShapes() {
        VoxelShape[] shapes = new VoxelShape[16];
        for (Direction track : Direction.Plane.HORIZONTAL) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                shapes[track.get2DDataValue() * 4 + facing.get2DDataValue()] =
                        Shapes.or(TOP_TRACK_SHAPE.get(track), TOP_PORT_SHAPE.get(facing));
            }
        }
        return shapes;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        LiftBlockProperties1201.Part part = state.getValue(LiftBlockProperties1201.PART);

        if (part == LiftBlockProperties1201.Part.MIDDLE) {
            return onMiddleWrenched(state, level, pos);
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Direction nextFacing = state.getValue(FACING).getClockWise();
        BlockState rotated = state.setValue(FACING, nextFacing);
        if (part == LiftBlockProperties1201.Part.BOTTOM) {
            rotated = rotated.setValue(TRACK, nextFacing);
        }
        KineticBlockEntity.switchToBlockState(level, pos, rotated);

        if (part == LiftBlockProperties1201.Part.BOTTOM) {
            turnTracks(level, pos, nextFacing);
        }
        reattachMultiblockKinetics(level, pos);
        IWrenchable.playRotateSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    /** There is nothing to turn between the two mouths. */
    protected InteractionResult onMiddleWrenched(BlockState state, Level level, BlockPos pos) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.isClientSide) {
            destroyMultiblock(level, pos, context.getPlayer(), true);
            IWrenchable.playRemoveSound(level, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (AllItems.WRENCH.isIn(stack)) {
            return InteractionResult.PASS;
        }

        LiftBlockProperties1201.Casing requestedCasing = casingFromItem(stack);
        if (requestedCasing != null) {
            if (!level.isClientSide) {
                LiftBlockProperties1201.Casing current = state.getValue(LiftBlockProperties1201.CASING);
                LiftBlockProperties1201.Casing target = (current == requestedCasing)
                        ? LiftBlockProperties1201.Casing.NONE
                        : requestedCasing;
                level.setBlock(pos, state.setValue(LiftBlockProperties1201.CASING, target), Block.UPDATE_ALL);
                if (!player.isCreative()) {
                    if (current != LiftBlockProperties1201.Casing.NONE) {
                        player.getInventory().placeItemBackInInventory(itemForCasing(current));
                    }
                    if (target != LiftBlockProperties1201.Casing.NONE) {
                        stack.shrink(1);
                    }
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.getItem() instanceof ConveyorLiftItem1201) {
            return InteractionResult.PASS;
        }

        LiftBlockProperties1201.Part part = state.getValue(LiftBlockProperties1201.PART);
        if (!part.isPort()) {
            return InteractionResult.PASS;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ConveyorLiftBlockEntity1201 liftBE)) {
            return InteractionResult.PASS;
        }
        ConveyorLiftBlockEntity1201 controller = liftBE.getControllerBE();
        if (controller == null) {
            return InteractionResult.PASS;
        }

        boolean bottomPort = part == LiftBlockProperties1201.Part.BOTTOM;
        if (!stack.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack remainder = controller.getInventory().tryInsertAtPort(
                        bottomPort,
                        new TransportedItemStack(stack.copy()),
                        state.getValue(FACING).getOpposite(),
                        false
                );
                if (remainder.getCount() != stack.getCount()) {
                    if (!player.isCreative()) {
                        player.setItemInHand(hand, remainder);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 1.1f);
                    return InteractionResult.SUCCESS;
                }
            } else {
                return InteractionResult.SUCCESS;
            }
        } else if (!level.isClientSide) {
            ItemStack extracted = controller.getInventory().extractAtPort(bottomPort, 64, false);
            if (!extracted.isEmpty()) {
                player.getInventory().placeItemBackInInventory(extracted);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1.2f);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !DESTROYING.get()) {
            destroyMultiblock(level, pos, player, false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock() && !level.isClientSide && !DESTROYING.get()) {
            destroyMultiblock(level, pos, null, false);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Collections.emptyList();
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        if (state.getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.BOTTOM) {
            return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, new ItemStack(this));
        }
        return ItemRequirement.NONE;
    }

    public static void initLift(Level level, BlockPos bottomPos, int height) {
        for (int i = 0; i < height; i++) {
            BlockPos segPos = bottomPos.above(i);
            BlockEntity be = level.getBlockEntity(segPos);
            if (be instanceof ConveyorLiftBlockEntity1201 liftBE) {
                liftBE.configureMultiblock(bottomPos, height, i);
            }
        }
        reattachMultiblockKinetics(level, bottomPos);
    }

    private static void turnTracks(Level level, BlockPos bottomPos, Direction newFacing) {
        BlockEntity be = level.getBlockEntity(bottomPos);
        if (!(be instanceof ConveyorLiftBlockEntity1201 ctrl)) {
            return;
        }
        int height = ctrl.getLiftHeight();
        for (int i = 1; i < height; i++) {
            BlockPos segPos = bottomPos.above(i);
            BlockState segState = level.getBlockState(segPos);
            if (!(segState.getBlock() instanceof ConveyorLiftBlock1201)) {
                continue;
            }
            segState = segState.setValue(TRACK, newFacing);
            if (segState.getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.MIDDLE) {
                segState = segState.setValue(FACING, newFacing);
            }
            level.setBlock(segPos, segState, Block.UPDATE_ALL);
        }
    }

    private static void reattachMultiblockKinetics(Level level, BlockPos anyPos) {
        BlockEntity anyBe = level.getBlockEntity(anyPos);
        if (!(anyBe instanceof ConveyorLiftBlockEntity1201 seg)) {
            return;
        }
        ConveyorLiftBlockEntity1201 ctrl = seg.getControllerBE();
        if (ctrl == null) {
            return;
        }
        BlockPos bottom = ctrl.getBlockPos();
        int height = ctrl.getLiftHeight();
        for (int i = 0; i < height; i++) {
            BlockEntity be = level.getBlockEntity(bottom.above(i));
            if (be instanceof KineticBlockEntity kbe) {
                kbe.detachKinetics();
            }
        }
        for (int i = 0; i < height; i++) {
            BlockEntity be = level.getBlockEntity(bottom.above(i));
            if (be instanceof KineticBlockEntity kbe) {
                kbe.attachKinetics();
            }
        }
    }

    private void destroyMultiblock(Level level, BlockPos anyPos, Player player, boolean giveToPlayer) {
        if (DESTROYING.get()) {
            return;
        }
        DESTROYING.set(true);
        try {
            BlockPos bottomPos = findBottomPos(level, anyPos);
            int height = findHeight(level, bottomPos);
            if (height <= 0) {
                return;
            }

            BlockEntity ctrlBe = level.getBlockEntity(bottomPos);
            if (ctrlBe instanceof ConveyorLiftBlockEntity1201 ctrl) {
                ctrl.getInventory().ejectAll(level);
            }

            int andesiteCasings = 0;
            int brassCasings = 0;
            for (int i = 0; i < height; i++) {
                BlockPos segPos = bottomPos.above(i);
                BlockState segState = level.getBlockState(segPos);
                if (segState.getBlock() instanceof ConveyorLiftBlock1201) {
                    LiftBlockProperties1201.Casing casing = segState.getValue(LiftBlockProperties1201.CASING);
                    if (casing == LiftBlockProperties1201.Casing.ANDESITE) {
                        andesiteCasings++;
                    } else if (casing == LiftBlockProperties1201.Casing.BRASS) {
                        brassCasings++;
                    }
                    level.removeBlock(segPos, false);
                }
            }

            boolean dropResources = player == null || !player.isCreative();
            if (dropResources) {
                ItemStack liftStack = new ItemStack(this);
                deliverOrDrop(level, anyPos, player, giveToPlayer, liftStack);
                if (andesiteCasings > 0) {
                    deliverOrDrop(level, anyPos, player, giveToPlayer,
                            new ItemStack(AllBlocks.ANDESITE_CASING.get(), andesiteCasings));
                }
                if (brassCasings > 0) {
                    deliverOrDrop(level, anyPos, player, giveToPlayer,
                            new ItemStack(AllBlocks.BRASS_CASING.get(), brassCasings));
                }
            }
        } finally {
            DESTROYING.set(false);
        }
    }

    private static void deliverOrDrop(Level level, BlockPos pos, Player player, boolean giveToPlayer, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (giveToPlayer && player != null) {
            player.getInventory().placeItemBackInInventory(stack);
        } else {
            Block.popResource(level, pos, stack);
        }
    }

    private static BlockPos findBottomPos(Level level, BlockPos anyPos) {
        BlockEntity be = level.getBlockEntity(anyPos);
        if (be instanceof ConveyorLiftBlockEntity1201 liftBE) {
            BlockPos ctrl = liftBE.getControllerPos();
            if (level.getBlockState(ctrl).getBlock() instanceof ConveyorLiftBlock1201) {
                return ctrl;
            }
        }
        BlockPos cursor = anyPos;
        while (level.getBlockState(cursor.below()).getBlock() instanceof ConveyorLiftBlock1201) {
            cursor = cursor.below();
            if (level.getBlockState(cursor).getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.BOTTOM) {
                break;
            }
        }
        return cursor;
    }

    private static int findHeight(Level level, BlockPos bottomPos) {
        BlockEntity be = level.getBlockEntity(bottomPos);
        if (be instanceof ConveyorLiftBlockEntity1201 liftBE && liftBE.isController()) {
            return liftBE.getLiftHeight();
        }
        int count = 0;
        BlockPos cursor = bottomPos;
        while (level.getBlockState(cursor).getBlock() instanceof ConveyorLiftBlock1201) {
            count++;
            if (level.getBlockState(cursor).getValue(LiftBlockProperties1201.PART) == LiftBlockProperties1201.Part.TOP) {
                break;
            }
            cursor = cursor.above();
        }
        return count;
    }

    private static LiftBlockProperties1201.Casing casingFromItem(ItemStack stack) {
        if (AllBlocks.ANDESITE_CASING.isIn(stack)) {
            return LiftBlockProperties1201.Casing.ANDESITE;
        }
        if (AllBlocks.BRASS_CASING.isIn(stack)) {
            return LiftBlockProperties1201.Casing.BRASS;
        }
        return null;
    }

    private static ItemStack itemForCasing(LiftBlockProperties1201.Casing casing) {
        return switch (casing) {
            case ANDESITE -> new ItemStack(AllBlocks.ANDESITE_CASING.get());
            case BRASS -> new ItemStack(AllBlocks.BRASS_CASING.get());
            case NONE -> ItemStack.EMPTY;
        };
    }

    @Override
    public Class<ConveyorLiftBlockEntity1201> getBlockEntityClass() {
        return ConveyorLiftBlockEntity1201.class;
    }

    @Override
    public BlockEntityType<? extends ConveyorLiftBlockEntity1201> getBlockEntityType() {
        return LiftPlatform1201.get().blockEntityType();
    }
}
