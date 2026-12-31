package com.theswarm;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Tells clients which invasion phase is active, for the sky effects. */
public record PhasePayload(int phase, int ships) implements CustomPacketPayload {
    public static volatile int clientPhase = 0;
    public static volatile int clientShips = 0;

    public static final Type<PhasePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TheSwarm.ID, "phase"));
    public static final StreamCodec<ByteBuf, PhasePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, PhasePayload::phase,
                    ByteBufCodecs.VAR_INT, PhasePayload::ships, PhasePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
