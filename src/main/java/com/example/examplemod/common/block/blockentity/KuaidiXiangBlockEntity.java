package com.example.examplemod.common.blockentity;

import com.example.examplemod.common.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class KuaidiXiangBlockEntity extends BlockEntity implements Container {

    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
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
    private long acceptedTime = 0;  // 接取委托的时间戳

    public KuaidiXiangBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.KUAIDI_XIANG_ENTITY.get(), pos, state);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemStack : items) {
            if (!itemStack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = ContainerHelper.removeItem(items, slot, amount);
        if (!stack.isEmpty()) {
            setChanged();
            syncToClient();
        }
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        setChanged();
        syncToClient();
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
        syncToClient();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
        syncToClient();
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

    public boolean isCompleted() {
        if (getItem(0).isEmpty()) return false;
        ItemStack stack = getItem(0);
        if (itemId != null && !itemId.isEmpty()) {
            ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
            if (itemResource != null) {
                Item expectedItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
                if (expectedItem != null && stack.getItem() == expectedItem && stack.getCount() >= requiredCount) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, items, registries);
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
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }
}