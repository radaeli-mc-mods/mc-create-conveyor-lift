package com.radaeli.createconveyorlift.fabric1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.fabricmc.api.ModInitializer;

public final class CreateConveyorLiftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CreateConveyorLiftCommon.init("Fabric 1.20.1");
        ConveyorLiftRegistryFabric.register();
        ConveyorLiftConfigFabric.register();
        LiftNetworkFabric.register();
    }
}
