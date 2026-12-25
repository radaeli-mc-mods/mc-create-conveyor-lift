package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(CreateConveyorLiftCommon.MOD_ID)
public final class CreateConveyorLiftNeoForge {
    public CreateConveyorLiftNeoForge(IEventBus modEventBus) {
        CreateConveyorLiftCommon.init("NeoForge 1.21.1");
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CreateConveyorLiftNeoForgeClient.init(modEventBus);
        }
    }
}
