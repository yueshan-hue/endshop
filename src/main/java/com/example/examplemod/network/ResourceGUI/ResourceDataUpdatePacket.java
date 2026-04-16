// 文件路径: com/example/examplemod/network/ResourceGUI/ResourceDataUpdatePacket.java
package com.example.examplemod.network.ResourceGUI;

import com.example.examplemod.data.WorldDataInitializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ResourceDataUpdatePacket(
        UUID playerId,
        String itemId,
        int quantity,
        int updateType  // 0: 购买, 1: 修改库存, 2: 修改限购记录, 3: 清除缓存
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ResourceDataUpdatePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "resource_data_update"));

    public static final StreamCodec<FriendlyByteBuf, ResourceDataUpdatePacket> STREAM_CODEC =
            StreamCodec.ofMember(ResourceDataUpdatePacket::encode, ResourceDataUpdatePacket::decode);

    private static ResourceDataUpdatePacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        String itemId = buf.readUtf();
        int quantity = buf.readInt();
        int updateType = buf.readInt();
        return new ResourceDataUpdatePacket(playerId, itemId, quantity, updateType);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeUtf(itemId);
        buf.writeInt(quantity);
        buf.writeInt(updateType);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResourceDataUpdatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID playerId = packet.playerId();
            String itemId = packet.itemId();
            int quantity = packet.quantity();
            int updateType = packet.updateType();

            switch (updateType) {
                case 0: // 购买
                    // 这里实际购买逻辑应该在服务端执行
                    // 客户端应该先发送购买请求，服务端验证后再执行
                    break;
                case 1: // 修改库存
                    WorldDataInitializer.setPlayerItemStock(playerId, itemId, quantity);
                    break;
                case 2: // 修改限购记录
                    // 这个方法需要添加，用于管理员修改玩家限购记录
                    break;
                case 3: // 清除缓存
                    WorldDataInitializer.clearPlayerCache(playerId);
                    break;
            }

            // 保存数据到文件
            WorldDataInitializer.saveAllData();
        });
    }
}