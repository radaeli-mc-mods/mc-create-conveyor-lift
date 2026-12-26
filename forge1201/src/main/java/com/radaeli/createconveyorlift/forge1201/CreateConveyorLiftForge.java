package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CreateConveyorLiftCommon.MOD_ID)
public final class CreateConveyorLiftForge {
    public CreateConveyorLiftForge() {
        CreateConveyorLiftCommon.init("Forge 1.20.1");
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ConveyorLiftRegistryForge.register(modBus);
        LiftNetworkForge.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ConveyorLiftConfigForge.SERVER_SPEC);
        modBus.addListener(this::onConfigLoad);
        modBus.addListener(this::onConfigReload);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> CreateConveyorLiftForgeClient::init);
    }

    private void onConfigLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == ConveyorLiftConfigForge.SERVER_SPEC) {
            ConveyorLiftConfigForge.syncToCommon();
        }
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ConveyorLiftConfigForge.SERVER_SPEC) {
            ConveyorLiftConfigForge.syncToCommon();
        }
    }
}
