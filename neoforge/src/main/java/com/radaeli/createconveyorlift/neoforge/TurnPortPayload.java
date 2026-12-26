package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Sent when a player turns an end of the lift they are placing. */
public record TurnPortPayload(boolean start, Direction facing) implements CustomPacketPayload {
    public static final Type<TurnPortPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateConveyorLiftCommon.MOD_ID, "turn_port"));
    public static final StreamCodec<ByteBuf, TurnPortPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TurnPortPayload::start,
            Direction.STREAM_CODEC, TurnPortPayload::facing,
            TurnPortPayload::new
    );

    @Override
    public Type<TurnPortPayload> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC,
                (payload, context) -> ConveyorLiftItem.turnPort(context.player(), payload.start, payload.facing));
    }
}
