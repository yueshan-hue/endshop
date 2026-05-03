package com.example.examplemod.network;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.entity.RecordingPostEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RecordingPostKillPacket(int entityId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RecordingPostKillPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "recording_post_kill"));

    public static final StreamCodec<FriendlyByteBuf, RecordingPostKillPacket> STREAM_CODEC =
            StreamCodec.ofMember(RecordingPostKillPacket::encode, RecordingPostKillPacket::decode);

    private static RecordingPostKillPacket decode(FriendlyByteBuf buf) {
        return new RecordingPostKillPacket(buf.readInt());
    }

    private void encode(FriendlyByteBuf buf) {
        buf.writeInt(entityId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RecordingPostKillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                Entity entity = serverPlayer.level().getEntity(packet.entityId);

                if (entity instanceof RecordingPostEntity recordingPost) {
                    // 触发死亡并掉落物品到背包
                    recordingPost.killWithDropToInventory(serverPlayer);
                }
            }
        });
    }
}