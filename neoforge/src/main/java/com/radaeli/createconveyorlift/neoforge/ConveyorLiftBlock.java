package com.radaeli.createconveyorlift.neoforge;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.block.IBE;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One segment of an open lift: two tracks, with the trays carrying in front and returning folded behind.
 * The tracks follow the bottom of the lift. The mouth at the top turns on its own.
 */
public class ConveyorLiftBlock extends KineticBlock
        implements IBE<ConveyorLiftBlockEntity>, SpecialBlockItemRequirement {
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
    /** The plates of a bracket, on either side of a segment. */
    protected static final VoxelShape BRACKET_SHAPE = Shapes.or(Block.box(0.0, 4.0, 6.0, 1.0, 14.0, 16.0), Block.box(15.0, 4.0, 6.0, 16.0, 14.0, 16.0));
    private static final VoxelShaper MIDDLE_BRACKET_SHAPE = shaper(TRACKS, Block.box(4.0, 0.0, 2.0, 12.0, 16.0, 9.0), BRACKET_SHAPE);
    private static final VoxelShaper TOP_TRACK_SHAPE = shaper(TRACKS, Block.box(4.0, 0.0, 2.0, 12.0, 9.0, 9.0));
    private static final VoxelShaper TOP_PORT_SHAPE = shaper(
            Block.box(0.0, 9.0, 0.0, 16.0, 32.0, 16.0),
            Block.box(0.0, 4.0, 2.0, 1.0, 9.0, 14.0),
            Block.box(15.0, 4.0, 2.0, 16.0, 9.0, 14.0)
    );
    /** The base cabinet and its mouth, as far as they reach into the segment above. */
    private static final VoxelShaper HOOD_SHAPE = shaper(
            Block.box(0.0, 0.0, 0.0, 16.0, 7.0, 1.0),
            Block.box(0.0, 0.0, 1.0, 1.0, 4.0, 15.0),
            Block.box(15.0, 0.0, 1.0, 16.0, 4.0, 15.0),
            Block.box(0.0, 0.0, 15.0, 16.0, 4.0, 16.0)
    );
    private static final VoxelShape[] TOP_SHAPES = topShapes();
    /** Shapes of segments with a hood. The states share few enough shapes to keep them all. */
    private static final Map<VoxelShape, Map<Direction, VoxelShape>> HOODED = new ConcurrentHashMap<>();

    private static final ThreadLocal<Boolean> DESTROYING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** Whether this segment stands right on the bottom one, whose cabinet and mouth reach up into it. */
    public static final BooleanProperty HOOD = BooleanProperty.create("hood");
    /** Whether the segment below has another skin. Segments with the same one join without a mark. */
    public static final BooleanProperty JOINT = BooleanProperty.create("joint");

    public ConveyorLiftBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(LiftBlockProperties.PART, LiftBlockProperties.Part.BOTTOM)
                .setValue(FACING, Direction.NORTH)
                .setValue(TRACK, Direction.NORTH)
                .setValue(LiftBlockProperties.CASING, LiftBlockProperties.Casing.NONE)
                .setValue(LiftBlockProperties.BRACKET, LiftBlockProperties.Bracket.NONE)
                .setValue(HOOD, false)
                .setValue(JOINT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LiftBlockProperties.PART, FACING, TRACK, LiftBlockProperties.CASING, LiftBlockProperties.BRACKET, HOOD, JOINT);
        super.createBlockStateDefinition(builder);
    }

    /** State of a segment of a new lift, counted from the bottom. */
    public BlockState segmentState(int index, int height, Direction bottomFacing, Direction topFacing) {
        LiftBlockProperties.Part part = index == 0 ? LiftBlockProperties.Part.BOTTOM
                : index == height - 1 ? LiftBlockProperties.Part.TOP : LiftBlockProperties.Part.MIDDLE;
        return defaultBlockState()
                .setValue(LiftBlockProperties.PART, part)
                .setValue(TRACK, bottomFacing)
                .setValue(FACING, part == LiftBlockProperties.Part.TOP ? topFacing : bottomFacing)
                .setValue(HOOD, index == 1);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockState updated = super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        return direction == Direction.DOWN && updated.is(this) ? fitLowerEnd(updated, neighborState) : updated;
    }

    private BlockState fitLowerEnd(BlockState state, BlockState below) {
        if (state.getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.BOTTOM || !below.is(this)) {
            return state;
        }
        boolean hood = below.getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.BOTTOM;
        return state.setValue(HOOD, hood).setValue(JOINT, !hood && !continues(state, below));
    }

    /** Whether the skin of a segment goes on from the one below. */
    protected boolean continues(BlockState state, BlockState below) {
        return state.getValue(LiftBlockProperties.CASING) == below.getValue(LiftBlockProperties.CASING);
    }

    /** Changes the look of one segment. The one above fits its own end through updateShape. */
    protected void setSkin(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, fitLowerEnd(state, level.getBlockState(pos.below())), Block.UPDATE_ALL);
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
        LiftBlockProperties.Part part = state.getValue(LiftBlockProperties.PART);
        if (part == LiftBlockProperties.Part.MIDDLE) {
            return Direction.Axis.Y;
        }
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        LiftBlockProperties.Part part = state.getValue(LiftBlockProperties.PART);
        if (part == LiftBlockProperties.Part.MIDDLE) {
            return false;
        }
        return face.getAxis() == getRotationAxis(state);
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        if (oldState.getBlock() != newState.getBlock()) {
            return false;
        }
        LiftBlockProperties.Part oldPart = oldState.getValue(LiftBlockProperties.PART);
        LiftBlockProperties.Part newPart = newState.getValue(LiftBlockProperties.PART);
        if (oldPart != newPart) {
            return false;
        }
        if (oldPart == LiftBlockProperties.Part.MIDDLE) {
            return true;
        }
        return oldState.getValue(FACING) == newState.getValue(FACING);
    }

    @Override
    public final VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = segmentShape(state);
        if (!state.getValue(HOOD)) {
            return shape;
        }
        return HOODED.computeIfAbsent(shape, key -> new ConcurrentHashMap<>())
                .computeIfAbsent(state.getValue(TRACK), track -> Shapes.or(shape, HOOD_SHAPE.get(track)));
    }

    /** Shape of a segment without what reaches into it from below. */
    protected VoxelShape segmentShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        return switch (state.getValue(LiftBlockProperties.PART)) {
            case BOTTOM -> BOTTOM_SHAPE.get(facing);
            case MIDDLE -> (hasBracket(state) ? MIDDLE_BRACKET_SHAPE : MIDDLE_SHAPE).get(facing);
            case TOP -> TOP_SHAPES[state.getValue(TRACK).get2DDataValue() * 4 + facing.get2DDataValue()];
        };
    }

    protected static boolean hasBracket(BlockState state) {
        return state.getValue(LiftBlockProperties.BRACKET) != LiftBlockProperties.Bracket.NONE;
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
        if (isOnBase(state, pos, context.getClickedFace(), context.getClickLocation())) {
            return onWrenched(level.getBlockState(pos.below()), below(context));
        }
        LiftBlockProperties.Part part = state.getValue(LiftBlockProperties.PART);
        LiftBlockProperties.Casing casing = state.getValue(LiftBlockProperties.CASING);

        // The bracket comes off first, then the casing. Only a bare segment turns or swaps its window.
        if (hasBracket(state)) {
            if (!level.isClientSide) {
                Player player = context.getPlayer();
                level.setBlock(pos, state.setValue(LiftBlockProperties.BRACKET, LiftBlockProperties.Bracket.NONE), Block.UPDATE_ALL);
                if (player == null || !player.isCreative()) {
                    deliverOrDrop(level, pos, player, true, itemForBracket(state.getValue(LiftBlockProperties.BRACKET)));
                }
                IWrenchable.playRemoveSound(level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (casing.hasCasing()) {
            if (!level.isClientSide) {
                Player player = context.getPlayer();
                setSkin(level, pos, state.setValue(LiftBlockProperties.CASING, LiftBlockProperties.Casing.NONE));
                if (player == null || !player.isCreative()) {
                    deliverOrDrop(level, pos, player, true, itemForCasing(casing));
                }
                IWrenchable.playRemoveSound(level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (part == LiftBlockProperties.Part.MIDDLE) {
            return onMiddleWrenched(state, level, pos);
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        // BOTTOM or TOP: rotate port 90 degrees clockwise independently
        Direction nextFacing = state.getValue(FACING).getClockWise();
        BlockState rotated = state.setValue(FACING, nextFacing);
        if (part == LiftBlockProperties.Part.BOTTOM) {
            rotated = rotated.setValue(TRACK, nextFacing);
        }
        KineticBlockEntity.switchToBlockState(level, pos, rotated);

        if (part == LiftBlockProperties.Part.BOTTOM && level.getBlockEntity(pos) instanceof ConveyorLiftBlockEntity lift) {
            refit(level, pos, lift.getLiftHeight());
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
            destroyMultiblock(level, pos, state, context.getPlayer(), true);
            IWrenchable.playRemoveSound(level, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (isOnBase(state, pos, hit.getDirection(), hit.getLocation())) {
            return level.getBlockState(pos.below()).useItemOn(stack, level, player, hand, hit.withPosition(pos.below()));
        }
        if (AllItems.WRENCH.isIn(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        LiftBlockProperties.Bracket requestedBracket = bracketFromItem(stack);
        if (requestedBracket != LiftBlockProperties.Bracket.NONE) {
            return applyBracket(stack, requestedBracket, state, level, pos, player);
        }

        // Apply / toggle Create casings, blocks of Industrial and Weathered Iron included
        LiftBlockProperties.Casing requestedCasing = casingFromItem(stack);
        if (requestedCasing != null) {
            if (!level.isClientSide) {
                LiftBlockProperties.Casing current = state.getValue(LiftBlockProperties.CASING);
                LiftBlockProperties.Casing target = (current == requestedCasing)
                        ? LiftBlockProperties.Casing.NONE
                        : requestedCasing;
                setSkin(level, pos, state.setValue(LiftBlockProperties.CASING, target));
                if (!player.isCreative()) {
                    if (current != LiftBlockProperties.Casing.NONE) {
                        player.getInventory().placeItemBackInInventory(itemForCasing(current));
                    }
                    if (target != LiftBlockProperties.Casing.NONE) {
                        stack.shrink(1);
                    }
                }
                SoundType sound = Block.byItem(itemForCasing(requestedCasing).getItem()).defaultBlockState().getSoundType();
                level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.8f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // Allow starting another Conveyor Lift placement cleanly
        if (stack.getItem() instanceof ConveyorLiftItem) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        LiftBlockProperties.Part part = state.getValue(LiftBlockProperties.PART);
        if (!isOnMouth(state, pos, hit)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ConveyorLiftBlockEntity liftBE)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ConveyorLiftBlockEntity controller = liftBE.getControllerBE();
        if (controller == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        boolean bottomPort = part == LiftBlockProperties.Part.BOTTOM;
        if (!stack.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack singleOrStack = stack.copy();
                ItemStack remainder = controller.getInventory().tryInsertAtPort(
                        bottomPort,
                        new TransportedItemStack(singleOrStack),
                        state.getValue(FACING).getOpposite(),
                        false
                );
                if (remainder.getCount() != stack.getCount()) {
                    if (!player.isCreative()) {
                        player.setItemInHand(hand, remainder);
                    }
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 1.1f);
                    return ItemInteractionResult.SUCCESS;
                }
            } else {
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (isOnBase(state, pos, hit.getDirection(), hit.getLocation())) {
            return level.getBlockState(pos.below()).useWithoutItem(level, player, hit.withPosition(pos.below()));
        }
        LiftBlockProperties.Part part = state.getValue(LiftBlockProperties.PART);
        if (!isOnMouth(state, pos, hit)) {
            return InteractionResult.PASS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ConveyorLiftBlockEntity liftBE)) {
            return InteractionResult.PASS;
        }
        ConveyorLiftBlockEntity controller = liftBE.getControllerBE();
        if (controller == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack extracted = controller.getInventory().extractAtPort(part == LiftBlockProperties.Part.BOTTOM, 64, false);
            if (!extracted.isEmpty()) {
                player.getInventory().placeItemBackInInventory(extracted);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1.2f);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !DESTROYING.get()) {
            destroyMultiblock(level, pos, state, player, false);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock() && !level.isClientSide && !DESTROYING.get()) {
            destroyMultiblock(level, pos, state, null, false);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        // The multiblock drops exactly 1 lift item (+ casings + carried items) via destroyMultiblock.
        return Collections.emptyList();
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        List<ItemStack> items = fittings(state);
        if (state.getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.BOTTOM) {
            items.add(new ItemStack(this));
        }
        return items.isEmpty() ? ItemRequirement.NONE : new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, items);
    }

    public static void initLift(Level level, BlockPos bottomPos, int height) {
        for (int i = 0; i < height; i++) {
            BlockPos segPos = bottomPos.above(i);
            BlockEntity be = level.getBlockEntity(segPos);
            if (be instanceof ConveyorLiftBlockEntity liftBE) {
                liftBE.configureMultiblock(bottomPos, height, i);
            }
        }
        reattachMultiblockKinetics(level, bottomPos);
    }

    /**
     * Makes every segment match the bottom one: the side of the tracks, the hood, the joints and the block that the
     * head reaches into. Lifts of earlier versions lack some of these.
     */
    static void refit(Level level, BlockPos bottomPos, int height) {
        BlockState bottom = level.getBlockState(bottomPos);
        if (!(bottom.getBlock() instanceof ConveyorLiftBlock lift)) {
            return;
        }
        Direction track = bottom.getValue(FACING);
        for (int i = 0; i < height; i++) {
            BlockPos segPos = bottomPos.above(i);
            BlockState segState = level.getBlockState(segPos);
            if (!segState.is(lift)) {
                return;
            }
            BlockState fitted = segState.setValue(TRACK, track);
            if (segState.getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.MIDDLE) {
                fitted = fitted.setValue(FACING, track);
            }
            fitted = lift.fitLowerEnd(fitted, level.getBlockState(segPos.below()));
            if (fitted != segState) {
                level.setBlock(segPos, fitted, Block.UPDATE_ALL);
            }
        }
        LiftHeadBlock.place(level, bottomPos.above(height));
    }

    /** Whether a point on a segment is on the base cabinet or the mouth of the bottom, which reach up into it. */
    private static boolean isOnBase(BlockState state, BlockPos pos, Direction face, Vec3 point) {
        return state.getValue(HOOD) && (point.y - pos.getY()) * 16.0 < (face == state.getValue(TRACK) ? 7.0 : 4.0);
    }

    /** The same click, on the block below. */
    static UseOnContext below(UseOnContext context) {
        return new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
                new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos().below(), context.isInside()));
    }

    /** Whether a click is on the curtain of a port. Anywhere else on the lift, blocks are placed as usual. */
    private static boolean isOnMouth(BlockState state, BlockPos pos, BlockHitResult hit) {
        Direction facing = state.getValue(FACING);
        if (!state.getValue(LiftBlockProperties.PART).isPort() || hit.getDirection() != facing) {
            return false;
        }
        Vec3 point = hit.getLocation().subtract(Vec3.atBottomCenterOf(pos)).scale(16.0);
        double across = Math.abs(facing.getAxis() == Direction.Axis.X ? point.z : point.x);
        return across <= 6.0 && point.y >= 13.0 && point.y <= 23.0;
    }

    /** A lift does not stand without the upper part of its head. */
    static void onHeadRemoved(Level level, BlockPos topPos) {
        BlockState top = level.getBlockState(topPos);
        if (!DESTROYING.get() && top.getBlock() instanceof ConveyorLiftBlock lift) {
            lift.destroyMultiblock(level, topPos, top, null, false);
        }
    }

    private static void reattachMultiblockKinetics(Level level, BlockPos anyPos) {
        BlockEntity anyBe = level.getBlockEntity(anyPos);
        if (!(anyBe instanceof ConveyorLiftBlockEntity seg)) {
            return;
        }
        ConveyorLiftBlockEntity ctrl = seg.getControllerBE();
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

    /** Removes every segment and returns the lift, its casings and its cargo. anyState: the segment at anyPos, which may be gone already. */
    private void destroyMultiblock(Level level, BlockPos anyPos, BlockState anyState, Player player, boolean giveToPlayer) {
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
            if (ctrlBe instanceof ConveyorLiftBlockEntity ctrl) {
                ctrl.getInventory().ejectAll(level);
            }

            Map<Item, Integer> fittings = new LinkedHashMap<>();
            for (int i = 0; i < height; i++) {
                BlockPos segPos = bottomPos.above(i);
                BlockState segState = segPos.equals(anyPos) ? anyState : level.getBlockState(segPos);
                if (segState.getBlock() instanceof ConveyorLiftBlock) {
                    fittings(segState).forEach(stack -> fittings.merge(stack.getItem(), 1, Integer::sum));
                    if (level.getBlockState(segPos).getBlock() instanceof ConveyorLiftBlock) {
                        level.removeBlock(segPos, false);
                    }
                }
            }

            BlockPos headPos = bottomPos.above(height);
            if (level.getBlockState(headPos).getBlock() instanceof LiftHeadBlock) {
                level.removeBlock(headPos, false);
            }

            boolean dropResources = player == null || !player.isCreative();
            if (dropResources) {
                ItemStack liftStack = new ItemStack(this);
                deliverOrDrop(level, anyPos, player, giveToPlayer, liftStack);
                fittings.forEach((item, count) -> deliverOrDrop(level, anyPos, player, giveToPlayer, new ItemStack(item, count)));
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
        if (be instanceof ConveyorLiftBlockEntity liftBE) {
            BlockPos ctrl = liftBE.getControllerPos();
            if (level.getBlockState(ctrl).getBlock() instanceof ConveyorLiftBlock) {
                return ctrl;
            }
        }
        BlockPos cursor = anyPos;
        while (level.getBlockState(cursor.below()).getBlock() instanceof ConveyorLiftBlock) {
            cursor = cursor.below();
            if (level.getBlockState(cursor).getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.BOTTOM) {
                break;
            }
        }
        return cursor;
    }

    private static int findHeight(Level level, BlockPos bottomPos) {
        BlockEntity be = level.getBlockEntity(bottomPos);
        if (be instanceof ConveyorLiftBlockEntity liftBE && liftBE.isController()) {
            return liftBE.getLiftHeight();
        }
        int count = 0;
        BlockPos cursor = bottomPos;
        while (level.getBlockState(cursor).getBlock() instanceof ConveyorLiftBlock) {
            count++;
            if (level.getBlockState(cursor).getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.TOP) {
                break;
            }
            cursor = cursor.above();
        }
        return count;
    }

    /** Clamps a bracket to a segment, in place of the one it has. Ports have no room for one. */
    private static ItemInteractionResult applyBracket(ItemStack stack, LiftBlockProperties.Bracket bracket, BlockState state, Level level, BlockPos pos, Player player) {
        if (state.getValue(LiftBlockProperties.PART) != LiftBlockProperties.Part.MIDDLE) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        LiftBlockProperties.Bracket current = state.getValue(LiftBlockProperties.BRACKET);
        if (!level.isClientSide && current != bracket) {
            level.setBlock(pos, state.setValue(LiftBlockProperties.BRACKET, bracket), Block.UPDATE_ALL);
            SoundType sound = Block.byItem(stack.getItem()).defaultBlockState().getSoundType();
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.75f, 1.0f);
            if (!player.isCreative()) {
                stack.shrink(1);
                if (current != LiftBlockProperties.Bracket.NONE) {
                    player.getInventory().placeItemBackInInventory(itemForBracket(current));
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The casing and the bracket on a segment. */
    private static List<ItemStack> fittings(BlockState state) {
        List<ItemStack> items = new ArrayList<>();
        if (state.getValue(LiftBlockProperties.CASING).hasCasing()) {
            items.add(itemForCasing(state.getValue(LiftBlockProperties.CASING)));
        }
        if (hasBracket(state)) {
            items.add(itemForBracket(state.getValue(LiftBlockProperties.BRACKET)));
        }
        return items;
    }

    private static LiftBlockProperties.Bracket bracketFromItem(ItemStack stack) {
        return AllBlocks.WOODEN_BRACKET.isIn(stack) ? LiftBlockProperties.Bracket.WOODEN
                : AllBlocks.METAL_BRACKET.isIn(stack) ? LiftBlockProperties.Bracket.METAL : LiftBlockProperties.Bracket.NONE;
    }

    private static ItemStack itemForBracket(LiftBlockProperties.Bracket bracket) {
        return switch (bracket) {
            case WOODEN -> new ItemStack(AllBlocks.WOODEN_BRACKET.get());
            case METAL -> new ItemStack(AllBlocks.METAL_BRACKET.get());
            case NONE -> ItemStack.EMPTY;
        };
    }

    private static LiftBlockProperties.Casing casingFromItem(ItemStack stack) {
        if (AllBlocks.ANDESITE_CASING.isIn(stack)) {
            return LiftBlockProperties.Casing.ANDESITE;
        }
        if (AllBlocks.BRASS_CASING.isIn(stack)) {
            return LiftBlockProperties.Casing.BRASS;
        }
        if (AllBlocks.COPPER_CASING.isIn(stack)) {
            return LiftBlockProperties.Casing.COPPER;
        }
        if (AllBlocks.INDUSTRIAL_IRON_BLOCK.isIn(stack)) {
            return LiftBlockProperties.Casing.INDUSTRIAL_IRON;
        }
        if (AllBlocks.WEATHERED_IRON_BLOCK.isIn(stack)) {
            return LiftBlockProperties.Casing.WEATHERED_IRON;
        }
        if (AllBlocks.RAILWAY_CASING.isIn(stack)) {
            return LiftBlockProperties.Casing.RAILWAY;
        }
        return null;
    }

    private static ItemStack itemForCasing(LiftBlockProperties.Casing casing) {
        return switch (casing) {
            case ANDESITE -> new ItemStack(AllBlocks.ANDESITE_CASING.get());
            case BRASS -> new ItemStack(AllBlocks.BRASS_CASING.get());
            case COPPER -> new ItemStack(AllBlocks.COPPER_CASING.get());
            case INDUSTRIAL_IRON -> new ItemStack(AllBlocks.INDUSTRIAL_IRON_BLOCK.get());
            case WEATHERED_IRON -> new ItemStack(AllBlocks.WEATHERED_IRON_BLOCK.get());
            case RAILWAY -> new ItemStack(AllBlocks.RAILWAY_CASING.get());
            case NONE -> ItemStack.EMPTY;
        };
    }

    @Override
    public Class<ConveyorLiftBlockEntity> getBlockEntityClass() {
        return ConveyorLiftBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ConveyorLiftBlockEntity> getBlockEntityType() {
        return ConveyorLiftRegistry.CONVEYOR_LIFT_BE.get();
    }
}
