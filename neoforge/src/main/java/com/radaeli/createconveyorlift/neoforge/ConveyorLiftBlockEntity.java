package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ConveyorLiftBlockEntity extends KineticBlockEntity {
    /** Ticks after loading until every neighbour has joined its kinetic network. */
    private static final int KINETICS_CHECK_DELAY = 10;
    private BlockPos controller;
    private int liftHeight = ConveyorLiftConfigValues.MIN_HEIGHT;
    private int index = 0;
    private ConveyorLiftInventory inventory;
    private boolean refitted;
    private int ticksSinceLoad;

    public ConveyorLiftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.controller = pos;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new DirectBeltInputBehaviour(this)
                .onlyInsertWhen(this::canAcceptDirectBeltInput)
                .considerOccupiedWhen(side -> isOccupiedForInput())
                .setInsertionHandler(this::handleDirectBeltInsertion));
        behaviours.add(new TransportedItemStackHandlerBehaviour(this, this::applyToItemsAtSegment)
                .withStackPlacement(this::getWorldPositionOf));
    }

    @Override
    public void tick() {
        super.tick();
        if (isController()) {
            if (!refitted && !level.isClientSide) {
                refitted = true;
                ConveyorLiftBlock.refit(level, worldPosition, liftHeight);
            }
            if (!level.isClientSide && ticksSinceLoad < KINETICS_CHECK_DELAY && ++ticksSinceLoad == KINETICS_CHECK_DELAY && hasStaleTop()) {
                ConveyorLiftBlock.reattachMultiblockKinetics(level, worldPosition);
            }
            getInventory().tick();
        }
    }

    public void configureMultiblock(BlockPos controllerPos, int height, int segmentIndex) {
        this.controller = controllerPos.immutable();
        this.liftHeight = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, height);
        this.index = Math.max(0, segmentIndex);
        if (isController() && inventory == null) {
            inventory = new ConveyorLiftInventory(this);
        }
        setChanged();
        sendData();
    }

    public BlockPos getControllerPos() {
        return controller == null ? worldPosition : controller;
    }

    public boolean isController() {
        return getControllerPos().equals(worldPosition);
    }

    public ConveyorLiftBlockEntity getControllerBE() {
        if (isController()) {
            return this;
        }
        if (level == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(getControllerPos());
        return be instanceof ConveyorLiftBlockEntity lift ? lift : null;
    }

    public int getLiftHeight() {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        return ctrl != null ? ctrl.liftHeight : liftHeight;
    }

    public int getSegmentIndex() {
        return index;
    }

    public LiftBlockProperties.Part getPart() {
        BlockState state = getBlockState();
        if (state.hasProperty(LiftBlockProperties.PART)) {
            return state.getValue(LiftBlockProperties.PART);
        }
        return LiftBlockProperties.Part.BOTTOM;
    }

    public boolean isPort() {
        return getPart().isPort();
    }

    public boolean isBottomPort() {
        return getPart() == LiftBlockProperties.Part.BOTTOM;
    }

    public Direction getPortFacing() {
        BlockState state = getBlockState();
        if (state.hasProperty(ConveyorLiftBlock.FACING)) {
            return state.getValue(ConveyorLiftBlock.FACING);
        }
        return Direction.NORTH;
    }

    /** Facing of either mouth of the lift, for its controller. */
    public Direction getPortFacing(boolean bottomPort) {
        if (!bottomPort && level != null) {
            BlockState top = level.getBlockState(worldPosition.above(getLiftHeight() - 1));
            if (top.getBlock() instanceof ConveyorLiftBlock) {
                return top.getValue(ConveyorLiftBlock.FACING);
            }
        }
        return getPortFacing();
    }

    public ConveyorLiftInventory getInventory() {
        if (!isController()) {
            ConveyorLiftBlockEntity ctrl = getControllerBE();
            if (ctrl != null) {
                return ctrl.getInventory();
            }
        }
        if (inventory == null) {
            inventory = new ConveyorLiftInventory(this);
        }
        return inventory;
    }

    /**
     * Signed vertical movement speed in blocks/tick (> 0 moves UP, < 0 moves DOWN, 0 is idle).
     */
    public float getLiftMovementSpeed() {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null) {
            return 0.0f;
        }
        float rpm = ctrl.getSpeed();
        if (rpm == 0.0f) {
            return 0.0f;
        }
        Direction bottomFacing = ctrl.getPortFacing();
        return ConveyorLiftMath.directionAwareLiftSpeed(rpm, bottomFacing.get2DDataValue());
    }

    public boolean isMovingUp() {
        return getLiftMovementSpeed() > 0.0f;
    }

    public boolean isMovingDown() {
        return getLiftMovementSpeed() < 0.0f;
    }

    public boolean isActiveInputPort() {
        if (!isPort()) {
            return false;
        }
        float speed = getLiftMovementSpeed();
        if (speed == 0.0f) {
            return false;
        }
        return isBottomPort() ? (speed > 0.0f) : (speed < 0.0f);
    }

    public boolean isActiveOutputPort() {
        if (!isPort()) {
            return false;
        }
        float speed = getLiftMovementSpeed();
        if (speed == 0.0f) {
            return false;
        }
        return isBottomPort() ? (speed < 0.0f) : (speed > 0.0f);
    }

    /** Belts pass their cargo in on any side, except against the cargo that comes out of a mouth. */
    private boolean canAcceptDirectBeltInput(Direction movementSide) {
        if (getLiftMovementSpeed() == 0.0f || movementSide == Direction.UP) {
            return false;
        }
        boolean throughMouth = isPort() && movementSide == getPortFacing().getOpposite();
        return !throughMouth || isActiveInputPort();
    }

    private boolean isOccupiedForInput() {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null) {
            return true;
        }
        return !ctrl.getInventory().canInsertAt(index);
    }

    private ItemStack handleDirectBeltInsertion(TransportedItemStack transported, Direction side, boolean simulate) {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null || !canAcceptDirectBeltInput(side)) {
            return transported.stack;
        }
        return ctrl.getInventory().tryInsertAt(index, transported, side, simulate);
    }

    private void applyToItemsAtSegment(float maxDistanceFromCenter,
                                       java.util.function.Function<TransportedItemStack, TransportedItemStackHandlerBehaviour.TransportedResult> callback) {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null) {
            return;
        }
        float segmentCenter = index + 0.5f;
        ctrl.getInventory().applyToEachWithin(segmentCenter, maxDistanceFromCenter, callback);
    }

    private Vec3 getWorldPositionOf(TransportedItemStack transported) {
        return Vec3.atLowerCornerOf(getControllerPos()).add(getInventory().cargoPosition(transported, 1.0f));
    }

    // --- Kinetic propagation ---

    @Override
    public float calculateStressApplied() {
        float impact = (float) ConveyorLiftConfigValues.stressImpact();
        this.lastStressApplied = impact;
        return impact;
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        if (index > 0) {
            neighbours.add(worldPosition.below());
        }
        if (index < getLiftHeight() - 1) {
            neighbours.add(worldPosition.above());
        }
        return neighbours;
    }

    @Override
    public boolean isCustomConnection(KineticBlockEntity other, BlockState state, BlockState otherState) {
        return other instanceof ConveyorLiftBlockEntity otherLift && isAdjacentSameLift(otherLift);
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
                                     BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        if (connectedViaAxes || !(target instanceof ConveyorLiftBlockEntity targetLift)) {
            return 0.0f;
        }
        if (!isAdjacentSameLift(targetLift)) {
            return 0.0f;
        }
        boolean crossesTop = getPart() == LiftBlockProperties.Part.TOP || targetLift.getPart() == LiftBlockProperties.Part.TOP;
        if (!crossesTop) {
            return 1.0f;
        }
        return topRotationModifier();
    }

    /** How the shaft of the top port turns, against the segments below it. */
    private float topRotationModifier() {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null) {
            return 1.0f;
        }
        return ConveyorLiftMath.portPropagationModifier(ctrl.getPortFacing(true).get2DDataValue(), ctrl.getPortFacing(false).get2DDataValue());
    }

    /** Create breaks blocks that turn against each other. The controller sorts out a lift that was saved like that. */
    @Override
    public void attachKinetics() {
        if (hasStaleTop()) {
            updateSpeed = false;
            return;
        }
        super.attachKinetics();
    }

    /** Whether the top shaft still turns the way it did in earlier versions, which was the wrong one. */
    private boolean hasStaleTop() {
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (level == null || ctrl == null) {
            return false;
        }
        BlockPos topPos = ctrl.getBlockPos().above(ctrl.getLiftHeight() - 1);
        return level.getBlockEntity(topPos) instanceof ConveyorLiftBlockEntity top
                && level.getBlockEntity(topPos.below()) instanceof ConveyorLiftBlockEntity below
                && top.getTheoreticalSpeed() * below.getTheoreticalSpeed() * topRotationModifier() < 0.0f;
    }

    private boolean isAdjacentSameLift(ConveyorLiftBlockEntity other) {
        return getControllerPos().equals(other.getControllerPos())
                && Math.abs(this.index - other.index) == 1
                && this.worldPosition.getX() == other.worldPosition.getX()
                && this.worldPosition.getZ() == other.worldPosition.getZ();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        AABB box = super.createRenderBoundingBox();
        if (isController()) {
            box = box.expandTowards(0, getLiftHeight() - 1, 0);
        }
        return isPort() ? box.inflate(1.0) : box;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        ConveyorLiftBlockEntity ctrl = getControllerBE();
        if (ctrl == null) {
            return true;
        }
        tooltip.add(Component.literal("    ").append(Component.translatable("create_conveyor_lift.goggles.header")
                .withStyle(ChatFormatting.WHITE)));
        float moveSpeed = ctrl.getLiftMovementSpeed();
        String dirKey = moveSpeed > 0.0f
                ? "create_conveyor_lift.goggles.direction_up"
                : (moveSpeed < 0.0f ? "create_conveyor_lift.goggles.direction_down" : "create_conveyor_lift.goggles.idle");
        tooltip.add(Component.literal("    ").append(Component.translatable(dirKey).withStyle(ChatFormatting.AQUA)));
        tooltip.add(Component.literal("    ").append(Component.translatable("create_conveyor_lift.goggles.height", ctrl.getLiftHeight())
                .withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.literal("    ").append(Component.translatable("create_conveyor_lift.goggles.items", ctrl.getInventory().getItemCount())
                .withStyle(ChatFormatting.GRAY)));
        return true;
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.put("Controller", NbtUtils.writeBlockPos(getControllerPos()));
        compound.putInt("Height", liftHeight);
        compound.putInt("Index", index);
        if (isController()) {
            compound.put("Inventory", getInventory().write(registries));
        }
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        ticksSinceLoad = 0;
        controller = NbtUtils.readBlockPos(compound, "Controller").orElse(worldPosition);
        liftHeight = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, compound.getInt("Height"));
        index = Math.max(0, compound.getInt("Index"));
        if (isController() && compound.contains("Inventory")) {
            getInventory().read(compound.getCompound("Inventory"), registries);
        }
    }
}
