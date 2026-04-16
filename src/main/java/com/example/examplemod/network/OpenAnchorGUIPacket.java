package com.example.examplemod.network;

import com.example.examplemod.EndfieldStoreMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

public record OpenAnchorGUIPacket(BlockPos pos) implements CustomPacketPayload {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "open_anchor_gui");
    public static final CustomPacketPayload.Type<OpenAnchorGUIPacket> TYPE = new CustomPacketPayload.Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, OpenAnchorGUIPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    OpenAnchorGUIPacket::pos,
                    OpenAnchorGUIPacket::new
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenAnchorGUIPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            try {
                // 先检查类是否存在
                Class.forName("com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity");
            } catch (ClassNotFoundException e) {
                // arknights_endfield 模组未加载，直接返回
                return;
            }

            if (context.player() instanceof ServerPlayer serverPlayer) {
                Level level = serverPlayer.serverLevel();
                BlockPos pos = packet.pos();

                if (!level.isLoaded(pos)) return;

                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity == null) return;

                // 使用反射检查类型，避免硬依赖
                String className = blockEntity.getClass().getName();
                if (!"com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity".equals(className)) return;

                try {
                    // 反射调用 writeScreenData 方法
                    java.lang.reflect.Method writeScreenData = blockEntity.getClass().getMethod("writeScreenData", FriendlyByteBuf.class);
                    serverPlayer.openMenu((net.minecraft.world.MenuProvider) blockEntity, (buf) -> {
                        try {
                            writeScreenData.invoke(blockEntity, buf);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }
}