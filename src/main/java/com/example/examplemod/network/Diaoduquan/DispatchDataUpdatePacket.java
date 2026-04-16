// 文件路径: com/example/examplemod/network/Diaoduquan/DispatchDataUpdatePacket.java
package com.example.examplemod.network.Diaoduquan;

import com.example.examplemod.data.DispatchScrollSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DispatchDataUpdatePacket(
        UUID playerId,
        int updateType,      // 0: 增加武令, 1: 减少武令, 2: 增加四号, 3: 减少四号
        long amount
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DispatchDataUpdatePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "dispatch_data_update"));

    public static final StreamCodec<FriendlyByteBuf, DispatchDataUpdatePacket> STREAM_CODEC =
            StreamCodec.ofMember(DispatchDataUpdatePacket::encode, DispatchDataUpdatePacket::decode);

    private static DispatchDataUpdatePacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        int updateType = buf.readInt();
        long amount = buf.readLong();
        return new DispatchDataUpdatePacket(playerId, updateType, amount);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeInt(updateType);
        buf.writeLong(amount);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DispatchDataUpdatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID playerId = packet.playerId();
            int updateType = packet.updateType();
            long amount = packet.amount();

            // 获取玩家对象
            ServerPlayer player = context.player().getServer().getPlayerList().getPlayer(playerId);
            if (player == null) return;

            DispatchScrollSystem system = DispatchScrollSystem.getInstance();
            boolean success = false;

            switch (updateType) {
                case 0: // 增加武令
                    system.addWuling(player, amount);
                    success = true;
                    break;
                case 1: // 减少武令
                    success = system.removeWuling(player, amount);
                    break;
                case 2: // 增加四号
                    system.addSihao(player, amount);
                    success = true;
                    break;
                case 3: // 减少四号
                    success = system.removeSihao(player, amount);
                    break;
            }

            // 操作成功后，同步最新数据给客户端
            if (success) {
                long newWuling = system.getWuling(player);
                long newSihao = system.getSihao(player);
                context.reply(new DispatchDataSyncPacket(playerId, newWuling, newSihao));
            }
        });
    }
}