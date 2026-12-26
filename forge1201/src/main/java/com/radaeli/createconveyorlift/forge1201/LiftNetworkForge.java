package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class LiftNetworkForge {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals
    );

    private LiftNetworkForge() {
    }

    /** Sent when a player turns an end of the lift they are placing. */
    private record TurnPort(boolean start, Direction facing) {
        TurnPort(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readEnum(Direction.class));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeBoolean(start);
            buf.writeEnum(facing);
        }
    }

    static void register() {
        CHANNEL.registerMessage(0, TurnPort.class, TurnPort::write, TurnPort::new, (message, context) -> {
            ServerPlayer player = context.get().getSender();
            context.get().enqueueWork(() -> {
                if (player != null) {
                    ConveyorLiftItem1201.turnPort(player, message.start, message.facing);
                }
            });
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void sendTurnPort(boolean start, Direction facing) {
        CHANNEL.sendToServer(new TurnPort(start, facing));
    }
}
