package com.example.examplemod.network.WarehouseGUI;

import com.example.examplemod.gui.WarehouseGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public class TaskUpdatePacket implements CustomPacketPayload {
    public static final Type<TaskUpdatePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "task_update"));

    public static final StreamCodec<FriendlyByteBuf, TaskUpdatePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TaskUpdatePacket decode(FriendlyByteBuf buf) {
            UUID playerId = buf.readUUID();
            int taskIndex = buf.readInt();
            String category = buf.readUtf();
            boolean operationSuccess = buf.readBoolean();
            boolean isAccept = buf.readBoolean();
            boolean newState = buf.readBoolean();
            return new TaskUpdatePacket(playerId, taskIndex, category, operationSuccess, isAccept, newState);
        }

        @Override
        public void encode(FriendlyByteBuf buf, TaskUpdatePacket packet) {
            buf.writeUUID(packet.playerId);
            buf.writeInt(packet.taskIndex);
            buf.writeUtf(packet.category != null ? packet.category : "");
            buf.writeBoolean(packet.operationSuccess);
            buf.writeBoolean(packet.isAccept);
            buf.writeBoolean(packet.newState);
        }
    };

    private final UUID playerId;
    private final int taskIndex;
    private final String category;
    private final boolean operationSuccess;
    private final boolean isAccept;
    private final boolean newState;

    public TaskUpdatePacket(UUID playerId, int taskIndex, String category, boolean operationSuccess, boolean isAccept, boolean newState) {
        this.playerId = playerId;
        this.taskIndex = taskIndex;
        this.category = category;
        this.operationSuccess = operationSuccess;
        this.isAccept = isAccept;
        this.newState = newState;
    }

    public UUID getPlayerId() { return playerId; }
    public int getTaskIndex() { return taskIndex; }
    public String getCategory() { return category; }
    public boolean isOperationSuccess() { return operationSuccess; }
    public boolean isAccept() { return isAccept; }
    public boolean getNewState() { return newState; }

    public static void handle(TaskUpdatePacket packet, IPayloadContext context) {
        if (context.player() != null && context.player().level().isClientSide) {
            context.enqueueWork(() -> {
                try {
                    Minecraft mc = Minecraft.getInstance();

                    if (packet.playerId != null && packet.operationSuccess) {
                        if (mc.player != null && mc.player.getUUID().equals(packet.playerId)) {
                            if (mc.screen instanceof WarehouseGUI) {
                                WarehouseGUI gui = (WarehouseGUI) mc.screen;

                                // 根据 isAccept 和 newState 正确更新状态
                                // isAccept = true: 接取操作，设置 accepted = newState, transferred = false
                                // isAccept = false: 转交/重置操作，设置 accepted = newState, transferred = newState
                                if (packet.isAccept) {
                                    // 接取操作
                                    gui.updateLocalCategoryState(packet.taskIndex, packet.category, packet.newState, false);
                                } else {
                                    // 转交或重置操作
                                    // newState = true 表示转交: accepted=true, transferred=true
                                    // newState = false 表示重置: accepted=false, transferred=false
                                    gui.updateLocalCategoryState(packet.taskIndex, packet.category, packet.newState, packet.newState);
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}