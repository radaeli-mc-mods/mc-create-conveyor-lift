package com.radaeli.createconveyorlift;

public final class ConveyorLiftConfigValues {
    public static final int MIN_HEIGHT = 2;
    public static final int DEFAULT_MAX_HEIGHT = 32;
    public static final int MAX_CONFIGURABLE_HEIGHT = 128;
    public static final double DEFAULT_STRESS_IMPACT = 0.0;
    public static final float BELT_SPEED_DIVISOR = 480.0f;
    public static final float ITEM_SPACING = 0.75f;
    public static final float SHELF_SPACING = 1.0f;
    public static final float PORT_ENTRY_OFFSET = 0.5f;

    private static volatile int maxHeight = DEFAULT_MAX_HEIGHT;
    private static volatile double stressImpact = DEFAULT_STRESS_IMPACT;

    private ConveyorLiftConfigValues() {
    }

    public static int maxHeight() {
        return maxHeight;
    }

    public static double stressImpact() {
        return stressImpact;
    }

    public static void apply(int configuredMaxHeight, double configuredStressImpact) {
        maxHeight = Math.max(MIN_HEIGHT, Math.min(MAX_CONFIGURABLE_HEIGHT, configuredMaxHeight));
        stressImpact = Math.max(0.0, configuredStressImpact);
    }

    public static void resetDefaults() {
        maxHeight = DEFAULT_MAX_HEIGHT;
        stressImpact = DEFAULT_STRESS_IMPACT;
    }
}
