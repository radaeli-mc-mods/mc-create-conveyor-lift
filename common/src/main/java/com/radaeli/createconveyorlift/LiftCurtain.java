package com.radaeli.createconveyorlift;

/**
 * Curtain of one mouth. It swings like the flaps of a Create funnel when cargo is pushed through it,
 * and stays lifted for as long as cargo stands underneath.
 */
public final class LiftCurtain {
    /** Share of the swing lost every tick, as in Create's funnels. */
    private static final float SWING_DECAY = 0.05f;
    private static final float LIFT_SPEED = 0.5f;
    private static final float STILL = 0.005f;

    /** Counts every push, with the direction of the last one in the lowest bit. */
    private int pushes;
    private float swing;
    private float prevSwing;
    private float lift;
    private float prevLift;

    public void push(boolean inward) {
        follow(((pushes >> 1) + 1) << 1 | (inward ? 1 : 0));
    }

    public int pushes() {
        return pushes;
    }

    /** Takes over a counter without moving the curtain. */
    public void restore(int counter) {
        pushes = counter;
    }

    /**
     * Takes over a counter and swings the curtain if it was pushed since.
     *
     * @return whether it was pushed
     */
    public boolean follow(int counter) {
        if (counter == pushes) {
            return false;
        }
        pushes = counter;
        swing = (counter & 1) == 1 ? -1.0f : 1.0f;
        prevSwing = swing;
        return true;
    }

    /** @param targetLift degrees the cargo in the mouth lifts the curtain, positive outwards */
    public void tick(float targetLift) {
        prevSwing = swing;
        swing = settle(swing, 0.0f, SWING_DECAY);
        prevLift = lift;
        lift = settle(lift, targetLift, LIFT_SPEED);
    }

    private static float settle(float value, float target, float speed) {
        return Math.abs(target - value) < STILL ? target : value + (target - value) * speed;
    }

    /** From -1, pushed in, to 1, pushed out. */
    public float swing(float partialTicks) {
        return prevSwing + (swing - prevSwing) * partialTicks;
    }

    public float lift(float partialTicks) {
        return prevLift + (lift - prevLift) * partialTicks;
    }
}
