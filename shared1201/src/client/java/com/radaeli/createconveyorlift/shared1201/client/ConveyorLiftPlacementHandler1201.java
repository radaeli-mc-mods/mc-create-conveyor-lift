package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Previews a lift between the two clicks that place it, and lets the mouse wheel turn its ends. */
public final class ConveyorLiftPlacementHandler1201 {
    /** Particles as Create draws them for Belts: one try each pixel, of which one in ten shows up. */
    private static final float PARTICLE_STEP = 1.0f / 16.0f;
    private static final int PARTICLE_CHANCE = 10;
    private static final DustParticleOptions VALID = new DustParticleOptions(new Vector3f(0.3f, 0.9f, 0.5f), 1.0f);
    private static final DustParticleOptions INVALID = new DustParticleOptions(new Vector3f(0.9f, 0.3f, 0.5f), 1.0f);

    private static TurnSender turnSender = (start, facing) -> {
    };
    private static double scrolled;

    private ConveyorLiftPlacementHandler1201() {
    }

    /** Tells the server that the player turned an end. */
    @FunctionalInterface
    public interface TurnSender {
        void send(boolean start, Direction facing);
    }

    public static void setTurnSender(TurnSender sender) {
        turnSender = sender;
    }

    /** @param end where a click would put the second end, or null while no block is in reach */
    private record Placement(ItemStack stack, BlockPos start, Direction startFacing, BlockPos end, Direction endFacing) {
        /** Whether the second end is above or below the first one, even if a lift cannot be placed there. */
        boolean hasBothEnds() {
            return end != null && end.getX() == start.getX() && end.getZ() == start.getZ() && end.getY() != start.getY();
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Placement placement = currentPlacement(mc);
        if (placement == null) {
            scrolled = 0.0;
            return;
        }

        Level level = mc.level;
        ConveyorLiftBlock1201 block = (ConveyorLiftBlock1201) ((ConveyorLiftItem1201) placement.stack.getItem()).getBlock();
        BlockPos start = placement.start;
        BlockPos end = placement.end;
        if (!placement.hasBothEnds()) {
            ConveyorLiftGhost1201.showStart(block, start, placement.startFacing, ConveyorLiftItem1201.isColumnClear(level, start, 1));
            if (end != null) {
                spawnParticles(level, start, end.getY(), false);
            }
            return;
        }

        boolean upward = end.getY() > start.getY();
        BlockPos bottomPos = upward ? start : end;
        int height = Math.abs(end.getY() - start.getY()) + 1;
        ConveyorLiftMath.ColumnSpan span = ConveyorLiftMath.validateSpan(
                start.getX(), start.getY(), start.getZ(),
                end.getX(), end.getY(), end.getZ(),
                ConveyorLiftConfigValues.maxHeight()
        );
        boolean valid = span.valid() && ConveyorLiftItem1201.isColumnClear(level, bottomPos, height);
        ConveyorLiftGhost1201.show(block, bottomPos, height,
                upward ? placement.startFacing : placement.endFacing,
                upward ? placement.endFacing : placement.startFacing,
                valid);
        spawnParticles(level, start, end.getY(), valid);
    }

    /**
     * Turns the second end, or the first one while the player looks at it and the second one is not in sight.
     *
     * @return whether the scroll was used and must not change the selected slot
     */
    public static boolean onScroll(double delta) {
        Minecraft mc = Minecraft.getInstance();
        Placement placement = currentPlacement(mc);
        if (placement == null || delta == 0.0) {
            return false;
        }
        boolean start = !placement.hasBothEnds();
        if (start && !isLookingAtStart(mc, placement)) {
            return false;
        }

        if (scrolled != 0.0 && Math.signum(delta) != Math.signum(scrolled)) {
            scrolled = 0.0;
        }
        scrolled += delta;
        if (Math.abs(scrolled) >= 1.0) {
            Direction facing = start ? placement.startFacing : placement.endFacing;
            Direction turned = scrolled > 0.0 ? facing.getClockWise() : facing.getCounterClockWise();
            scrolled = 0.0;
            ConveyorLiftItem1201.turnPort(mc.player, start, turned);
            turnSender.send(start, turned);
        }
        return true;
    }

    private static Placement currentPlacement(Minecraft mc) {
        LocalPlayer player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || mc.screen != null) {
            return null;
        }
        ItemStack stack = ConveyorLiftItem1201.findHeldLift(player);
        if (!ConveyorLiftItem1201.hasPendingStart(stack)) {
            return null;
        }

        BlockPos end = null;
        Direction endFacing = null;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos clicked = hit.getBlockPos();
            end = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
            endFacing = ConveyorLiftItem1201.getEndFacing(stack, level, clicked, hit.getDirection(), player);
        }
        return new Placement(stack, ConveyorLiftItem1201.getPendingStartPos(stack),
                ConveyorLiftItem1201.getPendingStartFacing(stack), end, endFacing);
    }

    private static boolean isLookingAtStart(Minecraft mc, Placement placement) {
        if (placement.start.equals(placement.end)) {
            return true;
        }
        return mc.hitResult != null
                && new AABB(placement.start).clip(mc.player.getEyePosition(), mc.hitResult.getLocation()).isPresent();
    }

    private static void spawnParticles(Level level, BlockPos start, int endY, boolean valid) {
        int length = Math.abs(endY - start.getY());
        if (length > ConveyorLiftConfigValues.maxHeight() + 16) {
            return;
        }
        int direction = Integer.signum(endY - start.getY());
        Vec3 origin = Vec3.atCenterOf(start);
        for (float f = 0.0f; f < length; f += PARTICLE_STEP) {
            if (level.random.nextInt(PARTICLE_CHANCE) == 0) {
                level.addParticle(valid ? VALID : INVALID, origin.x, origin.y + direction * f, origin.z, 0.0, 0.0, 0.0);
            }
        }
    }
}
