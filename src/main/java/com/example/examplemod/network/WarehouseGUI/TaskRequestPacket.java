package com.example.examplemod.network.WarehouseGUI;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.data.PlayerTaskDataManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public class TaskRequestPacket implements CustomPacketPayload {
    public static final Type<TaskRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "task_request"));

    public static final StreamCodec<FriendlyByteBuf, TaskRequestPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TaskRequestPacket decode(FriendlyByteBuf buf) {
            int type = buf.readInt();
            UUID playerId = buf.readUUID();

            if (type == 0) {
                return new TaskRequestPacket(type, playerId, null, -1, null, false, false, null, null, null, null);
            } else if (type == 1) {
                String region = buf.readUtf();
                return new TaskRequestPacket(type, playerId, null, -1, null, false, false, region, null, null, null);
            } else if (type == 2) {
                String playerName = buf.readUtf();
                int taskIndex = buf.readInt();
                String category = buf.readUtf();
                boolean accept = buf.readBoolean();
                boolean value = buf.readBoolean();
                return new TaskRequestPacket(type, playerId, playerName, taskIndex, category, accept, value, null, null, null, null);
            } else {
                // type == 3 转交委托接取
                String playerName = buf.readUtf();
                String region = buf.readUtf();
                UUID originalOwnerId = buf.readUUID();
                String originalOwnerName = buf.readUtf();
                String taskId = buf.readUtf();
                String category = buf.readUtf();
                return new TaskRequestPacket(type, playerId, playerName, -1, category, true, true, region, originalOwnerId, originalOwnerName, taskId);
            }
        }

        @Override
        public void encode(FriendlyByteBuf buf, TaskRequestPacket packet) {
            buf.writeInt(packet.type);
            buf.writeUUID(packet.playerId);

            if (packet.type == 1) {
                buf.writeUtf(packet.region != null ? packet.region : "");
            } else if (packet.type == 2) {
                buf.writeUtf(packet.playerName != null ? packet.playerName : "");
                buf.writeInt(packet.taskIndex);
                buf.writeUtf(packet.category != null ? packet.category : "");
                buf.writeBoolean(packet.accept);
                buf.writeBoolean(packet.value);
            } else if (packet.type == 3) {
                buf.writeUtf(packet.playerName != null ? packet.playerName : "");
                buf.writeUtf(packet.region != null ? packet.region : "");
                buf.writeUUID(packet.originalOwnerId);
                buf.writeUtf(packet.originalOwnerName != null ? packet.originalOwnerName : "");
                buf.writeUtf(packet.taskId != null ? packet.taskId : "");
                buf.writeUtf(packet.category != null ? packet.category : "");
            }
        }
    };

    private final int type;
    private final UUID playerId;
    private final String playerName;
    private final int taskIndex;
    private final String category;
    private final boolean accept;
    private final boolean value;
    private final String region;
    private final UUID originalOwnerId;
    private final String originalOwnerName;
    private final String taskId;

    public TaskRequestPacket(int type, UUID playerId, String playerName, int taskIndex,
                             String category, boolean accept, boolean value, String region,
                             UUID originalOwnerId, String originalOwnerName, String taskId) {
        this.type = type;
        this.playerId = playerId;
        this.playerName = playerName;
        this.taskIndex = taskIndex;
        this.category = category;
        this.accept = accept;
        this.value = value;
        this.region = region;
        this.originalOwnerId = originalOwnerId;
        this.originalOwnerName = originalOwnerName;
        this.taskId = taskId;
    }

    public static TaskRequestPacket requestPlayerData(UUID playerId) {
        return new TaskRequestPacket(0, playerId, null, -1, null, false, false, null, null, null, null);
    }

    public static TaskRequestPacket requestTransferredRecords(UUID playerId, String region) {
        return new TaskRequestPacket(1, playerId, null, -1, null, false, false, region, null, null, null);
    }

    public static TaskRequestPacket operation(UUID playerId, String playerName, int taskIndex,
                                              String category, boolean accept, boolean value) {
        return new TaskRequestPacket(2, playerId, playerName, taskIndex, category, accept, value, null, null, null, null);
    }

    public static TaskRequestPacket acceptTransferred(UUID playerId, String playerName, String region,
                                                      UUID originalOwnerId, String originalOwnerName,
                                                      String taskId, String category) {
        return new TaskRequestPacket(3, playerId, playerName, -1, category, true, true, region,
                originalOwnerId, originalOwnerName, taskId);
    }

    public int getType() { return type; }
    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public int getTaskIndex() { return taskIndex; }
    public String getCategory() { return category; }
    public boolean isAccept() { return accept; }
    public boolean getValue() { return value; }
    public String getRegion() { return region; }
    public UUID getOriginalOwnerId() { return originalOwnerId; }
    public String getOriginalOwnerName() { return originalOwnerName; }
    public String getTaskId() { return taskId; }

    public static void handle(TaskRequestPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) context.player();

        context.enqueueWork(() -> {
            try {
                // ========== 添加调试日志 ==========
                EndfieldStoreMod.LOGGER.info("【调试】TaskRequestPacket.handle - type: {}, playerId: {}, playerName: {}",
                        packet.type, packet.playerId, packet.playerName);
                // =================================

                if (packet.type == 0) {
                    EndfieldStoreMod.LOGGER.info("【调试】请求玩家任务数据");
                    PlayerTaskDataManager.requestPlayerTaskData(packet.playerId);
                } else if (packet.type == 1) {
                    EndfieldStoreMod.LOGGER.info("【调试】请求转交记录, region: {}", packet.region);
                    PlayerTaskDataManager.requestTransferredRecords(player, packet.region);
                } else if (packet.type == 2) {
                    // ========== 关键调试日志 ==========
                    EndfieldStoreMod.LOGGER.info("【调试】type=2 - accept: {}, value: {}, playerName: {}, taskIndex: {}, category: {}",
                            packet.accept, packet.value, packet.playerName, packet.taskIndex, packet.category);

                    if (packet.accept) {
                        EndfieldStoreMod.LOGGER.info("【调试】调用 setCategoryAcceptedServer (接取)");
                        PlayerTaskDataManager.setCategoryAcceptedServer(
                                packet.playerId, packet.playerName,
                                packet.taskIndex, packet.category, packet.value
                        );
                    } else {
                        EndfieldStoreMod.LOGGER.info("【调试】调用 setCategoryTransferredServer (转交)");
                        PlayerTaskDataManager.setCategoryTransferredServer(
                                packet.playerId, packet.playerName,
                                packet.taskIndex, packet.category, packet.value
                        );
                    }
                    // =================================
                } else if (packet.type == 3) {
                    EndfieldStoreMod.LOGGER.info("【调试】接取转交委托");
                    PlayerTaskDataManager.acceptTransferredTask(
                            packet.playerId, packet.playerName, packet.region,
                            packet.originalOwnerId, packet.originalOwnerName,
                            packet.taskId, packet.category
                    );
                }
            } catch (Exception e) {
                EndfieldStoreMod.LOGGER.error("【调试】TaskRequestPacket.handle 异常: {}", e.getMessage());
                e.printStackTrace();
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}