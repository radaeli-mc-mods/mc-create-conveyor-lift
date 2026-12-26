package com.radaeli.createconveyorlift.fabric1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class LiftNetworkFabric {
    /** Sent when a player turns an end of the lift they are placing. */
    public static final ResourceLocation TURN_PORT = new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "turn_port");

    private LiftNetworkFabric() {
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(TURN_PORT, (server, player, handler, buf, responseSender) -> {
            boolean start = buf.readBoolean();
            Direction facing = buf.readEnum(Direction.class);
            server.execute(() -> ConveyorLiftItem1201.turnPort(player, start, facing));
        });
    }

    public static FriendlyByteBuf turnPort(boolean start, Direction facing) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(start);
        buf.writeEnum(facing);
        return buf;
    }
}
