package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Cargo of a lift and the motion of the loop of trays that carries it.
 * <p>
 * Cargo either rides a tray or stands in a mouth: in the entry until a tray picks it up, in the exit until
 * something takes it. While the exit is taken, the loop stops before the next cargo runs into it, so
 * cargo never leaves its tray. Both sides run the same motion, but only the server hands cargo over and
 * sets the pace at which trays meet the cargo that comes in.
 */
public class ConveyorLiftInventory {
    private static final float ENTRY_CLEARANCE = 0.5f;
    private static final float SAME_TRAY = 0.25f;
    private static final float PACKAGE_HEIGHT = 9.0f;
    private static final float BLOCK_HEIGHT = 4.0f;
    private static final float CORRECTION_DECAY = 0.7f;
    /** How far the trays of a client may drift before it is told about a new pace, a quarter of a pixel. */
    private static final float MAX_DRIFT = 1.0f / 64.0f;

    private final ConveyorLiftBlockEntity controller;
    /** Cargo that stands in a mouth has a side offset of 1, cargo on a tray has none. */
    private final List<TransportedItemStack> items = new ArrayList<>();
    private final LiftCurtain bottomCurtain = new LiftCurtain();
    private final LiftCurtain topCurtain = new LiftCurtain();

    private float phase;
    private float step;
    private boolean stalled;
    private float pace = 1.0f;

    // Server only: trays taken by cargo less the ones that passed since at the normal speed, and what clients know.
    private float owed;
    private float sentPace = 1.0f;
    private float drift;

    // Client only: how far the trays are drawn from where the server says they are.
    private boolean synced;
    private float correction;
    private float prevCorrection;

    public ConveyorLiftInventory(ConveyorLiftBlockEntity controller) {
        this.controller = controller;
    }

    public List<TransportedItemStack> getItems() {
        return items;
    }

    public int getItemCount() {
        return items.size();
    }

    // --- Motion ---

    public void tick() {
        Level level = controller.getLevel();
        if (level == null) {
            return;
        }
        for (TransportedItemStack item : items) {
            item.prevBeltPosition = item.beltPosition;
            item.prevSideOffset = item.sideOffset;
        }
        step = 0.0f;
        float speed = controller.getLiftMovementSpeed();
        if (speed != 0.0f) {
            if (!level.isClientSide) {
                updatePace(level, speed);
            }
            move(level, speed * pace);
        }
        if (level.isClientSide) {
            prevCorrection = correction;
            correction = Math.abs(correction) < 0.001f ? 0.0f : correction * CORRECTION_DECAY;
            bottomCurtain.tick(curtainLift(true, speed));
            topCurtain.tick(curtainLift(false, speed));
        }
    }

    /** Trays hurry or hold back a little, so that one reaches the entry together with the next cargo. */
    private void updatePace(Level level, float speed) {
        boolean up = speed > 0.0f;
        BlockPos entry = up ? controller.getBlockPos() : controller.getBlockPos().above(height() - 1);
        float ticks = cargoInMouth(up) != null ? 0.0f
                : ConveyorLiftFeed.ticksUntilEntry(level, entry, controller.getPortFacing(up));
        float tray = 1.0f - ConveyorLiftCircuit.pastEntry(phase, up);
        pace = ConveyorLiftCircuit.pace(tray, ticks, Math.abs(speed), owed);
        owed = Math.max(0.0f, owed - Math.abs(speed));
        drift += (pace - sentPace) * speed;
        if (Math.abs(drift) > MAX_DRIFT) {
            changed();
        }
    }

