package com.example.examplemod.common.blockentity;

import com.example.examplemod.common.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class KuaidiXiangBlockEntity extends BlockEntity {

    // 任务数据
    private String taskId = "";
    private String category = "";
    private String itemId = "";
    private int requiredCount = 0;
    private UUID playerId = null;
    private String playerName = "";
    private int reward = 0;
    private String sender = "";
    private String recipient = "";
    private String region = "";
    private long acceptedTime = 0;

    // 当前已提交的物品数量（通过放入按钮增加）- 只存储数量，不存储实物物品
    private int currentCount = 0;

    public KuaidiXiangBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.KUAIDI_XIANG_ENTITY.get(), pos, state);
    }

    // ========== 物品操作相关方法 ==========

    /**
     * 放入物品：检测背包中所有该物品，全部放入直到放满
     * @param player 玩家
     * @return 实际放入的数量
     */
    public int putItem(Player player) {
        if (itemId == null || itemId.isEmpty()) return 0;

        // 检查任务是否已完成（不能再放入）
        if (isCompleted()) return 0;

        ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
        if (itemResource == null) return 0;

        Item requiredItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
        if (requiredItem == null) return 0;

        // 计算还能放入多少
        int maxCanPut = requiredCount - currentCount;
        if (maxCanPut <= 0) return 0;

        int totalRemoved = 0;

        // 遍历玩家背包所有格子，收集所需物品
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() == requiredItem) {
                // 还能放入的数量
                int remainingCanPut = maxCanPut - totalRemoved;
                if (remainingCanPut <= 0) break;

                int takeAmount = Math.min(stack.getCount(), remainingCanPut);
                stack.shrink(takeAmount);
                totalRemoved += takeAmount;
            }
        }

        if (totalRemoved > 0) {
            currentCount += totalRemoved;
            setChanged();
            syncToClient();
        }

        return totalRemoved;
    }

    /**
     * 取出物品：每次最多取出64个
     * @param player 玩家
     * @return 实际取出的数量
     */
    public int takeItem(Player player) {
        if (currentCount <= 0) return 0;

        // 每次最多取出64个
        int amountToTake = Math.min(64, currentCount);

        if (itemId == null || itemId.isEmpty()) return 0;

        ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
        if (itemResource == null) return 0;

        Item requiredItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
        if (requiredItem == null) return 0;

        // 创建要给予的物品（每次最多一组）
        int actualTake = Math.min(amountToTake, 64);
        ItemStack giveStack = new ItemStack(requiredItem, actualTake);

        // 尝试放入玩家背包，如果背包满了则无法取出
        if (player.getInventory().add(giveStack)) {
            currentCount -= actualTake;
            setChanged();
            syncToClient();
            return actualTake;
        }

        return 0; // 背包空间不足
    }

    // 检查任务是否完成（物品数量达到要求）
    public boolean isCompleted() {
        return currentCount >= requiredCount && requiredCount > 0;
    }

    // 获取当前已提交数量
    public int getCurrentCount() {
        return currentCount;
    }

    // 原有的 setTaskData 方法（兼容旧调用）
    public void setTaskData(String taskId, String category, String itemId, int requiredCount,
                            UUID playerId, String playerName, int reward,
                            String sender, String recipient, String region) {
        setTaskData(taskId, category, itemId, requiredCount, playerId, playerName, reward, sender, recipient, region, 0);
    }

    // 新方法，带时间戳
    public void setTaskData(String taskId, String category, String itemId, int requiredCount,
                            UUID playerId, String playerName, int reward,
                            String sender, String recipient, String region,
                            long acceptedTime) {
        this.taskId = taskId;
        this.category = category;
        this.itemId = itemId;
        this.requiredCount = requiredCount;
        this.playerId = playerId;
        this.playerName = playerName;
        this.reward = reward;
        this.sender = sender;
        this.recipient = recipient;
        this.region = region;
        this.acceptedTime = acceptedTime;
        this.currentCount = 0;  // 重置当前数量
        setChanged();
        syncToClient();
    }

    // 强制同步数据到客户端
    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            setChanged();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            syncToClient();
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        loadAdditional(tag, registries);
    }

    // Getter 方法
    public String getTaskId() { return taskId; }
    public String getCategory() { return category; }
    public String getItemId() { return itemId; }
    public int getRequiredCount() { return requiredCount; }
    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public int getReward() { return reward; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public String getRegion() { return region; }
    public long getAcceptedTime() { return acceptedTime; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("TaskId", taskId);
        tag.putString("Category", category);
        tag.putString("ItemId", itemId);
        tag.putInt("RequiredCount", requiredCount);
        if (playerId != null) {
            tag.putUUID("PlayerId", playerId);
        }
        tag.putString("PlayerName", playerName);
        tag.putInt("Reward", reward);
        tag.putString("Sender", sender);
        tag.putString("Recipient", recipient);
        tag.putString("Region", region);
        tag.putLong("AcceptedTime", acceptedTime);
        // 只保存数量，不保存实物物品
        tag.putInt("CurrentCount", currentCount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        taskId = tag.getString("TaskId");
        category = tag.getString("Category");
        itemId = tag.getString("ItemId");
        requiredCount = tag.getInt("RequiredCount");
        if (tag.hasUUID("PlayerId")) {
            playerId = tag.getUUID("PlayerId");
        }
        playerName = tag.getString("PlayerName");
        reward = tag.getInt("Reward");
        sender = tag.getString("Sender");
        recipient = tag.getString("Recipient");
        region = tag.getString("Region");
        acceptedTime = tag.getLong("AcceptedTime");
        // 加载数量
        currentCount = tag.getInt("CurrentCount");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }
}