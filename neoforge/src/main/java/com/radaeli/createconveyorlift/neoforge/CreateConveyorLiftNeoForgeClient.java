package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.neoforge.client.ConveyorLiftPartials;
import com.radaeli.createconveyorlift.neoforge.client.ConveyorLiftPlacementHandler;
import com.radaeli.createconveyorlift.neoforge.client.ConveyorLiftRenderer;
import com.radaeli.createconveyorlift.neoforge.client.ConveyorLiftVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class CreateConveyorLiftNeoForgeClient {
    private CreateConveyorLiftNeoForgeClient() {
    }

    public static void init(IEventBus modEventBus) {
        CreateConveyorLiftCommon.LOGGER.debug("Initializing {} client (NeoForge 1.21.1)", CreateConveyorLiftCommon.MOD_NAME);
        ConveyorLiftPartials.init();
        modEventBus.addListener(CreateConveyorLiftNeoForgeClient::onClientSetup);
        modEventBus.addListener(CreateConveyorLiftNeoForgeClient::registerRenderers);
        NeoForge.EVENT_BUS.addListener(CreateConveyorLiftNeoForgeClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(CreateConveyorLiftNeoForgeClient::onMouseScroll);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(ConveyorLiftRegistry.CONVEYOR_LIFT_BE.get())
                .factory(ConveyorLiftVisual::new)
                .skipVanillaRender(be -> false)
                .apply());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ConveyorLiftRegistry.CONVEYOR_LIFT_BE.get(), ConveyorLiftRenderer::new);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        ConveyorLiftPlacementHandler.tick();
    }

    private static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (ConveyorLiftPlacementHandler.onScroll(event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }
}
