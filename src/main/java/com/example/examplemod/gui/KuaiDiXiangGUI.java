package com.example.examplemod.gui;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class KuaiDiXiangGUI extends AbstractContainerScreen<KuaiDiXiangMenu> {

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/kuaidixiang.png");

    private static final int BACKGROUND_WIDTH = 176;
    private static final int BACKGROUND_HEIGHT = 166;

    private static final long TICKS_PER_DAY = 24000L;

    private Button submitButton;    // 提交按钮（左边）
    private Button completeButton;  // 完成按钮（右边）

    public KuaiDiXiangGUI(KuaiDiXiangMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = BACKGROUND_WIDTH;
        this.imageHeight = BACKGROUND_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = this.imageHeight - 94;

        // ========== 按钮位置变量（改这里调整按钮位置和大小）==========
        int buttonWidth = 40;
        int buttonHeight = 20;
        int buttonY = 59;
        int gap = 5;  // 两个按钮之间的间距
        // 计算两个按钮的位置（提交按钮在左，完成按钮在右）
        int submitButtonX = 85;
        int completeButtonX = submitButtonX + buttonWidth + gap;
        // =========================================================

        // 提交按钮（左边）- 目前没有功能，只是一个占位按钮
        this.submitButton = Button.builder(
                        Component.literal("提交"),
                        button -> {
                            // TODO: 后续添加提交功能
                            EndfieldStoreMod.LOGGER.info("【调试】提交按钮被点击，暂无功能");
                        }
                )
                .bounds(this.leftPos + submitButtonX, this.topPos + buttonY, buttonWidth, buttonHeight)
                .build();

        // 完成按钮（右边）
        this.completeButton = Button.builder(
                        Component.literal("完成"),
                        button -> onCompleteButtonClick()
                )
                .bounds(this.leftPos + completeButtonX, this.topPos + buttonY, buttonWidth, buttonHeight)
                .build();

        this.submitButton.active = true;
        this.completeButton.active = false;
        this.addRenderableWidget(this.submitButton);
        this.addRenderableWidget(this.completeButton);
    }

    private void onCompleteButtonClick() {
        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        if (blockEntity != null && minecraft != null && minecraft.gameMode != null) {
            ItemStack slotStack = blockEntity.getItem(0);
            int currentCount = slotStack.isEmpty() ? 0 : slotStack.getCount();
            int requiredCount = menu.getRequiredCount();

            if (currentCount >= requiredCount && requiredCount > 0) {
                EndfieldStoreMod.LOGGER.info("【调试】完成按钮被点击，任务完成！");
                // 发送破坏方块的数据包到服务端
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                this.onClose();
            }
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // 检查物品框中的物品数量是否达到要求
        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        if (blockEntity != null) {
            ItemStack slotStack = blockEntity.getItem(0);
            int currentCount = slotStack.isEmpty() ? 0 : slotStack.getCount();
            int requiredCount = menu.getRequiredCount();

            // 只有当物品数量 >= 需要数量时，完成按钮才可点击
            this.completeButton.active = currentCount >= requiredCount && requiredCount > 0;
        } else {
            this.completeButton.active = false;
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        guiGraphics.blit(BACKGROUND_TEXTURE, i, j, 0, 0, BACKGROUND_WIDTH, BACKGROUND_HEIGHT, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);

        renderCargoTypeText(guiGraphics, i, j);
        renderCountdownText(guiGraphics, i, j);
        renderTaskItemIcon(guiGraphics, i, j);
    }

    private void renderCargoTypeText(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        int requiredCount = menu.getRequiredCount();
        String region = menu.getRegion();

        if (requiredCount <= 0) return;

        String cargoType = "";
        if (requiredCount >= 8000) {
            cargoType = "大型货物";
        } else if (requiredCount >= 4000) {
            cargoType = "中型货物";
        } else if (requiredCount >= 2000) {
            cargoType = "小型货物";
        } else {
            return;
        }

        String displayText;
        if (region != null && !region.isEmpty()) {
            displayText = region + " - " + cargoType;
        } else {
            displayText = cargoType;
        }

        int textWidth = this.font.width(displayText);
        int centerX = guiLeft + (BACKGROUND_WIDTH / 2) - (textWidth / 2);
        int centerY = guiTop + 5;

        guiGraphics.drawString(this.font, displayText, centerX, centerY, 0xFFFFFF, true);
    }

    private int getCountdownColor(long remainingTicks) {
        if (remainingTicks <= 0) {
            return 0xFFFF5555;
        }
        double ratio = (double) remainingTicks / TICKS_PER_DAY;
        if (ratio > 0.75) {
            return 0xFF55FF55;
        } else if (ratio > 0.5) {
            return 0xFF55AAFF;
        } else if (ratio > 0.25) {
            return 0xFFFFFF55;
        } else {
            return 0xFFFF5555;
        }
    }

    private void renderCountdownText(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        if (blockEntity == null) return;

        long acceptedTime = blockEntity.getAcceptedTime();
        if (acceptedTime <= 0) return;

        long currentTime = getCurrentTickTime();
        long elapsed = currentTime - acceptedTime;
        long remainingTicks = TICKS_PER_DAY - elapsed;

        if (remainingTicks <= 0) {
            String timeoutText = "已超时";
            int textWidth = this.font.width(timeoutText);
            int centerX = guiLeft + (BACKGROUND_WIDTH / 2) - (textWidth / 2);
            int centerY = guiTop + 15;
            guiGraphics.drawString(this.font, timeoutText, centerX, centerY, 0xFFFF5555, true);
        } else {
            String countdownText = formatCountdown(remainingTicks);
            int textColor = getCountdownColor(remainingTicks);
            int textWidth = this.font.width(countdownText);
            int centerX = guiLeft + (BACKGROUND_WIDTH / 2) - (textWidth / 2);
            int centerY = guiTop + 15;
            guiGraphics.drawString(this.font, countdownText, centerX, centerY, textColor, true);
        }
    }

    private long getCurrentTickTime() {
        if (minecraft != null && minecraft.level != null) {
            return minecraft.level.getGameTime();
        }
        return 0;
    }

    private String formatCountdown(long remainingTicks) {
        if (remainingTicks <= 0) {
            return "已超时";
        }

        long gameHours = remainingTicks / 1000;
        long gameMinutes = (remainingTicks % 1000) * 60 / 1000;
        long gameSeconds = ((remainingTicks % 1000) * 3600 / 1000) % 60;

        if (gameHours >= 24) {
            long days = gameHours / 24;
            gameHours = gameHours % 24;
            return String.format("%d天 %02d:%02d:%02d", days, gameHours, gameMinutes, gameSeconds);
        } else {
            return String.format("%02d:%02d:%02d", gameHours, gameMinutes, gameSeconds);
        }
    }

    private int getProgressColor(int currentCount, int requiredCount) {
        if (requiredCount <= 0) {
            return 0xFFFFFF;
        }
        if (currentCount >= requiredCount) {
            return 0xFF55FF55;
        }
        double ratio = (double) currentCount / requiredCount;
        if (ratio > 0.5) {
            return 0xFFFFFF55;
        } else if (ratio > 0.25) {
            return 0xFF55AAFF;
        } else {
            return 0xFFFF5555;
        }
    }

    private void renderTaskItemIcon(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        String itemId = menu.getItemId();
        int requiredCount = menu.getRequiredCount();

        if (itemId == null || itemId.isEmpty()) return;
        if (requiredCount <= 0) return;

        ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
        if (itemResource == null) return;

        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
        if (item == null) return;

        ItemStack itemStack = new ItemStack(item, requiredCount);

        int slotX = 62;
        int slotY = 43;

        int iconX = guiLeft + slotX;
        int iconY = guiTop + slotY;

        guiGraphics.renderItem(itemStack, iconX, iconY);

        int textOffsetX = 18;
        int textOffsetY = 4;

        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        int currentCount = 0;
        if (blockEntity != null) {
            ItemStack slotStack = blockEntity.getItem(0);
            currentCount = slotStack.isEmpty() ? 0 : slotStack.getCount();
        }

        int textColor = getProgressColor(currentCount, requiredCount);

        String countText = String.valueOf(requiredCount);
        int textX = iconX + textOffsetX;
        int textY = iconY + textOffsetY;

        guiGraphics.drawString(this.font, countText, textX, textY, textColor, true);
    }
}