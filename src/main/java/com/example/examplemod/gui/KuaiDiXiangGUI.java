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

    private Button completeButton;  // 完成按钮（最右边）
    private Button putButton;       // 放入按钮（完成按钮左侧）
    private Button takeButton;      // 取出按钮（放入按钮左侧）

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

        // ========== 按钮位置变量 ==========
        int buttonHeight = 16;  // 与文字高度一致

        // 获取按钮文字宽度
        int takeTextWidth = this.font.width("取出");
        int putTextWidth = this.font.width("放入");
        int completeTextWidth = this.font.width("完成");

        // 按钮宽度 = 文字宽度 + 内边距（左右各4像素）
        int padding = 8;
        int takeButtonWidth = takeTextWidth + padding;
        int putButtonWidth = putTextWidth + padding;
        int completeButtonWidth = completeTextWidth + padding;

        int buttonY = 59;
        int gap = 5;  // 按钮之间的间距

        // 计算总宽度和起始X坐标（居中）
        int totalButtonsWidth = takeButtonWidth + putButtonWidth + completeButtonWidth + gap * 2;
        int startX = (BACKGROUND_WIDTH - totalButtonsWidth) / 2;

        // 按钮顺序（从左到右）：取出、放入、完成
        int takeButtonX = startX;
        int putButtonX = takeButtonX + takeButtonWidth + gap;
        int completeButtonX = putButtonX + putButtonWidth + gap;
        // =========================================================

        // 取出按钮（最左边）- 默认不可点击
        this.takeButton = Button.builder(
                        Component.literal("取出"),
                        button -> {
                            if (minecraft != null && minecraft.gameMode != null && takeButton.active) {
                                // 发送取出按钮点击 (id = 2)
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 2);
                                // 刷新当前数量
                                menu.refreshCurrentCount();
                            }
                        }
                )
                .bounds(this.leftPos + takeButtonX, this.topPos + buttonY, takeButtonWidth, buttonHeight)
                .build();
        this.takeButton.active = false;  // 默认不可点击

        // 放入按钮
        this.putButton = Button.builder(
                        Component.literal("放入"),
                        button -> {
                            if (minecraft != null && minecraft.gameMode != null) {
                                // 发送放入按钮点击 (id = 1)
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1);
                                // 刷新当前数量
                                menu.refreshCurrentCount();
                            }
                        }
                )
                .bounds(this.leftPos + putButtonX, this.topPos + buttonY, putButtonWidth, buttonHeight)
                .build();

        // 完成按钮（最右边）
        this.completeButton = Button.builder(
                        Component.literal("完成"),
                        button -> onCompleteButtonClick()
                )
                .bounds(this.leftPos + completeButtonX, this.topPos + buttonY, completeButtonWidth, buttonHeight)
                .build();

        // 设置按钮初始状态
        this.putButton.active = true;
        this.completeButton.active = false;  // 初始不可点击，任务完成后或创造模式下才可点击

        // 添加所有按钮到GUI
        this.addRenderableWidget(this.takeButton);
        this.addRenderableWidget(this.putButton);
        this.addRenderableWidget(this.completeButton);
    }

    private void onCompleteButtonClick() {
        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        if (blockEntity != null && minecraft != null && minecraft.gameMode != null && completeButton.active) {
            EndfieldStoreMod.LOGGER.info("【调试】完成按钮被点击！");
            // 发送破坏方块的数据包到服务端 (id = 0)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            this.onClose();
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // 定期刷新当前数量，确保显示最新进度
        menu.refreshCurrentCount();

        KuaidiXiangBlockEntity blockEntity = menu.getBlockEntity();
        if (blockEntity != null) {
            int currentCount = menu.getCurrentCount();
            int requiredCount = menu.getRequiredCount();

            // 完成按钮：任务完成 或者 玩家是创造模式 时可点击
            boolean isCreative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
            this.completeButton.active = blockEntity.isCompleted() || isCreative;

            // 取出按钮：只有当前数量 > 0 时才可点击
            this.takeButton.active = currentCount > 0;
        } else {
            this.completeButton.active = false;
            this.takeButton.active = false;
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

    /**
     * 根据当前进度获取颜色
     * @param currentCount 当前已放入数量
     * @param requiredCount 需求数量
     * @return 颜色值 (0xRRGGBB)
     */
    private int getProgressColor(int currentCount, int requiredCount) {
        if (requiredCount <= 0) {
            return 0xFFFFFF; // 白色
        }
        if (currentCount >= requiredCount) {
            return 0xFF55FF55; // 亮绿色 - 已完成
        }
        double ratio = (double) currentCount / requiredCount;
        if (ratio >= 0.75) {
            return 0xFF55FF55; // 绿色 - 进度良好
        } else if (ratio >= 0.5) {
            return 0xFFAAFF55; // 黄绿色
        } else if (ratio >= 0.25) {
            return 0xFFFFFF55; // 黄色 - 进度中等
        } else if (ratio > 0) {
            return 0xFFFFAA55; // 橙色 - 进度较慢
        } else {
            return 0xFFFF5555; // 红色 - 未开始
        }
    }

    /**
     * 渲染任务物品图标和进度文字（居中显示）
     */
    private void renderTaskItemIcon(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        String itemId = menu.getItemId();
        int requiredCount = menu.getRequiredCount();
        int currentCount = menu.getCurrentCount();  // 从 menu 获取当前已放入数量

        if (itemId == null || itemId.isEmpty()) return;
        if (requiredCount <= 0) return;

        ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
        if (itemResource == null) return;

        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
        if (item == null) return;

        // 创建物品堆叠用于渲染图标
        ItemStack itemStack = new ItemStack(item, Math.min(requiredCount, 64));

        // 计算居中位置
        // 图标大小 16x16，文字宽度需要计算
        String countText = currentCount + "/" + requiredCount;
        int textWidth = this.font.width(countText);

        // 总宽度 = 图标宽度(16) + 间距(4) + 文字宽度
        int totalWidth = 16 + 4 + textWidth;

        // 图标 X 坐标（相对于 GUI 左上角）
        int iconRelativeX = (BACKGROUND_WIDTH - totalWidth) / 2;
        // 图标 Y 坐标
        int iconY = 43;

        int iconX = guiLeft + iconRelativeX;
        int actualIconY = guiTop + iconY;

        // 渲染物品图标
        guiGraphics.renderItem(itemStack, iconX, actualIconY);

        // 文字 X 坐标（图标右侧）
        int textX = iconX + 16 + 4;
        int textY = actualIconY + (16 - this.font.lineHeight) / 2 + 1; // 垂直居中对齐

        // 根据进度获取颜色
        int textColor = getProgressColor(currentCount, requiredCount);

        // 渲染文字
        guiGraphics.drawString(this.font, countText, textX, textY, textColor, true);
    }
}