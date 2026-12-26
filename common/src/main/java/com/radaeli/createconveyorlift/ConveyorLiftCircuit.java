package com.radaeli.createconveyorlift;

/**
 * Closed circuit of the trays, shared by the server, both renderers and the model checks.
 * <p>
 * A tray rides up the front of the tracks lying flat, swings up while it rolls over the top, comes
 * back down behind the tracks folded against them, and opens again as it rolls under the bottom.
 * Moving down is the same path in reverse, so every pose depends only on the position along the chain.
 * <p>
 * Trays are exactly one block apart in front, like the items on a full belt, so a lift stays in step with
 * a belt of the same speed. The rest of the loop is not a whole number of blocks long. Trays make up for
 * that behind the tracks, where they travel a little slower. Positions along the chain are therefore
 * counted in trays: 0 is a tray at the bottom mouth, level with a belt, and in front one tray is one block.
 * <p>
 * Lengths are in blocks. Depths are measured in the frame of a lift that faces north: 0 is the front of
 * the block, 1 is the back.
 */
public final class ConveyorLiftCircuit {
    private static final float PX = 1.0f / 16.0f;

    /** Depth of the hinge on the carrying run and on the return run. */
    public static final float FRONT_Z = 10.5f * PX;
    public static final float BACK_Z = 13.5f * PX;
    /** Hinge height inside a port block when the tray is level with a belt, and tray surface above the hinge. */
    public static final float PORT_HINGE = 12.5f * PX;
    public static final float SURFACE = 0.5f * PX;
    /** Straight track past the ports before the turn. The top stays short to fit under the head. */
    public static final float BOTTOM_RUN = 4.0f * PX;
    public static final float TOP_RUN = 2.0f * PX;
    /** Travel in which a tray opens at the bottom. It starts late, to clear the cargo of the tray ahead. */
    public static final float BOTTOM_SWING = 10.25f * PX;

    /** Depth of the cargo while it rides a tray and while it stands in a mouth, at the edge of the block. */
    public static final float CARGO_Z = 6.5f * PX;
    public static final float MOUTH_Z = 0.0f;
    /** Tray travel in which the cargo slides between the mouth and the tray. */
    public static final float SLIDE = 2.0f * PX;
    /** Trays closer than this to a mouth would push their cargo into the cargo that stands in it. */
    public static final float MOUTH_GAP = 9.6f * PX;

    /** Share of its speed the chain may gain or lose for a tray to meet the cargo at the entry. */
    public static final float PACE_RANGE = 0.35f;
    /** Trays the chain may get ahead of its normal speed, so a lift never carries more than its speed allows. */
    private static final float PACE_LEAD = 1.0f;

    /** Curtain hinge inside a port block, length of a flap and height of the curtain rod above the belt. */
    public static final float FLAP_Y = 23.0f * PX;
    public static final float FLAP_Z = -0.75f * PX;
    public static final float FLAP_STEP = 3.0f * PX;
    public static final int FLAP_COUNT = 4;
    private static final float FLAP_LENGTH = 10.0f;
    private static final float FLAP_ROD = 10.0f;

    private static final float RADIUS = (BACK_Z - FRONT_Z) / 2.0f;
    private static final float HALF_TURN = (float) Math.PI * RADIUS;
    private static final float BOTTOM_FOLD = 2.0f * BOTTOM_RUN + HALF_TURN;
    private static final float TOP_FOLD = 2.0f * TOP_RUN + HALF_TURN;

    private ConveyorLiftCircuit() {
    }

    /**
     * @param y     hinge height above the bottom of the lift
     * @param z     hinge depth
     * @param angle degrees about the hinge: 0 lies flat towards the front, 90 stands parallel to the track
     */
    public record TrayPose(float y, float z, float angle) {
    }

