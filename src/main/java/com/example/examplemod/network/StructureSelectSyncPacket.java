package com.example.examplemod.network;

import com.example.examplemod.gui.CityNavigationGUI;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 服务端同步 structureSelect 配置到客户端的网络包
 */
public record StructureSelectSyncPacket(int structureSelect) implements CustomPacketPayload {

    public static final Type<StructureSelectSyncPacket> TYPE =
            new Type<>(ResourceLocation.parse("endfieldstore:structure_select_sync"));

    public static final StreamCodec<FriendlyByteBuf, StructureSelectSyncPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, StructureSelectSyncPacket::structureSelect,
                    StructureSelectSyncPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * 客户端处理：保存到客户端静态变量
     */
    public static void handleClient(StructureSelectSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            CityNavigationGUI.setStructureSelect(packet.structureSelect());
        });
    }
}