    private void move(Level level, float speed) {
        boolean up = speed > 0.0f;
        boolean client = level.isClientSide;
        int height = height();
        boolean sync = !client && exportFromMouth(level, up);

        // The client only trusts the server about a blocked exit: what it still sees there may be on its way out.
        boolean exitTaken = client ? stalled : cargoInMouth(!up) != null;
        float exit = portPosition(!up);
        float limit = Math.abs(speed);
        List<TransportedItemStack> riding = new ArrayList<>(items);
        riding.removeIf(ConveyorLiftInventory::isInMouth);
        riding.sort(Comparator.comparingDouble(item -> Math.abs(exit - item.beltPosition)));
        TransportedItemStack leaving = null;
        for (TransportedItemStack item : riding) {
            float left = Math.abs(exit - item.beltPosition);
            if (exitTaken) {
                limit = Mth.clamp(left - ConveyorLiftCircuit.MOUTH_GAP, 0.0f, limit);
                break;
            }
            if (leaving != null) {
                limit = Math.min(limit, left);
                break;
            }
            if (left > limit) {
                break;
            }
            leaving = item;
        }
        if (!client) {
            boolean nowStalled = exitTaken && limit < Math.abs(speed);
            sync |= nowStalled != stalled;
            stalled = nowStalled;
        }

        step = up ? limit : -limit;
        phase = ConveyorLiftCircuit.wrapPhase(phase + step);
        for (TransportedItemStack item : riding) {
            if (item == leaving) {
                item.beltPosition = exit;
                item.sideOffset = 1.0f;
            } else {
                item.beltPosition += step;
            }
        }
        boardWaitingCargo(up, riding);

        if (sync) {
            changed();
        }
    }

    private void boardWaitingCargo(boolean up, List<TransportedItemStack> riding) {
        TransportedItemStack waiting = cargoInMouth(up);
        float tray = ConveyorLiftCircuit.trayAtEntry(phase, step, height());
        if (waiting == null || Float.isNaN(tray)) {
            return;
        }
        for (TransportedItemStack item : riding) {
            if (Math.abs(item.beltPosition - tray) < SAME_TRAY) {
                return;
            }
        }
        waiting.beltPosition = tray;
        waiting.sideOffset = 0.0f;
        owed += 1.0f;
    }

    /** @return whether any cargo left */
    private boolean exportFromMouth(Level level, boolean up) {
        TransportedItemStack cargo = cargoInMouth(!up);
        if (cargo == null) {
            return false;
        }
        ItemStack remainder = tryExportAtExit(level, cargo, up);
        if (!remainder.isEmpty() && remainder.getCount() == cargo.stack.getCount()) {
            return false;
        }
        if (remainder.isEmpty()) {
            items.remove(cargo);
        } else {
            cargo.stack = remainder;
        }
        curtain(!up).push(false);
        return true;
    }

    private ItemStack tryExportAtExit(Level level, TransportedItemStack current, boolean movingUp) {
        BlockPos exitPos = movingUp
                ? controller.getBlockPos().above(height() - 1)
                : controller.getBlockPos();
        BlockState exitState = level.getBlockState(exitPos);
        if (!(exitState.getBlock() instanceof ConveyorLiftBlock)) {
            return current.stack;
        }

        Direction exitFacing = exitState.getValue(ConveyorLiftBlock.FACING);
        BlockPos targetPos = exitPos.relative(exitFacing);
        BlockState targetState = level.getBlockState(targetPos);

        // 1. Adjacent Create Funnel facing the lift exit (checked before generic DirectBeltInputBehaviour,
        //    since wall-mounted Funnels accept horizontal insertion via AbstractFunnelBlock#tryInsert)
        if (AbstractFunnelBlock.isFunnel(targetState)) {
            Direction funnelFacing = AbstractFunnelBlock.getFunnelFacing(targetState);
            boolean extracting = targetState.hasProperty(FunnelBlock.EXTRACTING)
                    && targetState.getValue(FunnelBlock.EXTRACTING);
            boolean powered = targetState.hasProperty(FunnelBlock.POWERED)
                    && targetState.getValue(FunnelBlock.POWERED);
            if (!extracting && !powered && funnelFacing == exitFacing.getOpposite()) {
                return AbstractFunnelBlock.tryInsert(level, targetPos, current.stack.copy(), false);
            }
            return current.stack;
        }

        // 2. Direct Create Belt/Depot/Chute/Weighted Ejector/Lift handoff
        DirectBeltInputBehaviour directInput = BlockEntityBehaviour.get(level, targetPos, DirectBeltInputBehaviour.TYPE);
        if (directInput != null) {
            if (directInput.canInsertFromSide(exitFacing) && !directInput.isOccupied(exitFacing)) {
                TransportedItemStack outgoing = current.copy();
                outgoing.beltPosition = 0.0f;
                outgoing.prevBeltPosition = 0.0f;
                outgoing.sideOffset = 0.0f;
                outgoing.prevSideOffset = 0.0f;
                outgoing.insertedFrom = exitFacing;
                return directInput.handleInsertion(outgoing, exitFacing, false);
            }
            return current.stack;
        }

        // 3. Open air -> eject out of the mouth (PackageEntity for packages, ItemEntity otherwise)
        if (targetState.getCollisionShape(level, targetPos).isEmpty()) {
            eject(level, current, exitPos, exitFacing);
            return ItemStack.EMPTY;
        }

        // 4. Solid block without receiver -> stall safely (backpressure)
        return current.stack;
    }

