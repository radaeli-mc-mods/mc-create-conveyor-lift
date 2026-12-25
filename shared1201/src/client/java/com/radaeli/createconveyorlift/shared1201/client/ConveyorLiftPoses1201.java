package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.simibubi.create.content.logistics.FlapStuffs;
import dev.engine_room.flywheel.lib.transform.Affine;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.core.Direction;

/** Places the moving parts, for the renderer and the Flywheel visual alike. The models face north. */
final class ConveyorLiftPoses1201 {
    /** Hinge of the tray model. */
    private static final float SHELF_Y = 8.0f / 16.0f;
    private static final float SHELF_Z = 10.5f / 16.0f;

    private ConveyorLiftPoses1201() {
    }

    /** From the lower corner of the lift. */
    static <T extends Affine<T>> void tray(T transform, Direction track, ConveyorLiftCircuit.TrayPose pose) {
        face(transform, track)
                .translate(0.0f, pose.y(), pose.z())
                .rotateXDegrees(pose.angle())
                .translate(0.0f, -SHELF_Y, -SHELF_Z);
    }

    /** From the lower corner of the port. */
    static <T extends Affine<T>> void flap(T transform, Direction facing, int flap, float angle) {
        face(transform, facing)
                .translate(flap * ConveyorLiftCircuit.FLAP_STEP, ConveyorLiftCircuit.FLAP_Y, ConveyorLiftCircuit.FLAP_Z)
                .rotateXDegrees(angle)
                .translate(0.0f, -ConveyorLiftCircuit.FLAP_Y, -ConveyorLiftCircuit.FLAP_Z);
    }

    /** Flaps swing around the angle at which the cargo below holds them, and less the higher it lifts them. */
    static float flapAngle(LiftCurtain curtain, int flap, float partialTicks) {
        float lift = curtain.lift(partialTicks);
        return lift + FlapStuffs.flapAngle(curtain.swing(partialTicks), flap) * (1.0f - Math.abs(lift) / 90.0f);
    }

    private static <T extends Affine<T>> T face(T transform, Direction facing) {
        return transform.rotateYCenteredDegrees(AngleHelper.horizontalAngle(facing.getOpposite()));
    }
}
