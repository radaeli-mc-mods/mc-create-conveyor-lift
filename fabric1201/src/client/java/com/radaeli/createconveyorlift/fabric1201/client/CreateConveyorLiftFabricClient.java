package com.radaeli.createconveyorlift.fabric1201.client;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.fabric1201.ConveyorLiftRegistryFabric;
import com.radaeli.createconveyorlift.fabric1201.LiftNetworkFabric;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftPartials1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftPlacementHandler1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftRenderer1201;
import com.radaeli.createconveyorlift.shared1201.client.ConveyorLiftVisual1201;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import io.github.fabricators_of_create.porting_lib.event.client.MouseInputEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class CreateConveyorLiftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CreateConveyorLiftCommon.LOGGER.debug("Initializing {} client (Fabric 1.20.1)", CreateConveyorLiftCommon.MOD_NAME);
        ConveyorLiftPartials1201.init();
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                ConveyorLiftRegistryFabric.CONVEYOR_LIFT_BLOCK, ConveyorLiftRegistryFabric.ENCLOSED_CONVEYOR_LIFT_BLOCK);
        BlockEntityRenderers.register(ConveyorLiftRegistryFabric.CONVEYOR_LIFT_BE, ConveyorLiftRenderer1201::new);
        SimpleBlockEntityVisualizer.builder(ConveyorLiftRegistryFabric.CONVEYOR_LIFT_BE)
                .factory(ConveyorLiftVisual1201::new)
                .skipVanillaRender(be -> false)
                .apply();
        ConveyorLiftPlacementHandler1201.setTurnSender((start, facing) ->
                ClientPlayNetworking.send(LiftNetworkFabric.TURN_PORT, LiftNetworkFabric.turnPort(start, facing)));
        ClientTickEvents.END_CLIENT_TICK.register(client -> ConveyorLiftPlacementHandler1201.tick());
        MouseInputEvents.BEFORE_SCROLL.register((deltaX, deltaY) -> ConveyorLiftPlacementHandler1201.onScroll(deltaY));
    }
}