    private void eject(Level level, TransportedItemStack transported, BlockPos exitPos, Direction exitFacing) {
        ItemStack stack = transported.stack.copy();
        if (stack.isEmpty()) {
            return;
        }
        float speed = Math.max(Math.abs(controller.getLiftMovementSpeed()), 0.125f);
        Vec3 dirVec = Vec3.atLowerCornerOf(exitFacing.getNormal());
        float surface = ConveyorLiftCircuit.cargoSurface(portPosition(true));
        Vec3 spawnPos = Vec3.atBottomCenterOf(exitPos).add(dirVec.scale(0.65)).add(0.0, surface, 0.0);
        Vec3 motion = dirVec.scale(speed).add(0.0, 0.08, 0.0);

        if (PackageItem.isPackage(stack)) {
            PackageEntity packageEntity = PackageEntity.fromItemStack(level, spawnPos, stack);
            packageEntity.setDeltaMovement(motion);
            level.addFreshEntity(packageEntity);
        } else {
            ItemEntity itemEntity = new ItemEntity(level, spawnPos.x, spawnPos.y, spawnPos.z, stack);
            itemEntity.setDeltaMovement(motion);
            itemEntity.setDefaultPickUpDelay();
            level.addFreshEntity(itemEntity);
        }
    }

    // --- Ports ---

    public boolean canInsertAtPort(boolean bottomPort) {
        float port = portPosition(bottomPort);
        for (TransportedItemStack item : items) {
            if (Math.abs(item.beltPosition - port) < ENTRY_CLEARANCE) {
                return false;
            }
        }
        return true;
    }

    public ItemStack tryInsertAtPort(boolean bottomPort, TransportedItemStack incoming, Direction fromSide, boolean simulate) {
        if (incoming == null || incoming.stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!canInsertAtPort(bottomPort)) {
            return incoming.stack;
        }
        if (simulate) {
            return ItemStack.EMPTY;
        }
        TransportedItemStack copy = incoming.copy();
        copy.beltPosition = portPosition(bottomPort);
        copy.prevBeltPosition = copy.beltPosition;
        copy.sideOffset = 1.0f;
        copy.prevSideOffset = 1.0f;
        copy.insertedFrom = fromSide;
        items.add(copy);
        if (fromSide == controller.getPortFacing(bottomPort).getOpposite()) {
            curtain(bottomPort).push(true);
        }
        changed();
        return ItemStack.EMPTY;
    }

    public ItemStack extractAtPort(boolean bottomPort, int maxAmount, boolean simulate) {
        ItemStack extracted = extractNear(portPosition(bottomPort), 0.65f, maxAmount, simulate);
        if (!simulate && !extracted.isEmpty()) {
            curtain(bottomPort).push(false);
            changed();
        }
        return extracted;
    }

    // --- Segments. Like a Belt, each one takes and gives cargo on its own. ---

    public boolean canInsertAt(int segment) {
        if (isPort(segment)) {
            return canInsertAtPort(segment == 0);
        }
        float tray = ConveyorLiftCircuit.trayAtSegment(phase, segment);
        for (TransportedItemStack item : items) {
            if (Math.abs(item.beltPosition - tray) < SAME_TRAY) {
                return false;
            }
        }
        return true;
    }

    /** Puts cargo on the tray that passes a segment, or in the mouth of a port. */
    public ItemStack tryInsertAt(int segment, TransportedItemStack incoming, Direction fromSide, boolean simulate) {
        if (isPort(segment)) {
            return tryInsertAtPort(segment == 0, incoming, fromSide, simulate);
        }
        if (!canInsertAt(segment)) {
            return incoming.stack;
        }
        if (!simulate) {
            TransportedItemStack copy = incoming.copy();
            copy.beltPosition = ConveyorLiftCircuit.trayAtSegment(phase, segment);
            copy.prevBeltPosition = copy.beltPosition;
            copy.sideOffset = 0.0f;
            copy.prevSideOffset = 0.0f;
            copy.insertedFrom = fromSide;
            items.add(copy);
            changed();
        }
        return ItemStack.EMPTY;
    }