    /** Distance a tray covers between the two mouths. */
    public static float travel(int height) {
        return Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, height) - 1;
    }

    /** Also the length of the chain, as positions along it are counted in trays. */
    public static int trayCount(int height) {
        return 2 * Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, height);
    }

    /** @param position position along the chain, in trays */
    public static TrayPose trayPose(float position, int height) {
        float travel = travel(height);
        float d = wrap(position, trayCount(height));
        if (d <= travel) {
            return new TrayPose(PORT_HINGE + d, FRONT_Z, 0.0f);
        }
        d = (d - travel) * (travel + TOP_FOLD + BOTTOM_FOLD) / (trayCount(height) - travel);
        if (d < TOP_FOLD) {
            return new TrayPose(PORT_HINGE + travel + turnRise(d, TOP_RUN), turnDepth(d, TOP_RUN), foldAngle(d / TOP_FOLD));
        }
        d -= TOP_FOLD;
        if (d <= travel) {
            return new TrayPose(PORT_HINGE + travel - d, BACK_Z, 90.0f);
        }
        // The bottom turn is the top one upside down, measured back from the bottom mouth.
        d = Math.max(0.0f, BOTTOM_FOLD - (d - travel));
        return new TrayPose(PORT_HINGE - turnRise(d, BOTTOM_RUN), turnDepth(d, BOTTOM_RUN), foldAngle(d / BOTTOM_SWING));
    }

    private static float turnRise(float d, float run) {
        if (d <= run) {
            return d;
        }
        if (d < run + HALF_TURN) {
            return run + RADIUS * (float) Math.sin((d - run) / RADIUS);
        }
        return 2.0f * run + HALF_TURN - d;
    }

    private static float turnDepth(float d, float run) {
        if (d <= run) {
            return FRONT_Z;
        }
        if (d < run + HALF_TURN) {
            return FRONT_Z + RADIUS * (1.0f - (float) Math.cos((d - run) / RADIUS));
        }
        return BACK_Z;
    }

    private static float foldAngle(float t) {
        float c = Math.max(0.0f, Math.min(1.0f, t));
        return 90.0f * c * c * (3.0f - 2.0f * c);
    }

    // --- Cargo. Its position runs from 0.5 at the bottom mouth to height - 0.5 at the top mouth. ---

    public static float portPosition(boolean bottomPort, int height) {
        float bottom = ConveyorLiftConfigValues.PORT_ENTRY_OFFSET;
        return bottomPort ? bottom : bottom + travel(height);
    }

    /** Height of the surface the cargo rests on, above the bottom of the lift. */
    public static float cargoSurface(float position) {
        return position - ConveyorLiftConfigValues.PORT_ENTRY_OFFSET + PORT_HINGE + SURFACE;
    }

    /** 1 while the cargo stands in a mouth, 0 once it sits on its tray. */
    public static float mouthSlide(float position, int height) {
        float fromBottom = position - portPosition(true, height);
        float fromTop = portPosition(false, height) - position;
        float t = Math.max(0.0f, Math.min(fromBottom, fromTop)) / SLIDE;
        return t >= 1.0f ? 0.0f : (1.0f - t) * (1.0f - t);
    }

    public static boolean isNearTop(float position, int height) {
        return position > height * 0.5f;
    }

    // --- Phase. All trays are alike, so the chain is described by its offset within one tray. ---

    public static float wrapPhase(float phase) {
        return wrap(phase, 1.0f);
    }

    /** Shortest signed way from one phase to another. */
    public static float phaseDifference(float from, float to) {
        float difference = wrapPhase(to - from);
        return difference > 0.5f ? difference - 1.0f : difference;
    }

    /** How far the last tray has moved on since it passed the entry mouth. */
    public static float pastEntry(float phase, boolean up) {
        return wrapPhase(up ? phase : -phase);
    }

    /**
     * Cargo position of the tray that passed the entry mouth during the last {@code step}, or NaN if none did.
     *
     * @param phase phase after the step
     * @param step  signed distance moved, positive when the lift moves up
     */
    public static float trayAtEntry(float phase, float step, int height) {
        if (step == 0.0f) {
            return Float.NaN;
        }
        boolean up = step > 0.0f;
        float past = pastEntry(phase, up);
        if (past >= Math.abs(step)) {
            return Float.NaN;
        }
        return portPosition(up, height) + (up ? past : -past);
    }

    /** Cargo position of the tray closest to the middle of a segment between the ports. */
    public static float trayAtSegment(float phase, int segment) {
        float offset = wrapPhase(phase);
        return segment + ConveyorLiftConfigValues.PORT_ENTRY_OFFSET + (offset < 0.5f ? offset : offset - 1.0f);
    }

    /**
     * Factor on the speed of the chain that brings a tray to the entry right after the cargo.
     *
     * @param tray  way the next tray still has to the entry, up to 1
     * @param ticks ticks until the cargo stands in the mouth, 0 if it already does, infinite if none is coming
     * @param speed distance the chain moves per tick at its normal speed
     * @param owed  trays taken by cargo that the chain, at its normal speed, has not made up for yet
     */
    public static float pace(float tray, float ticks, float speed, float owed) {
        if (speed <= 0.0f || Float.isInfinite(ticks)) {
            return 1.0f;
        }
        float fastest = owed - tray < PACE_LEAD ? 1.0f + PACE_RANGE : 1.0f;
        float slowest = 1.0f - PACE_RANGE;
        if (ticks <= 0.0f) {
            return Math.min(fastest, Math.max(1.0f, tray / speed));
        }
        // Boarding comes a tick after the cargo, as the belt may move after the lift.
        float way = (ticks + 1.0f) * speed;
        // Trays before this one would pass too early even at the slowest pace.
        int earliest = Math.max(0, (int) Math.ceil(way * slowest - tray));
        int chosen = Math.max(earliest, Math.round(way - tray));
        if (chosen > earliest && tray + chosen > way * fastest) {
            chosen--;
        }
        return Math.max(slowest, Math.min(fastest, (tray + chosen) / way));
    }

    // --- Curtain ---

    /** How far the curtain has to lift to rest on cargo standing in the mouth, in degrees. */
    public static float flapRestAngle(float cargoHeightPixels) {
        float gap = FLAP_ROD - cargoHeightPixels;
        if (gap >= FLAP_LENGTH) {
            return 0.0f;
        }
        return (float) Math.toDegrees(Math.acos(Math.max(0.0f, gap) / FLAP_LENGTH));
    }

    private static float wrap(float value, float length) {
        float mod = value % length;
        if (mod < 0.0f) {
            mod += length;
        }
        return mod >= length ? 0.0f : mod;
    }
}
