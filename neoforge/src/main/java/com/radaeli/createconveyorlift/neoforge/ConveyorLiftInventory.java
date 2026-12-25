package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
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
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ConveyorLiftInventory {
    private final ConveyorLiftBlockEntity controller;
    private final List<TransportedItemStack> items = new ArrayList<>();
    private final List<TransportedItemStack> toInsert = new ArrayList<>();

    public ConveyorLiftInventory(ConveyorLiftBlockEntity controller) {
        this.controller = controller;
    }

    public List<TransportedItemStack> getItems() {
        return items;
    }

    public int getItemCount() {
        return items.size() + toInsert.size();
    }

    public void tick() {
        Level level = controller.getLevel();
        if (level == null) {
            return;
        }

        if (!toInsert.isEmpty()) {
            items.addAll(toInsert);
            toInsert.clear();
            controller.setChanged();
            controller.sendData();
        }

        float delta = controller.getLiftMovementSpeed();
        if (delta == 0.0f) {
            for (TransportedItemStack item : items) {
                item.prevBeltPosition = item.beltPosition;
                item.prevSideOffset = item.sideOffset;
            }
            return;
        }

        boolean movingUp = delta > 0.0f;
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, controller.getLiftHeight());
        float minPos = ConveyorLiftConfigValues.PORT_ENTRY_OFFSET;
        float maxPos = height - ConveyorLiftConfigValues.PORT_ENTRY_OFFSET;
        float exitThreshold = movingUp ? maxPos : minPos;

        // Sort front-to-back in direction of travel so backpressure propagates cleanly in one tick.
        items.sort(movingUp
                ? Comparator.comparingDouble((TransportedItemStack s) -> s.beltPosition).reversed()
                : Comparator.comparingDouble(s -> s.beltPosition));

        boolean dirty = false;
        float blockingAhead = movingUp ? Float.POSITIVE_INFINITY : Float.NEGATIVE_INFINITY;
        Iterator<TransportedItemStack> iterator = items.iterator();

        while (iterator.hasNext()) {
            TransportedItemStack current = iterator.next();
            current.prevBeltPosition = current.beltPosition;
            current.prevSideOffset = current.sideOffset;

            if (current.stack.isEmpty()) {
                iterator.remove();
                dirty = true;
                continue;
            }

            float nextPos = ConveyorLiftMath.clampAdvance(
                    current.beltPosition,
                    delta,
                    blockingAhead,
                    movingUp,
                    ConveyorLiftConfigValues.ITEM_SPACING
            );

            boolean reachedExit = movingUp ? (nextPos >= exitThreshold) : (nextPos <= exitThreshold);
            if (reachedExit) {
                nextPos = exitThreshold;
            }
            current.beltPosition = nextPos;

            if (reachedExit && !level.isClientSide) {
                ItemStack remainder = tryExportAtExit(level, current, movingUp);
                if (remainder.isEmpty()) {
                    iterator.remove();
                    dirty = true;
                    continue;
                } else if (remainder.getCount() != current.stack.getCount()) {
                    current.stack = remainder;
                    dirty = true;
                }
            }

            blockingAhead = current.beltPosition;
        }

        if (dirty && !level.isClientSide) {
            controller.setChanged();
            controller.sendData();
        }
    }

    private ItemStack tryExportAtExit(Level level, TransportedItemStack current, boolean movingUp) {
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, controller.getLiftHeight());
        BlockPos exitPos = movingUp
                ? controller.getBlockPos().above(height - 1)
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

    public void eject(Level level, TransportedItemStack transported, BlockPos exitPos, Direction exitFacing) {
        ItemStack stack = transported.stack.copy();
        if (stack.isEmpty()) {
            return;
        }
        float speed = Math.max(Math.abs(controller.getLiftMovementSpeed()), 0.125f);
        Vec3 dirVec = Vec3.atLowerCornerOf(exitFacing.getNormal());
        Vec3 spawnPos = Vec3.atCenterOf(exitPos).add(dirVec.scale(0.65));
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

    public boolean canInsertAtPort(boolean bottomPort) {
        float entryPos = portPosition(bottomPort);
        return ConveyorLiftMath.hasClearance(collectPositions(), entryPos, ConveyorLiftConfigValues.ITEM_SPACING);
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
        float entryPos = portPosition(bottomPort);
        copy.beltPosition = entryPos;
        copy.prevBeltPosition = entryPos;
        copy.sideOffset = 0.0f;
        copy.prevSideOffset = 0.0f;
        copy.insertedFrom = fromSide;
        toInsert.add(copy);
        controller.setChanged();
        controller.sendData();
        return ItemStack.EMPTY;
    }

    public ItemStack extractAtPort(boolean bottomPort, int maxAmount, boolean simulate) {
        if (maxAmount <= 0) {
            return ItemStack.EMPTY;
        }
        float portPos = portPosition(bottomPort);
        TransportedItemStack candidate = findNearestWithin(portPos, 0.65f);
        if (candidate == null || candidate.stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int take = Math.min(maxAmount, candidate.stack.getCount());
        ItemStack extracted = candidate.stack.copyWithCount(take);
        if (!simulate) {
            candidate.stack.shrink(take);
            if (candidate.stack.isEmpty()) {
                items.remove(candidate);
                toInsert.remove(candidate);
            }
            controller.setChanged();
            controller.sendData();
        }
        return extracted;
    }

    public void applyToEachWithin(float center, float radius, Function<TransportedItemStack, TransportedResult> callback) {
        boolean changed = false;
        List<TransportedItemStack> additions = new ArrayList<>();
        Iterator<TransportedItemStack> it = items.iterator();
        while (it.hasNext()) {
            TransportedItemStack stack = it.next();
            if (Math.abs(stack.beltPosition - center) > radius) {
                continue;
            }
            TransportedResult result = callback.apply(stack);
            if (result == null || result.didntChangeFrom(stack.stack)) {
                continue;
            }
            changed = true;
            if (result.hasHeldOutput()) {
                TransportedItemStack held = result.getHeldOutput();
                held.beltPosition = stack.beltPosition;
                held.prevBeltPosition = stack.prevBeltPosition;
                additions.add(held);
            }
            for (TransportedItemStack output : result.getOutputs()) {
                output.beltPosition = stack.beltPosition;
                output.prevBeltPosition = stack.prevBeltPosition;
                additions.add(output);
            }
            it.remove();
        }
        if (!additions.isEmpty()) {
            items.addAll(additions);
        }
        if (changed) {
            controller.setChanged();
            controller.sendData();
        }
    }

    public void ejectAll(Level level) {
        List<TransportedItemStack> all = new ArrayList<>(items);
        all.addAll(toInsert);
        items.clear();
        toInsert.clear();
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

    public CompoundTag write(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (TransportedItemStack item : items) {
            if (!item.stack.isEmpty()) {
                list.add(item.serializeNBT(registries));
            }
        }
        for (TransportedItemStack item : toInsert) {
            if (!item.stack.isEmpty()) {
                list.add(item.serializeNBT(registries));
            }
        }
        tag.put("Items", list);
        return tag;
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        items.clear();
        toInsert.clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            TransportedItemStack read = TransportedItemStack.read(list.getCompound(i), registries);
            if (!read.stack.isEmpty()) {
                items.add(read);
            }
        }
    }

    private float portPosition(boolean bottomPort) {
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, controller.getLiftHeight());
        return bottomPort
                ? ConveyorLiftConfigValues.PORT_ENTRY_OFFSET
                : height - ConveyorLiftConfigValues.PORT_ENTRY_OFFSET;
    }

    private float[] collectPositions() {
        float[] positions = new float[items.size() + toInsert.size()];
        int idx = 0;
        for (TransportedItemStack item : items) {
            positions[idx++] = item.beltPosition;
        }
        for (TransportedItemStack item : toInsert) {
            positions[idx++] = item.beltPosition;
        }
        return positions;
    }

    private TransportedItemStack findNearestWithin(float targetPos, float radius) {
        TransportedItemStack best = null;
        float bestDist = Float.MAX_VALUE;
        for (TransportedItemStack item : items) {
            float d = Math.abs(item.beltPosition - targetPos);
            if (d <= radius && d < bestDist) {
                bestDist = d;
                best = item;
            }
        }
        if (best != null) {
            return best;
        }
        for (TransportedItemStack item : toInsert) {
            float d = Math.abs(item.beltPosition - targetPos);
            if (d <= radius && d < bestDist) {
                bestDist = d;
                best = item;
            }
        }
        return best;
    }
}
