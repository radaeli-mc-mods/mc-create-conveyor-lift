package com.radaeli.createconveyorlift.fabric1201.client;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.fabricmc.api.ClientModInitializer;

public final class CreateConveyorLiftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CreateConveyorLiftCommon.LOGGER.info("{} client initialized on Fabric 1.20.1", CreateConveyorLiftCommon.MOD_NAME);
    }
}
