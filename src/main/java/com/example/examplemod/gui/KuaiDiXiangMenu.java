package com.example.examplemod.gui;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import com.example.examplemod.common.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class KuaiDiXiangMenu extends AbstractContainerMenu {

    private final KuaidiXiangBlockEntity blockEntity;

    // 直接存储任务数据副本
    private String taskId = "";
    private String category = "";
    private String itemId = "";
    private int requiredCount = 0;
    private int currentCount = 0;
    private String sender = "";
    private String recipient = "";
    private String region = "";
    private int reward = 0;

    public KuaiDiXiangMenu(int id, Inventory playerInventory, KuaidiXiangBlockEntity blockEntity) {
        super(EndfieldStoreMod.KUAI_DI_XIANG_MENU.get(), id);

        EndfieldStoreMod.LOGGER.info("【调试】KuaiDiXiangMenu 构造函数被调用");
        EndfieldStoreMod.LOGGER.info("【调试】blockEntity = {}", blockEntity);

        this.blockEntity = blockEntity;

        if (blockEntity != null) {
            this.taskId = blockEntity.getTaskId();
            this.category = blockEntity.getCategory();
            this.itemId = blockEntity.getItemId();
            this.requiredCount = blockEntity.getRequiredCount();
            this.currentCount = blockEntity.getCurrentCount();
            this.sender = blockEntity.getSender();
            this.recipient = blockEntity.getRecipient();
            this.region = blockEntity.getRegion();
            this.reward = blockEntity.getReward();
            EndfieldStoreMod.LOGGER.info("【调试】从 blockEntity 获取数据 - itemId: {}, requiredCount: {}, currentCount: {}",
                    this.itemId, this.requiredCount, this.currentCount);
        } else {
            EndfieldStoreMod.LOGGER.warn("【调试】blockEntity 为 null，无法获取任务数据！");
        }

        // 只添加玩家背包和快捷栏槽位，不添加存储槽位

        // 玩家背包格子 (3行 x 9列)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // 快捷栏 (1行 x 9列)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0) {  // 完成按钮
            // 检查：要么任务已完成，要么玩家是创造模式
            boolean canComplete = (blockEntity != null && blockEntity.isCompleted()) || player.isCreative();

            if (blockEntity != null && canComplete) {
                EndfieldStoreMod.LOGGER.info("【调试】服务端收到完成按钮点击，准备破坏方块并给予快递物品");
                EndfieldStoreMod.LOGGER.info("【调试】玩家模式: {}", player.isCreative() ? "创造模式" : "生存模式");

                // 创建带有任务数据的KUAIDI物品
                ItemStack kuaidiStack = new ItemStack(ModItems.KUAIDI.get(), 1);

                CompoundTag tag = new CompoundTag();
                tag.putString("TaskId", blockEntity.getTaskId());
                tag.putString("ItemId", blockEntity.getItemId());
                kuaidiStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                // 使用 player.getInventory().add() 返回 boolean
                boolean added = player.getInventory().add(kuaidiStack);

                if (!added) {
                    // 背包满了，丢到地上
                    player.drop(kuaidiStack, false);
                    EndfieldStoreMod.LOGGER.info("【调试】玩家背包已满，快递物品已掉落在地上");
                } else {
                    EndfieldStoreMod.LOGGER.info("【调试】快递物品已放入玩家背包");
                }

                // 关键：强制同步容器内容到客户端
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.inventoryMenu.broadcastChanges();
                    if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                        serverPlayer.containerMenu.broadcastChanges();
                    }
                    EndfieldStoreMod.LOGGER.info("【调试】已发送物品栏刷新包");
                }

                EndfieldStoreMod.LOGGER.info("【调试】给予玩家快递物品，任务ID: {}", blockEntity.getTaskId());

                Level level = blockEntity.getLevel();
                if (level != null && !level.isClientSide) {
                    BlockPos pos = blockEntity.getBlockPos();
                    level.destroyBlock(pos, false);
                    EndfieldStoreMod.LOGGER.info("【调试】快递箱在位置 {} 已被破坏", pos);
                }
            } else {
                EndfieldStoreMod.LOGGER.info("【调试】无法完成：任务未完成且玩家不是创造模式。任务完成: {}, 创造模式: {}",
                        blockEntity != null && blockEntity.isCompleted(), player.isCreative());
            }
            return true;
        } else if (id == 1) {  // 放入按钮 - 全部放入直到放满
            if (blockEntity != null && !blockEntity.isCompleted()) {
                int putCount = blockEntity.putItem(player);
                EndfieldStoreMod.LOGGER.info("【调试】放入物品，实际放入: {} 个，当前总数: {}/{}",
                        putCount, blockEntity.getCurrentCount(), blockEntity.getRequiredCount());
                // 更新当前数量
                this.currentCount = blockEntity.getCurrentCount();
                return true;
            }
        } else if (id == 2) {  // 取出按钮 - 最多取出64个
            if (blockEntity != null) {
                int takeCount = blockEntity.takeItem(player);
                EndfieldStoreMod.LOGGER.info("【调试】取出物品，实际取出: {} 个，当前总数: {}/{}",
                        takeCount, blockEntity.getCurrentCount(), blockEntity.getRequiredCount());
                // 更新当前数量
                this.currentCount = blockEntity.getCurrentCount();
                return true;
            }
        }
        return super.clickMenuButton(player, id);
    }

    public KuaidiXiangBlockEntity getBlockEntity() {
        return blockEntity;
    }

    // Getter 方法
    public String getItemId() { return itemId; }
    public int getRequiredCount() { return requiredCount; }
    public int getCurrentCount() { return currentCount; }
    public String getRegion() { return region; }
    public String getTaskId() { return taskId; }
    public String getCategory() { return category; }
    public String getSender() { return sender; }
    public String getRecipient() { return recipient; }
    public int getReward() { return reward; }

    // 刷新当前数量（从 blockEntity 同步）
    public void refreshCurrentCount() {
        if (blockEntity != null) {
            this.currentCount = blockEntity.getCurrentCount();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // 没有存储槽位，直接返回空
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        // 检查玩家是否在方块范围内
        if (blockEntity != null && blockEntity.getLevel() != null) {
            return player.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5,
                    blockEntity.getBlockPos().getY() + 0.5,
                    blockEntity.getBlockPos().getZ() + 0.5) <= 64.0;
        }
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
    }
}