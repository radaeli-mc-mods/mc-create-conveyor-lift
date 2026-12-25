package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(CreateConveyorLiftCommon.MOD_ID)
public final class CreateConveyorLiftNeoForge {
    public CreateConveyorLiftNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        CreateConveyorLiftCommon.init("NeoForge 1.21.1");
        ConveyorLiftRegistry.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.SERVER, ConveyorLiftConfig.SERVER_SPEC);
        modEventBus.addListener(this::onConfigLoad);
        modEventBus.addListener(this::onConfigReload);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CreateConveyorLiftNeoForgeClient.init(modEventBus);
        }
    }

    private void onConfigLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == ConveyorLiftConfig.SERVER_SPEC) {
            ConveyorLiftConfig.syncToCommon();
        }
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ConveyorLiftConfig.SERVER_SPEC) {
            ConveyorLiftConfig.syncToCommon();
        }
    }
}
