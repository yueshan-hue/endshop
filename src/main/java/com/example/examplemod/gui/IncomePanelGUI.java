package com.example.examplemod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class IncomePanelGUI extends Screen {

    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    private final int guiType;
    private ResourceLocation currentIcon;
    private String selectedDate = "今天";

    private int panelX, panelY, panelWidth, panelHeight;
    private int closeButtonX, closeButtonY, closeButtonWidth, closeButtonHeight;
    private ShopGUI parentGUI;

    public IncomePanelGUI(int type, ShopGUI parent) {
        super(Component.literal("收支简报"));
        this.guiType = type;
        this.parentGUI = parent;

        if (type == 1-1) {
            currentIcon = ICON_WLDQ;
        } else {
            currentIcon = ICON_SHGDDQ;
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (parentGUI != null) {
            parentGUI.render(guiGraphics, mouseX, mouseY, partialTick);
        }

        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        int closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;
        panelHeight = (guiY + 225) - panelY;

        String btnText = "收支简报";
        int btnTextWidth = this.font.width(btnText);
        closeButtonWidth = btnTextWidth + 10;
        closeButtonHeight = 16;
        int closeBtnX = panelX - 5;
        int closeBtnY = panelY + 5;

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);

        guiGraphics.fill(panelX, panelY,
                panelX + panelWidth, panelY + panelHeight,
                0xFFC0C0C0);

        guiGraphics.renderOutline(panelX, panelY, panelWidth, panelHeight, 0xFF808080);

        boolean hovered = mouseX >= closeBtnX && mouseX < closeBtnX + closeButtonWidth &&
                mouseY >= closeBtnY && mouseY < closeBtnY + closeButtonHeight;

        int btnBgColor = hovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(closeBtnX, closeBtnY,
                closeBtnX + closeButtonWidth, closeBtnY + closeButtonHeight,
                btnBgColor);

        guiGraphics.renderOutline(closeBtnX, closeBtnY, closeButtonWidth, closeButtonHeight, 0xFF808080);

        int btnTextX = closeBtnX + 5;
        int btnTextY = closeBtnY + (closeButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, btnText, btnTextX, btnTextY, 0x333333, false);

        String dateLabelText = "日期";
        int dateTextX = panelX + 5;
        int dateTextY = closeBtnY + closeButtonHeight + 10;
        guiGraphics.drawString(this.font, dateLabelText, dateTextX, dateTextY, 0x333333, false);

        int dateButtonsY = dateTextY + 9 + 5;
        int dateButtonWidth = (panelWidth - 10 - 6) / 3;
        int dateButtonHeight = 16;

        int beforeYesterdayX = panelX + 5;
        boolean beforeSelected = selectedDate.equals("前天");
        boolean beforeHovered = mouseX >= beforeYesterdayX && mouseX < beforeYesterdayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;
        int beforeBgColor = beforeSelected ? 0xFF4A90E2 : (beforeHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.fill(beforeYesterdayX, dateButtonsY,
                beforeYesterdayX + dateButtonWidth, dateButtonsY + dateButtonHeight,
                beforeBgColor);
        guiGraphics.renderOutline(beforeYesterdayX, dateButtonsY, dateButtonWidth, dateButtonHeight, 0xFF808080);
        String beforeText = "前天";
        int beforeTextColor = beforeSelected ? 0xFFFFFFFF : 0x333333;
        int beforeTextX = beforeYesterdayX + (dateButtonWidth - this.font.width(beforeText)) / 2;
        int beforeTextY = dateButtonsY + (dateButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, beforeText, beforeTextX, beforeTextY, beforeTextColor, false);

        int yesterdayX = beforeYesterdayX + dateButtonWidth + 3;
        boolean yesterdaySelected = selectedDate.equals("昨天");
        boolean yesterdayHovered = mouseX >= yesterdayX && mouseX < yesterdayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;
        int yesterdayBgColor = yesterdaySelected ? 0xFF4A90E2 : (yesterdayHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.fill(yesterdayX, dateButtonsY,
                yesterdayX + dateButtonWidth, dateButtonsY + dateButtonHeight,
                yesterdayBgColor);
        guiGraphics.renderOutline(yesterdayX, dateButtonsY, dateButtonWidth, dateButtonHeight, 0xFF808080);
        String yesterdayText = "昨天";
        int yesterdayTextColor = yesterdaySelected ? 0xFFFFFFFF : 0x333333;
        int yesterdayTextX = yesterdayX + (dateButtonWidth - this.font.width(yesterdayText)) / 2;
        int yesterdayTextY = dateButtonsY + (dateButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, yesterdayText, yesterdayTextX, yesterdayTextY, yesterdayTextColor, false);

        int todayX = yesterdayX + dateButtonWidth + 3;
        boolean todaySelected = selectedDate.equals("今天");
        boolean todayHovered = mouseX >= todayX && mouseX < todayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;
        int todayBgColor = todaySelected ? 0xFF4A90E2 : (todayHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.fill(todayX, dateButtonsY,
                todayX + dateButtonWidth, dateButtonsY + dateButtonHeight,
                todayBgColor);
        guiGraphics.renderOutline(todayX, dateButtonsY, dateButtonWidth, dateButtonHeight, 0xFF808080);
        String todayText = "今天";
        int todayTextColor = todaySelected ? 0xFFFFFFFF : 0x333333;
        int todayTextX = todayX + (dateButtonWidth - this.font.width(todayText)) / 2;
        int todayTextY = dateButtonsY + (dateButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, todayText, todayTextX, todayTextY, todayTextColor, false);

        int incomeExpenseY = dateButtonsY + dateButtonHeight + 2;

        String incomeText = "收入";
        int incomeTextX = panelX + 5;
        guiGraphics.drawString(this.font, incomeText, incomeTextX, incomeExpenseY, 0x333333, false);

        String expenseText = "支出";
        int expenseTextWidth = this.font.width(expenseText);
        int expenseTextX = panelX + panelWidth - expenseTextWidth - 5;
        guiGraphics.drawString(this.font, expenseText, expenseTextX, incomeExpenseY, 0x333333, false);

        int zeroY = incomeExpenseY + 9 + 2;

        int incomeIconX = panelX + 5;
        int incomeIconY = zeroY;
        RenderSystem.enableBlend();
        guiGraphics.blit(currentIcon, incomeIconX, incomeIconY,
                ICON_SIZE, ICON_SIZE,
                0, 0, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE);

        String incomeZero = "0";
        int incomeZeroX = incomeIconX + ICON_SIZE + 2;
        int incomeZeroY = zeroY + (ICON_SIZE - 9) / 2;
        guiGraphics.drawString(this.font, incomeZero, incomeZeroX, incomeZeroY, 0x0000FF, false);

        String expenseZero = "0";
        int expenseZeroWidth = this.font.width(expenseZero);
        int expenseIconX = panelX + panelWidth - ICON_SIZE - 5;
        int expenseIconY = zeroY;
        guiGraphics.blit(currentIcon, expenseIconX, expenseIconY,
                ICON_SIZE, ICON_SIZE,
                0, 0, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE);

        int expenseZeroX = expenseIconX - expenseZeroWidth - 2;
        int expenseZeroY = zeroY + (ICON_SIZE - 9) / 2;
        guiGraphics.drawString(this.font, expenseZero, expenseZeroX, expenseZeroY, 0xFF0000, false);

        int progressBarY = zeroY + ICON_SIZE + 5;
        int progressBarHeight = 8;
        int progressBarWidth = panelWidth - 10;

        guiGraphics.renderOutline(panelX + 5, progressBarY, progressBarWidth, progressBarHeight, 0xFF808080);

        int blueProgressWidth = (int)(progressBarWidth * 0.99);
        guiGraphics.fill(panelX + 5, progressBarY,
                panelX + 5 + blueProgressWidth, progressBarY + progressBarHeight,
                0xFF0000FF);

        int redProgressWidth = progressBarWidth - blueProgressWidth;
        if (redProgressWidth > 0) {
            guiGraphics.fill(panelX + 5 + blueProgressWidth, progressBarY,
                    panelX + 5 + blueProgressWidth + redProgressWidth, progressBarY + progressBarHeight,
                    0xFFFF0000);
        }

        int darkBoxY = panelY + panelHeight - 25;
        int infoY = progressBarY + progressBarHeight + (darkBoxY - (progressBarY + progressBarHeight)) / 2 - 4;

        String infoText = "暂无收支信息";
        int infoTextWidth = this.font.width(infoText);
        int infoTextX = panelX + (panelWidth - infoTextWidth) / 2;
        guiGraphics.drawString(this.font, infoText, infoTextX, infoY, 0x666666, false);

        int darkBoxHeight = 20;

        guiGraphics.fill(panelX + 5, darkBoxY,
                panelX + panelWidth - 5, darkBoxY + darkBoxHeight,
                0xFF404040);

        guiGraphics.renderOutline(panelX + 5, darkBoxY, panelWidth - 10, darkBoxHeight, 0xFF808080);

        String profitText = "当日净收益";
        int profitTextX = panelX + 10;
        int profitTextY = darkBoxY + (darkBoxHeight - 9) / 2;
        guiGraphics.drawString(this.font, profitText, profitTextX, profitTextY, 0xFFFFFF, false);

        String zeroProfit = "0";
        int zeroProfitWidth = this.font.width(zeroProfit);

        int profitIconX = panelX + panelWidth - 10 - ICON_SIZE;
        int profitIconY = darkBoxY + (darkBoxHeight - ICON_SIZE) / 2;
        guiGraphics.blit(currentIcon, profitIconX, profitIconY,
                ICON_SIZE, ICON_SIZE,
                0, 0, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE);

        int zeroProfitX = profitIconX - zeroProfitWidth - 2;
        int zeroProfitY = darkBoxY + (darkBoxHeight - 9) / 2;
        guiGraphics.drawString(this.font, zeroProfit, zeroProfitX, zeroProfitY, 0xFFFFFF, false);

        RenderSystem.disableBlend();

        pose.popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        int closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;

        String btnText = "收支简报";
        int btnTextWidth = this.font.width(btnText);
        int closeButtonWidth = btnTextWidth + 10;
        int closeButtonHeight = 16;
        int closeBtnX = panelX - 5;
        int closeBtnY = panelY + 5;

        boolean clickedCloseBtn = mouseX >= closeBtnX && mouseX < closeBtnX + closeButtonWidth &&
                mouseY >= closeBtnY && mouseY < closeBtnY + closeButtonHeight;

        if (clickedCloseBtn && button == 0) {
            Minecraft.getInstance().setScreen(new ShopGUI(guiType));
            return true;
        }

        int dateTextY = closeBtnY + closeButtonHeight + 10;
        int dateButtonsY = dateTextY + 9 + 5;
        int dateButtonWidth = (panelWidth - 10 - 6) / 3;
        int dateButtonHeight = 16;

        int beforeYesterdayX = panelX + 5;
        int yesterdayX = beforeYesterdayX + dateButtonWidth + 3;
        int todayX = yesterdayX + dateButtonWidth + 3;

        boolean clickedBefore = mouseX >= beforeYesterdayX && mouseX < beforeYesterdayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;
        boolean clickedYesterday = mouseX >= yesterdayX && mouseX < yesterdayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;
        boolean clickedToday = mouseX >= todayX && mouseX < todayX + dateButtonWidth &&
                mouseY >= dateButtonsY && mouseY < dateButtonsY + dateButtonHeight;

        if (clickedBefore && button == 0) {
            selectedDate = "前天";
            return true;
        }
        if (clickedYesterday && button == 0) {
            selectedDate = "昨天";
            return true;
        }
        if (clickedToday && button == 0) {
            selectedDate = "今天";
            return true;
        }

        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}