    public ItemStack extractAt(int segment, int maxAmount, boolean simulate) {
        if (isPort(segment)) {
            return extractAtPort(segment == 0, maxAmount, simulate);
        }
        return extractNear(segment + ConveyorLiftConfigValues.PORT_ENTRY_OFFSET, 0.5f, maxAmount, simulate);
    }

    private boolean isPort(int segment) {
        return segment == 0 || segment == height() - 1;
    }

    private ItemStack extractNear(float position, float reach, int maxAmount, boolean simulate) {
        TransportedItemStack candidate = maxAmount <= 0 ? null : findNearestWithin(position, reach);
        if (candidate == null || candidate.stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int take = Math.min(maxAmount, candidate.stack.getCount());
        ItemStack extracted = candidate.stack.copyWithCount(take);
        if (!simulate) {
            candidate.stack.shrink(take);
            if (candidate.stack.isEmpty()) {
                items.remove(candidate);
            }
            changed();
        }
        return extracted;
    }

    public void applyToEachWithin(float center, float radius, Function<TransportedItemStack, TransportedResult> callback) {
        boolean changed = false;
        for (TransportedItemStack stack : List.copyOf(items)) {
            if (Math.abs(stack.beltPosition - center) > radius) {
                continue;
            }
            TransportedResult result = callback.apply(stack);
            if (result == null || result.didntChangeFrom(stack.stack)) {
                continue;
            }
            changed = true;
            items.remove(stack);
            if (result.hasHeldOutput()) {
                addInPlaceOf(stack, result.getHeldOutput());
            }
            for (TransportedItemStack output : result.getOutputs()) {
                addInPlaceOf(stack, output);
            }
        }
        if (changed) {
            changed();
        }
    }

    private void addInPlaceOf(TransportedItemStack source, TransportedItemStack output) {
        if (output.stack.isEmpty()) {
            return;
        }
        output.beltPosition = source.beltPosition;
        output.prevBeltPosition = source.prevBeltPosition;
        output.sideOffset = source.sideOffset;
        output.prevSideOffset = source.prevSideOffset;
        items.add(output);
    }

    public void ejectAll(Level level) {
        List<TransportedItemStack> all = List.copyOf(items);
        items.clear();
        BlockPos base = controller.getBlockPos();
        for (TransportedItemStack item : all) {
            if (item.stack.isEmpty()) {
                continue;
            }
            double y = base.getY() + Math.max(0.5, item.beltPosition);
            if (PackageItem.isPackage(item.stack)) {
                PackageEntity pkg = PackageEntity.fromItemStack(
                        level,
                        new Vec3(base.getX() + 0.5, y, base.getZ() + 0.5),
                        item.stack.copy()
                );
                level.addFreshEntity(pkg);
            } else {
                Containers.dropItemStack(level, base.getX() + 0.5, y, base.getZ() + 0.5, item.stack.copy());
            }
        }
    }

    // --- Rendering ---

    /** Offset of the loop of trays, already smoothed between ticks and after corrections by the server. */
    public float trayPhase(float partialTicks) {
        return phase - step * (1.0f - partialTicks) + correction(partialTicks);
    }

    public LiftCurtain curtain(boolean bottomPort) {
        return bottomPort ? bottomCurtain : topCurtain;
    }

    /** Point below the cargo, on the surface it rests on, relative to the lower corner of the lift. */
    public Vec3 cargoPosition(TransportedItemStack item, float partialTicks) {
        int height = height();
        float position = Mth.lerp(partialTicks, item.prevBeltPosition, item.beltPosition);
        if (!isInMouth(item)) {
            position += correction(partialTicks);
        }
        Vec3 offset = Vec3.atLowerCornerOf(controller.getPortFacing().getNormal())
                .scale(0.5 - ConveyorLiftCircuit.CARGO_Z);
        float slide = ConveyorLiftCircuit.mouthSlide(position, height);
        if (slide > 0.0f) {
            Direction port = controller.getPortFacing(!ConveyorLiftCircuit.isNearTop(position, height));
            offset = offset.lerp(Vec3.atLowerCornerOf(port.getNormal()).scale(0.5 - ConveyorLiftCircuit.MOUTH_Z), slide);
        }
        return offset.add(0.5, ConveyorLiftCircuit.cargoSurface(position), 0.5);
    }

    private float correction(float partialTicks) {
        return Mth.lerp(partialTicks, prevCorrection, correction);
    }

    /** Angle at which the curtain rests on the cargo below it, towards the side the cargo moves to. */
    private float curtainLift(boolean bottomPort, float speed) {
        int height = height();
        float lift = 0.0f;
        for (TransportedItemStack item : items) {
            if (ConveyorLiftCircuit.isNearTop(item.beltPosition, height) == bottomPort) {
                continue;
            }
            float cargoHeight = PackageItem.isPackage(item.stack) ? PACKAGE_HEIGHT
                    : item.stack.getItem() instanceof BlockItem ? BLOCK_HEIGHT : 0.0f;
            lift = Math.max(lift, ConveyorLiftCircuit.flapRestAngle(cargoHeight)
                    * ConveyorLiftCircuit.mouthSlide(item.beltPosition, height));
        }
        boolean exit = bottomPort ? speed < 0.0f : speed > 0.0f;
        return exit ? lift : -lift;
    }

    // --- Data ---

    public CompoundTag write(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (TransportedItemStack item : items) {
            if (!item.stack.isEmpty()) {
                list.add(item.serializeNBT(registries));
            }
        }
        tag.put("Items", list);
        tag.putFloat("Phase", phase);
        tag.putFloat("Step", step);
        tag.putBoolean("Stalled", stalled);
        tag.putFloat("Pace", pace);
        tag.putInt("BottomCurtain", bottomCurtain.pushes());
        tag.putInt("TopCurtain", topCurtain.pushes());
        return tag;
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        float shown = trayPhase(1.0f);
        items.clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            TransportedItemStack read = TransportedItemStack.read(list.getCompound(i), registries);
            if (!read.stack.isEmpty()) {
                items.add(read);
            }
        }
        phase = tag.getFloat("Phase");
        step = tag.getFloat("Step");
        stalled = tag.getBoolean("Stalled");
        pace = tag.getFloat("Pace");

        Level level = controller.getLevel();
        boolean animate = synced && level != null && level.isClientSide;
        correction = animate ? ConveyorLiftCircuit.phaseDifference(phase, shown) : 0.0f;
        prevCorrection = correction;
        readCurtain(bottomCurtain, tag.getInt("BottomCurtain"), controller.getBlockPos(), animate);
        readCurtain(topCurtain, tag.getInt("TopCurtain"), controller.getBlockPos().above(height() - 1), animate);
        synced = true;
    }

