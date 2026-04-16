// 文件路径: com/example/examplemod/gui/ConstructionGUI.java
package com.example.examplemod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class ConstructionGUI extends Screen {

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int SPACING = 2;

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/construction_bg.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int guiType;
    private ResourceLocation currentIcon;
    private String mapName;

    private float scrollPosition = 0.0f;
    private boolean isDragging = false;

    private int scrollAreaTop;
    private int scrollAreaBottom;
    private int scrollAreaHeight;

    private List<InfoBox> infoBoxes = new ArrayList<>();
    private int totalContentHeight;

    // 缓存的数值（从网络同步）
    private long cachedValue = 0;
    private boolean hasRequestedDispatch = false;
    private UUID playerId;

    private class InfoBox {
        int x, y, width, height;
        int level;

        InfoBox(int x, int y, int width, int height, int level) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.level = level;
        }
    }

    public ConstructionGUI(int type) {
        super(Component.literal("地区建设"));
        this.guiType = type;

        if (type == REGION_WULING) {
            currentIcon = ICON_WLDQ;
            mapName = "武陵";
        } else {
            currentIcon = ICON_SHGDDQ;
            mapName = "四号谷地";
        }

        if (Minecraft.getInstance().player != null) {
            this.playerId = Minecraft.getInstance().player.getUUID();
        }
    }

    /**
     * 请求服务端同步调度券数据
     */
    private void requestDispatchData() {
        if (playerId != null && !hasRequestedDispatch) {
            hasRequestedDispatch = true;
            DispatchDataRequestPacket packet = new DispatchDataRequestPacket(playerId);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
        }
    }

    /**
     * 从服务端接收更新后的调度券数据
     */
    public void updateDispatchData(long wulingAmount, long sihaoAmount) {
        if (guiType == REGION_WULING) {
            this.cachedValue = wulingAmount;
        } else {
            this.cachedValue = sihaoAmount;
        }
    }

    private String formatValue(long value) {
        if (value >= 10000) {
            double val = value / 10000.0;
            if (val == (long)val) {
                return (long)val + "万/" + "3000万";
            } else {
                return String.format("%.1f万/3000万", val);
            }
        } else {
            return value + "/3000万";
        }
    }

    @Override
    protected void init() {
        super.init();

        // 请求调度券数据
        requestDispatchData();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        Button closeButton = new Button(closeButtonX, closeButtonY, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.literal(""),
                button -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.setScreen(new ShopGUI(guiType));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = this.isHovered() ? 0xA0FFFFFF : 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = this.isHovered() ? 0xFFC0C0C0 : 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                String backspaceIcon = "←";
                int textWidth = minecraft.font.width(backspaceIcon);
                int textX = this.getX() + (this.width - textWidth) / 2;
                int textY = this.getY() + (this.height - 9) / 2;

                guiGraphics.drawString(minecraft.font, backspaceIcon, textX, textY, 0xFFFFFF, true);
            }
        };
        this.addRenderableWidget(closeButton);

        scrollAreaTop = guiY + 35;
        scrollAreaBottom = guiY + GUI_HEIGHT - 30;
        scrollAreaHeight = scrollAreaBottom - scrollAreaTop;

        totalContentHeight = 6 * 120;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 不再每2秒从本地更新，只显示网络同步的数据
        String displayText;
        if (cachedValue == 0 && !hasRequestedDispatch) {
            displayText = "加载中.../3000万";
        } else {
            displayText = formatValue(cachedValue);
        }

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.fill(0, 0, this.width, this.height, 0x88000000);
        RenderSystem.disableBlend();

        RenderSystem.enableBlend();
        guiGraphics.blit(BACKGROUND_TEXTURE, guiX, guiY,
                GUI_WIDTH, GUI_HEIGHT,
                0, 0, GUI_WIDTH, GUI_HEIGHT,
                GUI_WIDTH, GUI_HEIGHT);
        RenderSystem.disableBlend();

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        String topLeftText = "//地区建设 /地区建设等级总览";
        int topLeftTextX = guiX + 5;
        int topLeftTextY = guiY + 5;
        guiGraphics.drawString(this.font, topLeftText, topLeftTextX, topLeftTextY, 0xFFFFFF, true);

        int textWidth = this.font.width(displayText);
        int textY = closeButtonY + (CLOSE_BUTTON_SIZE - 9) / 2;
        int textX = closeButtonX - textWidth - SPACING;
        int iconX = textX - ICON_SIZE - SPACING;
        int iconY = closeButtonY + (CLOSE_BUTTON_SIZE - ICON_SIZE) / 2;

        RenderSystem.enableBlend();
        guiGraphics.blit(currentIcon, iconX, iconY,
                ICON_SIZE, ICON_SIZE,
                0, 0, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE);
        guiGraphics.drawString(this.font, displayText, textX, textY, 0xFFFFFF, true);
        RenderSystem.disableBlend();

        int bottomBarY = guiY + GUI_HEIGHT - 25;
        int bottomBarHeight = 25;

        guiGraphics.fill(guiX, bottomBarY, guiX + GUI_WIDTH, bottomBarY + bottomBarHeight, 0xFF404040);

        int leftMargin = 30;
        int centerY = bottomBarY + bottomBarHeight / 2;

        String lvText = "LV.";
        String levelNum = "6";
        int lvTextWidth = this.font.width(lvText);

        guiGraphics.drawString(this.font, lvText, guiX + leftMargin, centerY - 4, 0xFFFFFF, false);

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(guiX + leftMargin + lvTextWidth, centerY - 7, 0);
        pose.scale(1.5F, 1.5F, 1.0F);
        guiGraphics.drawString(this.font, levelNum, 0, 0, 0xFFFFFF, false);
        pose.popPose();

        int buttonWidth = 80;
        int buttonHeight = 16;
        int buttonX = guiX + GUI_WIDTH - buttonWidth - 20;
        int buttonY = bottomBarY + (bottomBarHeight - buttonHeight) / 2;

        guiGraphics.fill(buttonX, buttonY, buttonX + buttonWidth, buttonY + buttonHeight, 0x80FFFFFF);
        guiGraphics.renderOutline(buttonX, buttonY, buttonWidth, buttonHeight, 0xFF808080);

        String buttonText = "建设值来源";
        int buttonTextWidth = this.font.width(buttonText);
        int buttonTextX = buttonX + (buttonWidth - buttonTextWidth) / 2;
        int buttonTextY = buttonY + (buttonHeight - 9) / 2;
        guiGraphics.drawString(this.font, buttonText, buttonTextX, buttonTextY, 0xFFFFFF, false);

        int progressEndX = buttonX - 20;
        int progressStartX = guiX + leftMargin + lvTextWidth + 30 + 15;

        String topText = "当前建设顶级";
        String rightText = "7595/-";

        int topTextY = bottomBarY + 4;
        int rightTextWidth = this.font.width(rightText);
        int progressBarY = topTextY + 9 + 1;

        guiGraphics.drawString(this.font, topText, progressStartX, topTextY, 0xFFFFFF, false);
        guiGraphics.drawString(this.font, rightText, progressEndX - rightTextWidth, topTextY, 0xFFFFFF, false);
        guiGraphics.fill(progressStartX, progressBarY, progressEndX, progressBarY + 2, 0xFF00FFFF);

        int scrollBarX = guiX + GUI_WIDTH - 36;
        int scrollBarWidth = 6;

        scrollAreaTop = guiY + 35;
        scrollAreaBottom = bottomBarY - 5;
        scrollAreaHeight = scrollAreaBottom - scrollAreaTop;

        guiGraphics.fill(scrollBarX, scrollAreaTop, scrollBarX + scrollBarWidth, scrollAreaBottom, 0xFFA0A0A0);

        int sliderHeight = Math.max(20, (int)((float)scrollAreaHeight * scrollAreaHeight / totalContentHeight));
        int sliderY = scrollAreaTop + (int)(scrollPosition * (scrollAreaHeight - sliderHeight));

        guiGraphics.fill(scrollBarX, sliderY, scrollBarX + scrollBarWidth, sliderY + sliderHeight, 0xFF606060);

        if (isDragging) {
            int newSliderY = mouseY - sliderHeight / 2;
            if (newSliderY < scrollAreaTop) newSliderY = scrollAreaTop;
            if (newSliderY > scrollAreaBottom - sliderHeight) newSliderY = scrollAreaBottom - sliderHeight;
            scrollPosition = (float)(newSliderY - scrollAreaTop) / (scrollAreaHeight - sliderHeight);
        }

        int maxScrollOffset = Math.max(0, totalContentHeight - scrollAreaHeight);
        int scrollOffset = (int)(scrollPosition * maxScrollOffset);

        int infoBoxWidth = GUI_WIDTH - 100;

        infoBoxes.clear();
        for (int i = 0; i < 6; i++) {
            int level = 6 - i;
            int boxY = scrollAreaTop + i * 120 - scrollOffset;
            infoBoxes.add(new InfoBox(guiX + 50, boxY, infoBoxWidth, 110, level));
        }

        guiGraphics.enableScissor(guiX + 50, scrollAreaTop, guiX + 50 + infoBoxWidth, scrollAreaBottom);

        for (InfoBox box : infoBoxes) {
            guiGraphics.fill(box.x, box.y, box.x + box.width, box.y + box.height, 0xFFF0F0F0);
            guiGraphics.renderOutline(box.x, box.y, box.width, box.height, 0xFFC0C0C0);

            String lvPrefix = "LV.";
            String lvNum = String.valueOf(box.level);

            guiGraphics.drawString(this.font, lvPrefix, box.x + 20, box.y + 15, 0x333333, false);

            pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(box.x + 20 + this.font.width(lvPrefix), box.y + 12, 0);
            pose.scale(1.3F, 1.3F, 1.0F);
            guiGraphics.drawString(this.font, lvNum, 0, 0, 0x333333, false);
            pose.popPose();

            int claimButtonWidth = 40;
            int claimButtonHeight = 16;
            int claimButtonX = box.x + box.width - claimButtonWidth - 20;
            int claimButtonY = box.y + 15;

            guiGraphics.fill(claimButtonX, claimButtonY,
                    claimButtonX + claimButtonWidth, claimButtonY + claimButtonHeight,
                    0x80FFFFFF);
            guiGraphics.renderOutline(claimButtonX, claimButtonY, claimButtonWidth, claimButtonHeight, 0xFF808080);

            String claimText = "领取";
            int claimTextWidth = this.font.width(claimText);
            int claimTextX = claimButtonX + (claimButtonWidth - claimTextWidth) / 2;
            int claimTextY = claimButtonY + (claimButtonHeight - 9) / 2;
            guiGraphics.drawString(this.font, claimText, claimTextX, claimTextY, 0x333333, false);

            int squareSize = claimButtonHeight;
            int squareSpacing = 5;
            int squareStartX = claimButtonX - 10 - 5 * (squareSize + squareSpacing);

            for (int j = 0; j < 5; j++) {
                int squareX = squareStartX + j * (squareSize + squareSpacing);
                int squareY = box.y + 15;
                guiGraphics.fill(squareX, squareY, squareX + squareSize, squareY + squareSize, 0xFF606060);
                guiGraphics.renderOutline(squareX, squareY, squareSize, squareSize, 0xFF808080);
            }

            String milestoneText = "里程碑奖励";
            int milestoneTextX = squareStartX - 10 - this.font.width(milestoneText);
            guiGraphics.drawString(this.font, milestoneText, milestoneTextX, box.y + 15 + squareSize/2 - 4, 0x333333, false);

            int textRowY = box.y + 15 + squareSize + 15;
            int rowHeight = 12;
            int rowSpacing = 5;

            for (int k = 0; k < 3; k++) {
                int rowY = textRowY + k * (rowHeight + rowSpacing);
                guiGraphics.fill(box.x + 10, rowY, box.x + box.width - 10, rowY + rowHeight, 0xFF606060);
            }
        }

        guiGraphics.disableScissor();

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int scrollBarX = guiX + GUI_WIDTH - 36;
        int scrollBarWidth = 6;

        scrollAreaTop = guiY + 35;
        scrollAreaBottom = guiY + GUI_HEIGHT - 30;
        scrollAreaHeight = scrollAreaBottom - scrollAreaTop;

        int sliderHeight = Math.max(20, (int)((float)scrollAreaHeight * scrollAreaHeight / totalContentHeight));
        int sliderY = scrollAreaTop + (int)(scrollPosition * (scrollAreaHeight - sliderHeight));

        if (mouseX >= scrollBarX && mouseX < scrollBarX + scrollBarWidth &&
                mouseY >= sliderY && mouseY < sliderY + sliderHeight && button == 0) {
            isDragging = true;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && isDragging) {
            isDragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}