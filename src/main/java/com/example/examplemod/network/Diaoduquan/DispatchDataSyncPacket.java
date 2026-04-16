// 文件路径: com/example/examplemod/network/Diaoduquan/DispatchDataSyncPacket.java
package com.example.examplemod.network.Diaoduquan;

import com.example.examplemod.gui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DispatchDataSyncPacket(
        UUID playerId,
        long wulingAmount,
        long sihaoAmount
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DispatchDataSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "dispatch_data_sync"));

    public static final StreamCodec<FriendlyByteBuf, DispatchDataSyncPacket> STREAM_CODEC =
            StreamCodec.ofMember(DispatchDataSyncPacket::encode, DispatchDataSyncPacket::decode);

    private static DispatchDataSyncPacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        long wulingAmount = buf.readLong();
        long sihaoAmount = buf.readLong();
        return new DispatchDataSyncPacket(playerId, wulingAmount, sihaoAmount);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeLong(wulingAmount);
        buf.writeLong(sihaoAmount);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DispatchDataSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ShopGUI shopGUI) {
                shopGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());
            } else if (mc.screen instanceof BaseManagementGUI baseGUI) {
                baseGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());
            } else if (mc.screen instanceof ConstructionGUI constructionGUI) {
                constructionGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());
            } else if (mc.screen instanceof WarehouseGUI warehouseGUI) {
                warehouseGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());
            } else if (mc.screen instanceof ResourceGUI resourceGUI) {  // ← 添加这一行
                resourceGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());  // ← 添加这一行
            }else if (mc.screen instanceof EnvironmentMonitorGUI environmentGUI) {  // 添加这一行
                environmentGUI.updateDispatchData(packet.wulingAmount(), packet.sihaoAmount());  // 添加这一行
            }
        });
    }
}