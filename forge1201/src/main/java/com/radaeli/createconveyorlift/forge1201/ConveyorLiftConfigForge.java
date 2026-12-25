package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import net.minecraftforge.common.ForgeConfigSpec;

public final class ConveyorLiftConfigForge {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec.IntValue MAX_HEIGHT;
    public static final ForgeConfigSpec.DoubleValue STRESS_IMPACT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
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

    private ConveyorLiftConfigForge() {
    }

    public static void syncToCommon() {
        ConveyorLiftConfigValues.apply(MAX_HEIGHT.get(), STRESS_IMPACT.get());
    }
}
