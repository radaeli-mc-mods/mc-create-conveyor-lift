package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ConveyorLiftConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final ModConfigSpec.IntValue MAX_HEIGHT;
    public static final ModConfigSpec.DoubleValue STRESS_IMPACT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("conveyor_lift");
        MAX_HEIGHT = builder
                .comment("Maximum vertical height of a single Conveyor Lift in blocks.")
                .defineInRange(
                        "maxHeight",
                        ConveyorLiftConfigValues.DEFAULT_MAX_HEIGHT,
                        ConveyorLiftConfigValues.MIN_HEIGHT,
                        ConveyorLiftConfigValues.MAX_CONFIGURABLE_HEIGHT
                );
        STRESS_IMPACT = builder
                .comment("Kinetic stress impact per RPM (0.0 matches Create's Mechanical Belt).")
                .defineInRange("stressImpact", ConveyorLiftConfigValues.DEFAULT_STRESS_IMPACT, 0.0, 16.0);
        builder.pop();
        SERVER_SPEC = builder.build();
    }

    private ConveyorLiftConfig() {
    }

    public static void syncToCommon() {
        ConveyorLiftConfigValues.apply(MAX_HEIGHT.get(), STRESS_IMPACT.get());
    }
}
