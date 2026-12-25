package com.radaeli.createconveyorlift.neoforge.client;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class ConveyorLiftPartials {
    public static final PartialModel SHELF = partial("shelf");
    public static final PartialModel FLAP = partial("flap");
    /** End of the shaft that enters a port, modelled on the south side. */
    public static final PartialModel SHAFT_STUB = partial("shaft_stub");

    private ConveyorLiftPartials() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(
                CreateConveyorLiftCommon.MOD_ID, "block/conveyor_lift/" + name));
    }

    public static void init() {
        // Triggers static initialization of PartialModel instances before model baking.
    }
}
