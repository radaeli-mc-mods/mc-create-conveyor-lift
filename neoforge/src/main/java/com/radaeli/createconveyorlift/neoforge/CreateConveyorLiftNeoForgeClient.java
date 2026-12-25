package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.neoforged.bus.api.IEventBus;

public final class CreateConveyorLiftNeoForgeClient {
    private CreateConveyorLiftNeoForgeClient() {
    }

    public static void init(IEventBus modEventBus) {
        CreateConveyorLiftCommon.LOGGER.info("{} client initialized on NeoForge 1.21.1", CreateConveyorLiftCommon.MOD_NAME);
    }
}
