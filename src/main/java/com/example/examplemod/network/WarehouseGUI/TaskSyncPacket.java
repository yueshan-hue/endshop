package com.example.examplemod.network.WarehouseGUI;

import com.example.examplemod.data.PlayerTaskDataManager;
import com.example.examplemod.gui.WarehouseGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TaskSyncPacket implements CustomPacketPayload {
    public static final Type<TaskSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("endfieldstore", "task_sync"));

    public static final StreamCodec<FriendlyByteBuf, TaskSyncPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TaskSyncPacket decode(FriendlyByteBuf buf) {
            int syncType = buf.readInt();
            long serverTickTime = buf.readLong();

            if (syncType == 0) {
                UUID playerId = buf.readUUID();
                String playerName = buf.readUtf();
                CompoundTag taskData = buf.readNbt();
                return new TaskSyncPacket(playerId, playerName, taskData, serverTickTime);
            } else {
                String region = buf.readUtf();
                List<PlayerTaskDataManager.TransferredRecord> records = new ArrayList<>();
                int size = buf.readInt();
                for (int i = 0; i < size; i++) {
                    CompoundTag recordTag = buf.readNbt();
                    records.add(PlayerTaskDataManager.TransferredRecord.fromNBT(recordTag));
                }
                return new TaskSyncPacket(region, records, serverTickTime);
            }
        }

        @Override
        public void encode(FriendlyByteBuf buf, TaskSyncPacket packet) {
            buf.writeInt(packet.syncType);
            buf.writeLong(packet.serverTickTime);

            if (packet.syncType == 0) {
                buf.writeUUID(packet.playerId);
                buf.writeUtf(packet.playerName);
                buf.writeNbt(packet.taskData);
            } else {
                buf.writeUtf(packet.region);
                buf.writeInt(packet.records.size());
                for (PlayerTaskDataManager.TransferredRecord record : packet.records) {
                    buf.writeNbt(record.toNBT());
                }
            }
        }
    };

    private final int syncType;
    private final UUID playerId;
    private final String playerName;
    private final CompoundTag taskData;
    private final String region;
    private final List<PlayerTaskDataManager.TransferredRecord> records;
    private final long serverTickTime;

    public TaskSyncPacket(UUID playerId, String playerName, CompoundTag taskData, long serverTickTime) {
        this.syncType = 0;
        this.playerId = playerId;
        this.playerName = playerName;
        this.taskData = taskData;
        this.region = null;
        this.records = null;
        this.serverTickTime = serverTickTime;
    }

    public TaskSyncPacket(PlayerTaskDataManager.PlayerTaskData data, long serverTickTime) {
        this(data.getPlayerId(), data.getPlayerName(), data.toNBT(), serverTickTime);
    }

    public TaskSyncPacket(String region, List<PlayerTaskDataManager.TransferredRecord> records, long serverTickTime) {
        this.syncType = 1;
        this.playerId = null;
        this.playerName = null;
        this.taskData = null;
        this.region = region;
        this.records = records;
        this.serverTickTime = serverTickTime;
    }

    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public CompoundTag getTaskData() { return taskData; }
    public String getRegion() { return region; }
    public List<PlayerTaskDataManager.TransferredRecord> getRecords() { return records; }
    public long getServerTickTime() { return serverTickTime; }

    public static void handle(TaskSyncPacket packet, IPayloadContext context) {
        // 只在客户端处理
        if (context.player() != null && context.player().level().isClientSide) {
            context.enqueueWork(() -> {
                try {
                    Minecraft mc = Minecraft.getInstance();
                    long serverTickTime = packet.getServerTickTime();

                    if (packet.taskData != null) {
                        // 玩家任务数据同步 - 更新客户端缓存
                        PlayerTaskDataManager.updateClientCache(packet.playerId, packet.playerName, packet.taskData);

                        if (mc.screen instanceof WarehouseGUI) {
                            WarehouseGUI gui = (WarehouseGUI) mc.screen;
                            gui.syncServerTickTime(serverTickTime);
                            // 修改：使用强制刷新而不是智能刷新，确保UI立即显示最新数据
                            gui.refreshTaskData();
                            gui.updateDisplay();
                        }
                    } else if (packet.records != null) {
                        // 转交记录同步 - 更新缓存
                        PlayerTaskDataManager.updateTransferredRecordsClient(packet.region, packet.records);

                        if (mc.screen instanceof WarehouseGUI) {
                            WarehouseGUI gui = (WarehouseGUI) mc.screen;
                            gui.syncServerTickTime(serverTickTime);
                            // 重新加载转交委托列表
                            gui.loadAndAddTransferredRecords();
                            gui.updateDisplay();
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