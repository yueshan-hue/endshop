package com.example.examplemod.network.Diaoduquan;

import com.example.examplemod.data.DispatchScrollSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DispatchScrollOperationPacket(UUID playerId, int operationType, int amount) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DispatchScrollOperationPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "dispatch_scroll_operation"));

    public static final StreamCodec<FriendlyByteBuf, DispatchScrollOperationPacket> STREAM_CODEC =
            StreamCodec.ofMember(DispatchScrollOperationPacket::encode, DispatchScrollOperationPacket::decode);

    private static DispatchScrollOperationPacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        int operationType = buf.readInt();
        int amount = buf.readInt();
        return new DispatchScrollOperationPacket(playerId, operationType, amount);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeInt(operationType);
        buf.writeInt(amount);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DispatchScrollOperationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player == null) return;
            if (!player.getUUID().equals(packet.playerId())) return;

            // 确保在服务端执行
            if (player.level().isClientSide()) return;

            DispatchScrollSystem system = DispatchScrollSystem.getInstance();
            int operationType = packet.operationType();
            int amount = packet.amount();

            if (amount <= 0) return;

            switch (operationType) {
                case 1: // 存入武陵
                    system.addWuling(player, amount);
                    break;
                case 2: // 取出武陵
                    if (system.getWuling(player) >= amount) {
                        system.removeWuling(player, amount);
                    }
                    break;
                case 3: // 存入四号谷地
                    system.addSihao(player, amount);
                    break;
                case 4: // 取出四号谷地
                    if (system.getSihao(player) >= amount) {
                        system.removeSihao(player, amount);
                    }
                    break;
            }
        });
    }
}