    private void readCurtain(LiftCurtain curtain, int pushes, BlockPos port, boolean animate) {
        if (!animate) {
            curtain.restore(pushes);
        } else if (curtain.follow(pushes)) {
            AllSoundEvents.FUNNEL_FLAP.playAt(controller.getLevel(), port, 1.0f, 1.0f, true);
        }
    }

    private void changed() {
        sentPace = pace;
        drift = 0.0f;
        controller.setChanged();
        controller.sendData();
    }

    // --- Helpers ---

    private int height() {
        return Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, controller.getLiftHeight());
    }

    private float portPosition(boolean bottomPort) {
        return ConveyorLiftCircuit.portPosition(bottomPort, height());
    }

    private static boolean isInMouth(TransportedItemStack item) {
        return item.sideOffset != 0.0f;
    }

    private TransportedItemStack cargoInMouth(boolean bottomPort) {
        for (TransportedItemStack item : items) {
            if (isInMouth(item) && ConveyorLiftCircuit.isNearTop(item.beltPosition, height()) != bottomPort) {
                return item;
            }
        }
        return null;
    }

    private TransportedItemStack findNearestWithin(float targetPos, float radius) {
        TransportedItemStack best = null;
        float bestDistance = radius;
        for (TransportedItemStack item : items) {
            float distance = Math.abs(item.beltPosition - targetPos);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = item;
            }
        }
        return best;
    }
}
