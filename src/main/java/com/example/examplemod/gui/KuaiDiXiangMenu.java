package com.example.examplemod.gui;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class KuaiDiXiangMenu extends AbstractContainerMenu {

    private final Container container;
    private final KuaidiXiangBlockEntity blockEntity;

    // 直接存储任务数据副本
    private String taskId = "";
    private String category = "";
    private String itemId = "";
    private int requiredCount = 0;
    private String sender = "";
    private String recipient = "";
    private String region = "";
    private int reward = 0;

    // 自定义堆叠上限
    private int customMaxStackSize = 64;

    public KuaiDiXiangMenu(int id, Inventory playerInventory, Container container, KuaidiXiangBlockEntity blockEntity) {
        super(EndfieldStoreMod.KUAI_DI_XIANG_MENU.get(), id);

        EndfieldStoreMod.LOGGER.info("【调试】KuaiDiXiangMenu 构造函数被调用");
        EndfieldStoreMod.LOGGER.info("【调试】blockEntity = {}", blockEntity);
        EndfieldStoreMod.LOGGER.info("【调试】container = {}", container);

        this.container = container;
        this.blockEntity = blockEntity;

        // ========== 关键：直接从 blockEntity 获取数据（blockEntity 在服务端有数据）==========
        // 注意：这个数据会通过 Menu 的网络同步自动传递到客户端
        if (blockEntity != null) {
            this.taskId = blockEntity.getTaskId();
            this.category = blockEntity.getCategory();
            this.itemId = blockEntity.getItemId();
            this.requiredCount = blockEntity.getRequiredCount();
            this.sender = blockEntity.getSender();
            this.recipient = blockEntity.getRecipient();
            this.region = blockEntity.getRegion();
            this.reward = blockEntity.getReward();
            this.customMaxStackSize = Math.max(this.requiredCount, 64);
            EndfieldStoreMod.LOGGER.info("【调试】从 blockEntity 获取数据 - itemId: {}, requiredCount: {}, customMaxStackSize: {}",
                    this.itemId, this.requiredCount, this.customMaxStackSize);
        } else {
            EndfieldStoreMod.LOGGER.warn("【调试】blockEntity 为 null，无法获取任务数据！");
        }

        container.startOpen(playerInventory.player);

        // 单个存储格子 - 自定义 Slot，使用存储的数据副本
        this.addSlot(new Slot(container, 0, 62, 61) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (itemId == null || itemId.isEmpty()) return false;
                ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
                if (itemResource == null) return false;
                Item requiredItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
                if (requiredItem == null) return false;
                return stack.getItem() == requiredItem;
            }

            @Override
            public int getMaxStackSize() {
                return customMaxStackSize;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return customMaxStackSize;
            }
        });

        // 玩家背包格子
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public KuaidiXiangBlockEntity getBlockEntity() {
        return blockEntity;
    }

    // Getter 方法
    public String getItemId() { return itemId; }
    public int getRequiredCount() { return requiredCount; }
    public String getRegion() { return region; }
    public String getTaskId() { return taskId; }
    public String getCategory() { return category; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public int getReward() { return reward; }
    public int getCustomMaxStackSize() { return customMaxStackSize; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(itemstack1, 1, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (slot.mayPlace(itemstack1)) {
                    if (!this.moveItemStackTo(itemstack1, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}