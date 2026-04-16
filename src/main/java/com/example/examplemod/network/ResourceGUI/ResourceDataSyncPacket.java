// 文件路径: com/example/examplemod/network/ResourceGUI/ResourceDataSyncPacket.java
package com.example.examplemod.network.ResourceGUI;

import com.example.examplemod.gui.ResourceGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record ResourceDataSyncPacket(
        UUID playerId,
        int flexibleLimit,
        int defaultFlexibleLimit,
        Map<String, Integer> limitRules,
        Map<String, Integer> purchasedMap,
        Map<String, Integer> stockMap,
        Map<String, Double> multiplierMap,
        Map<String, Long> timestampMap,
        Map<String, Integer> priceMap  // ← 添加价格数据
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ResourceDataSyncPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "resource_data_sync"));

    public static final StreamCodec<FriendlyByteBuf, ResourceDataSyncPacket> STREAM_CODEC =
            StreamCodec.ofMember(ResourceDataSyncPacket::encode, ResourceDataSyncPacket::decode);

    private static ResourceDataSyncPacket decode(FriendlyByteBuf buf) {
        UUID playerId = buf.readUUID();
        int flexibleLimit = buf.readInt();
        int defaultFlexibleLimit = buf.readInt();

        // 读取 limitRules
        int limitRulesSize = buf.readInt();
        Map<String, Integer> limitRules = new HashMap<>();
        for (int i = 0; i < limitRulesSize; i++) {
            String key = buf.readUtf();
            int value = buf.readInt();
            limitRules.put(key, value);
        }

        // 读取 purchasedMap
        int purchasedSize = buf.readInt();
        Map<String, Integer> purchasedMap = new HashMap<>();
        for (int i = 0; i < purchasedSize; i++) {
            String key = buf.readUtf();
            int value = buf.readInt();
            purchasedMap.put(key, value);
        }

        // 读取 stockMap
        int stockSize = buf.readInt();
        Map<String, Integer> stockMap = new HashMap<>();
        for (int i = 0; i < stockSize; i++) {
            String key = buf.readUtf();
            int value = buf.readInt();
            stockMap.put(key, value);
        }

        // 读取 multiplierMap
        int multiplierSize = buf.readInt();
        Map<String, Double> multiplierMap = new HashMap<>();
        for (int i = 0; i < multiplierSize; i++) {
            String key = buf.readUtf();
            double value = buf.readDouble();
            multiplierMap.put(key, value);
        }

        // 读取 timestampMap
        int timestampSize = buf.readInt();
        Map<String, Long> timestampMap = new HashMap<>();
        for (int i = 0; i < timestampSize; i++) {
            String key = buf.readUtf();
            long value = buf.readLong();
            timestampMap.put(key, value);
        }

        // ==================== 读取价格数据 ====================
        int priceSize = buf.readInt();
        Map<String, Integer> priceMap = new HashMap<>();
        for (int i = 0; i < priceSize; i++) {
            String key = buf.readUtf();
            int value = buf.readInt();
            priceMap.put(key, value);
        }

        return new ResourceDataSyncPacket(playerId, flexibleLimit, defaultFlexibleLimit,
                limitRules, purchasedMap, stockMap, multiplierMap, timestampMap, priceMap);
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeInt(flexibleLimit);
        buf.writeInt(defaultFlexibleLimit);

        // 写入 limitRules
        buf.writeInt(limitRules.size());
        for (Map.Entry<String, Integer> entry : limitRules.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeInt(entry.getValue());
        }

        // 写入 purchasedMap
        buf.writeInt(purchasedMap.size());
        for (Map.Entry<String, Integer> entry : purchasedMap.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeInt(entry.getValue());
        }

        // 写入 stockMap
        buf.writeInt(stockMap.size());
        for (Map.Entry<String, Integer> entry : stockMap.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeInt(entry.getValue());
        }

        // 写入 multiplierMap
        buf.writeInt(multiplierMap.size());
        for (Map.Entry<String, Double> entry : multiplierMap.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeDouble(entry.getValue());
        }

        // 写入 timestampMap
        buf.writeInt(timestampMap.size());
        for (Map.Entry<String, Long> entry : timestampMap.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeLong(entry.getValue());
        }

        // ==================== 写入价格数据 ====================
        buf.writeInt(priceMap.size());
        for (Map.Entry<String, Integer> entry : priceMap.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeInt(entry.getValue());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResourceDataSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ResourceGUI resourceGUI) {
                resourceGUI.updateResourceData(
                        packet.priceMap(),
                        packet.limitRules(),
                        packet.purchasedMap(),
                        packet.stockMap(),
                        packet.multiplierMap(),
                        packet.timestampMap()
                );
            }
        });
    }
}