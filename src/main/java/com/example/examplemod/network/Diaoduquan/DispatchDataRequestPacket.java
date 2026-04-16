// 文件路径: com/example/examplemod/network/Diaoduquan/DispatchDataRequestPacket.java
package com.example.examplemod.network.Diaoduquan;

import com.example.examplemod.data.DispatchScrollSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DispatchDataRequestPacket(UUID playerId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DispatchDataRequestPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "dispatch_data_request"));

    public static final StreamCodec<FriendlyByteBuf, DispatchDataRequestPacket> STREAM_CODEC =
            StreamCodec.ofMember(DispatchDataRequestPacket::encode, DispatchDataRequestPacket::decode);

    private static DispatchDataRequestPacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        return new DispatchDataRequestPacket(playerId);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DispatchDataRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID playerId = packet.playerId();

            // 从 DispatchScrollSystem 获取数据
            DispatchScrollSystem system = DispatchScrollSystem.getInstance();

            // 通过 UUID 获取玩家数据
            long wulingAmount = system.getWulingByUUID(playerId);
            long sihaoAmount = system.getSihaoByUUID(playerId);

            // 发送响应包
            context.reply(new DispatchDataSyncPacket(playerId, wulingAmount, sihaoAmount));
        });
    }
}