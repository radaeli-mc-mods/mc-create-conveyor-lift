package com.radaeli.createconveyorlift.neoforge.client;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

public final class ConveyorLiftPartials {
    public static final PartialModel SHELF = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateConveyorLiftCommon.MOD_ID, "block/conveyor_lift/shelf")
    );

    private ConveyorLiftPartials() {
    }

    public static void init() {
        // Triggers static initialization of PartialModel instances before model baking.
    }
}
