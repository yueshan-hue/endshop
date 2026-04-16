// 文件路径: com/example/examplemod/network/ResourceGUI/ResourceDataRequestPacket.java
package com.example.examplemod.network.ResourceGUI;

import com.example.examplemod.data.WorldDataInitializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record ResourceDataRequestPacket(UUID playerId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ResourceDataRequestPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "resource_data_request"));

    public static final StreamCodec<FriendlyByteBuf, ResourceDataRequestPacket> STREAM_CODEC =
            StreamCodec.ofMember(ResourceDataRequestPacket::encode, ResourceDataRequestPacket::decode);

    private static ResourceDataRequestPacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        return new ResourceDataRequestPacket(playerId);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResourceDataRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            UUID playerId = packet.playerId();

            int flexibleLimit = WorldDataInitializer.getPlayerFlexibleLimit(playerId);
            int defaultFlexibleLimit = WorldDataInitializer.getDefaultFlexibleLimit();

            Map<String, Integer> limitRules = new HashMap<>();
            Map<String, Integer> purchasedMap = new HashMap<>();
            Map<String, Integer> stockMap = new HashMap<>();
            Map<String, Double> multiplierMap = new HashMap<>();
            Map<String, Long> timestampMap = new HashMap<>();

            // ==================== 获取所有物品价格 ====================
            Map<String, Integer> priceMap = WorldDataInitializer.getAllItemPrices();

            Map<String, int[]> allRules = WorldDataInitializer.getAllItemLimitRules();
            for (Map.Entry<String, int[]> entry : allRules.entrySet()) {
                String itemId = entry.getKey();
                limitRules.put(itemId, entry.getValue()[0]);

                int purchased = WorldDataInitializer.getPlayerItemPurchased(playerId, itemId);
                purchasedMap.put(itemId, purchased);

                int stock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
                stockMap.put(itemId, stock);

                double multiplier = WorldDataInitializer.getPlayerItemMultiplier(playerId, itemId);
                multiplierMap.put(itemId, multiplier);

                long timestamp = WorldDataInitializer.getPlayerItemPurchaseTime(playerId, itemId);
                timestampMap.put(itemId, timestamp);
            }

            // 发送响应包（包含价格数据）
            context.reply(new ResourceDataSyncPacket(playerId, flexibleLimit, defaultFlexibleLimit,
                    limitRules, purchasedMap, stockMap, multiplierMap, timestampMap, priceMap));
        });
    }
}