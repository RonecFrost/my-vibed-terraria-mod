package com.ronec.subdivision;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record MiningRequest(int mode) implements CustomPacketPayload {
    public static final Type<MiningRequest> TYPE = new Type<>(SubdivisionMining.id("mine"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MiningRequest> CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, MiningRequest::mode, MiningRequest::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    static void handle(MiningRequest request, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && request.mode >= 0 && request.mode <= 2)
            MiningEngine.request(player, request.mode);
    }
}
