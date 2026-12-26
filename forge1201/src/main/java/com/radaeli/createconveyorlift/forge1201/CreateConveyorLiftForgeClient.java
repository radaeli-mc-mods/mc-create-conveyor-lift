package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftPartials1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftPlacementHandler1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftRenderer1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftVisual1201;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class CreateConveyorLiftForgeClient {
    private CreateConveyorLiftForgeClient() {
    }

    public static void init() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        CreateConveyorLiftCommon.LOGGER.debug("Initializing {} client (Forge 1.20.1)", CreateConveyorLiftCommon.MOD_NAME);
        ConveyorLiftPartials1201.init();
        ConveyorLiftPlacementHandler1201.setTurnSender(LiftNetworkForge::sendTurnPort);
        modBus.addListener(CreateConveyorLiftForgeClient::onClientSetup);
        modBus.addListener(CreateConveyorLiftForgeClient::registerRenderers);
        MinecraftForge.EVENT_BUS.addListener(CreateConveyorLiftForgeClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(CreateConveyorLiftForgeClient::onMouseScroll);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(ConveyorLiftRegistryForge.CONVEYOR_LIFT_BE.get())
                .factory(ConveyorLiftVisual1201::new)
                .skipVanillaRender(be -> false)
                .apply());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ConveyorLiftRegistryForge.CONVEYOR_LIFT_BE.get(), ConveyorLiftRenderer1201::new);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ConveyorLiftPlacementHandler1201.tick();
        }
    }

    private static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (ConveyorLiftPlacementHandler1201.onScroll(event.getScrollDelta())) {
            event.setCanceled(true);
        }
    }
}
