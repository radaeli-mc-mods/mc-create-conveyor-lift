package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;

public final class CreateConveyorLiftForgeClient {
    private CreateConveyorLiftForgeClient() {
    }

    public static void init() {
        CreateConveyorLiftCommon.LOGGER.info("{} client initialized on Forge 1.20.1", CreateConveyorLiftCommon.MOD_NAME);
    }
}
