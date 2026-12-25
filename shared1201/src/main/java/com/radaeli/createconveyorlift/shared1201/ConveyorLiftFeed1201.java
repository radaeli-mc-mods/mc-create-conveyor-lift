package com.radaeli.createconveyorlift.shared1201;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Looks along the belt that feeds a lift. */
final class ConveyorLiftFeed1201 {
    /** Distance from its end at which a belt hands items over, see BeltInventory.Ending.INSERT. */
    private static final float HANDOVER = 0.25f;

    private ConveyorLiftFeed1201() {
    }

    /** @return ticks until the next item stands in the mouth, at least 1, or infinite if no belt is bringing one */
    static float ticksUntilEntry(Level level, BlockPos entry, Direction mouth) {
        BeltBlockEntity segment = BeltHelper.getSegmentBE(level, entry.relative(mouth));
        BeltBlockEntity belt = segment == null ? null : segment.getControllerBE();
        if (belt == null || segment.getMovementFacing() != mouth.getOpposite()) {
            return Float.POSITIVE_INFINITY;
        }
        float speed = belt.getDirectionAwareBeltMovementSpeed();
        boolean forward = speed > 0.0f;
        if (speed == 0.0f || segment.index != (forward ? belt.beltLength - 1 : 0)) {
            return Float.POSITIVE_INFINITY;
        }

        TransportedItemStack next = null;
        float distance = Float.POSITIVE_INFINITY;
        for (TransportedItemStack item : belt.getInventory().getTransportedItems()) {
            float left = (forward ? belt.beltLength - item.beltPosition : item.beltPosition) - HANDOVER;
            if (left < distance) {
                distance = left;
                next = item;
            }
        }
        // An item that stands still before the end is being held, for example by a Deployer.
        if (next == null || distance > 0.001f && next.beltPosition == next.prevBeltPosition) {
            return Float.POSITIVE_INFINITY;
        }
        // Rounded up past float errors: a tray that comes a tick late still takes the item, an early one misses it.
        return Math.max(1.0f, (float) Math.ceil(distance / Math.abs(speed) + 0.01f));
    }
}
