package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class ConveyorLiftPartials1201 {
    public static final PartialModel SHELF = PartialModel.of(
            new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "block/conveyor_lift/shelf")
    );

    private ConveyorLiftPartials1201() {
    }

    public static void init() {
        // Triggers static initialization of PartialModel instances before model baking.
    }
}
