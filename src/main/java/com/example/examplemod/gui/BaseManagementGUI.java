// 文件路径: com/example/examplemod/gui/BaseManagementGUI.java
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
public class BaseManagementGUI extends Screen {

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int SQUARE_SIZE = 24;
    private static final int SPACING = 2;

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/basemanagement_bg.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    private static final ResourceLocation SQUARE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/square.png");

    private static final ResourceLocation LONG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/long.png");

    private static final ResourceLocation FARM_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/farm.png");

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int guiType;
    private ResourceLocation currentIcon;
    private String mapName;

    private int buttonX, buttonY, buttonWidth, buttonHeight;
    private int squareX, squareY;
    private int longImageX, longImageWidth, longImageY, longImageHeight;

    private float scrollPosition = 0.5f;
    private boolean isDragging = false;
    private int sliderX, sliderY, sliderWidth, sliderHeight;
    private int tradeValue = 1;

    // 缓存的数值（从网络同步）
    private long cachedValue = 0;
    private boolean hasRequestedDispatch = false;
    private UUID playerId;

    public BaseManagementGUI(int type) {
        super(Component.literal("据点管理"));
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

        buttonY = guiY + 5 + 9 + 5;
        buttonX = guiX + 10;
        buttonWidth = 200;
        buttonHeight = SQUARE_SIZE + 8;

        Button customButton = new Button(buttonX, buttonY, buttonWidth, buttonHeight,
                Component.literal(""),
                button -> {
                    Minecraft.getInstance().player.sendSystemMessage(Component.literal("点击了天王坪援建点"));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                boolean isHovered = this.isHovered();

                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        isHovered ? 0xFFE0E0E0 : 0xFFF0F0F0);

                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height,
                        isHovered ? 0xFFC0C0C0 : 0xFFA0A0A0);

                squareX = this.getX() + 8;
                squareY = this.getY() + (this.height - SQUARE_SIZE) / 2;

                RenderSystem.enableBlend();
                guiGraphics.blit(SQUARE_TEXTURE,
                        squareX, squareY,
                        SQUARE_SIZE, SQUARE_SIZE,
                        0, 0,
                        88, 88,
                        88, 88);

                int buttonBottomY = this.getY() + this.height;
                int guiBottomY = guiY + GUI_HEIGHT;
                longImageHeight = guiBottomY - buttonBottomY;
                float scale = (float) longImageHeight / 789;
                longImageWidth = (int) (171 * scale);
                longImageX = squareX + (SQUARE_SIZE - longImageWidth) / 2;
                longImageY = buttonBottomY;

                if (longImageHeight > 0) {
                    guiGraphics.blit(LONG_TEXTURE,
                            longImageX, longImageY,
                            longImageWidth, longImageHeight,
                            0, 0,
                            171, 789,
                            171, 789);
                }

                int textX = squareX + SQUARE_SIZE + 10;
                int lineHeight = 9;
                int totalTextHeight = lineHeight * 2 + 2;
                int textY = this.getY() + (this.height - totalTextHeight) / 2;

                guiGraphics.drawString(minecraft.font, "天王坪援建点", textX, textY, 0x333333, false);
                guiGraphics.drawString(minecraft.font, "LV.2", textX, textY + lineHeight + 2, 0x666666, false);
                RenderSystem.disableBlend();
            }
        };
        this.addRenderableWidget(customButton);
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

        String topLeftText = "//地区建设 /据点管理";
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

        int contentX = longImageX + longImageWidth + 8;
        int currentY = buttonY + buttonHeight + 3;

        int maxWidth = guiX + GUI_WIDTH - contentX - 8;

        if (contentX < guiX + GUI_WIDTH - 40) {
            var pose = guiGraphics.pose();

            pose.pushPose();
            pose.translate(contentX, currentY, 0);
            pose.scale(1.3F, 1.3F, 1.0F);
            guiGraphics.drawString(this.font, "天王坪援建点", 0, 0, 0xFFFFFF, false);
            pose.popPose();

            currentY += 12;
            guiGraphics.drawString(this.font, "景玉谷", contentX, currentY, 0xFFFFFF, false);

            currentY += 10;
            pose.pushPose();
            pose.translate(contentX, currentY, 0);
            pose.scale(1.3F, 1.3F, 1.0F);
            guiGraphics.drawString(this.font, "LV.2", 0, 0, 0xFFFFFF, false);
            pose.popPose();

            currentY += 15;
            int farmImageHeight = 35;
            float farmScale = (float) farmImageHeight / 230;
            int farmImageWidth = (int) (602 * farmScale);

            if (farmImageWidth > maxWidth) {
                farmImageWidth = maxWidth;
                farmImageHeight = (int) (230 * ((float) farmImageWidth / 602));
            }

            guiGraphics.blit(FARM_TEXTURE, contentX, currentY, farmImageWidth, farmImageHeight, 0, 0, 602, 230, 602, 230);

            currentY += farmImageHeight + 3;
            String descText = "在清波寨寨民和武陵城天师的“联手”建设下，复合式农场初具雏形。然而，这项工程还远远称不上准备妥善。";
            int textMaxWidth = buttonWidth;

            List<String> lines = new ArrayList<>();
            StringBuilder currentLine = new StringBuilder();

            for (int i = 0; i < descText.length(); i++) {
                String word = descText.substring(i, i + 1);
                String testLine = currentLine.toString() + word;
                if (this.font.width(testLine) <= textMaxWidth) {
                    currentLine.append(word);
                } else {
                    if (currentLine.length() > 0) {
                        lines.add(currentLine.toString());
                    }
                    currentLine = new StringBuilder(word);
                }
            }
            if (currentLine.length() > 0) {
                lines.add(currentLine.toString());
            }

            for (String line : lines) {
                if (currentY < guiY + GUI_HEIGHT - 40) {
                    guiGraphics.drawString(this.font, line, contentX, currentY, 0xFFFFFF, false);
                    currentY += 9;
                }
            }

            currentY += 3;
            String[] tags = {"流湍急", "样本采集", "防御对抗"};
            int tagSpacing = 3;
            int tagPadding = 6;
            int tagHeight = 14;
            int tagX = contentX;

            for (String tag : tags) {
                if (currentY + tagHeight < guiY + GUI_HEIGHT - 30) {
                    int tagWidth = this.font.width(tag) + tagPadding * 2;
                    if (tagX + tagWidth > guiX + GUI_WIDTH - 8) {
                        tagWidth = guiX + GUI_WIDTH - 8 - tagX;
                    }
                    guiGraphics.fill(tagX, currentY, tagX + tagWidth, currentY + tagHeight, 0xFFE0E0E0);
                    guiGraphics.renderOutline(tagX, currentY, tagWidth, tagHeight, 0xFFC0C0C0);
                    int tagTextX = tagX + (tagWidth - this.font.width(tag)) / 2;
                    int tagTextY = currentY + (tagHeight - 9) / 2;
                    guiGraphics.drawString(this.font, tag, tagTextX, tagTextY, 0x333333, false);
                    tagX += tagWidth + tagSpacing;
                }
            }

            currentY += tagHeight + 5;
            if (currentY + buttonHeight < guiY + GUI_HEIGHT - 3) {
                String line1 = "据点每生产1张调度券有20%几率额外生产1张";
                String line2 = "交易货物每获得1张调度券有20%几率额外获得1张";
                int line1Width = this.font.width(line1);
                int line2Width = this.font.width(line2);
                int maxLineWidth = Math.max(line1Width, line2Width);

                int leftOffset = 6 + SQUARE_SIZE + 6;
                int bottomButtonWidth = leftOffset + maxLineWidth + 6;

                if (bottomButtonWidth > maxWidth) {
                    bottomButtonWidth = maxWidth;
                }

                int bottomButtonHeight = SQUARE_SIZE + 6;
                int bottomButtonX = contentX;
                int bottomButtonY = currentY;

                guiGraphics.fill(bottomButtonX, bottomButtonY,
                        bottomButtonX + bottomButtonWidth, bottomButtonY + bottomButtonHeight,
                        0xFFFFFFFF);
                guiGraphics.renderOutline(bottomButtonX, bottomButtonY, bottomButtonWidth, bottomButtonHeight, 0xFFA0A0A0);

                int bottomSquareX = bottomButtonX + 6;
                int bottomSquareY = bottomButtonY + (bottomButtonHeight - SQUARE_SIZE) / 2;
                guiGraphics.blit(SQUARE_TEXTURE, bottomSquareX, bottomSquareY, SQUARE_SIZE, SQUARE_SIZE, 0, 0, 88, 88, 88, 88);

                int bottomTextX = bottomSquareX + SQUARE_SIZE + 6;
                int bottomTextY1 = bottomButtonY + 5;
                int bottomTextY2 = bottomButtonY + bottomButtonHeight - 12;

                guiGraphics.drawString(this.font, line1, bottomTextX, bottomTextY1, 0x333333, false);
                guiGraphics.drawString(this.font, line2, bottomTextX, bottomTextY2, 0x333333, false);

                int tradeAreaX = bottomButtonX + bottomButtonWidth + 5;
                int tradeAreaWidth = guiX + GUI_WIDTH - 5 - tradeAreaX;

                if (tradeAreaWidth > 30) {
                    String tradeText = "交易数量:" + tradeValue;
                    int tradeTextWidth = this.font.width(tradeText);
                    int tradeTextX = tradeAreaX + (tradeAreaWidth - tradeTextWidth) / 2;
                    guiGraphics.drawString(this.font, tradeText, tradeTextX, bottomButtonY - 15, 0xFFFFFF, false);

                    sliderX = tradeAreaX;
                    sliderY = bottomButtonY - 5;
                    sliderWidth = tradeAreaWidth;
                    sliderHeight = 4;

                    guiGraphics.fill(sliderX, sliderY, sliderX + sliderWidth, sliderY + sliderHeight, 0xFFA0A0A0);

                    int sliderKnobX = sliderX + (int)((sliderWidth - 6) * scrollPosition);
                    int sliderKnobY = sliderY - 3;
                    int sliderKnobSize = 10;

                    boolean knobHovered = mouseX >= sliderKnobX && mouseX < sliderKnobX + sliderKnobSize &&
                            mouseY >= sliderKnobY && mouseY < sliderKnobY + sliderKnobSize;

                    guiGraphics.fill(sliderKnobX, sliderKnobY,
                            sliderKnobX + sliderKnobSize, sliderKnobY + sliderKnobSize,
                            knobHovered ? 0xFFE0E0E0 : 0xFFFFFFFF);
                    guiGraphics.renderOutline(sliderKnobX, sliderKnobY, sliderKnobSize, sliderKnobSize, 0xFF808080);

                    if (isDragging) {
                        int newKnobX = mouseX - sliderKnobSize / 2;
                        if (newKnobX < sliderX) newKnobX = sliderX;
                        if (newKnobX > sliderX + sliderWidth - sliderKnobSize) newKnobX = sliderX + sliderWidth - sliderKnobSize;
                        scrollPosition = (float)(newKnobX - sliderX) / (sliderWidth - sliderKnobSize);
                        tradeValue = (int)(1 + scrollPosition * 9);
                    }

                    int tradeButtonWidth = tradeAreaWidth;
                    int tradeButtonHeight = bottomButtonHeight / 2;
                    int tradeButtonY = bottomButtonY + (bottomButtonHeight - tradeButtonHeight) / 2;

                    if (tradeButtonWidth > 0) {
                        guiGraphics.fill(tradeAreaX, tradeButtonY,
                                tradeAreaX + tradeButtonWidth, tradeButtonY + tradeButtonHeight,
                                0xFFFFFFFF);
                        guiGraphics.renderOutline(tradeAreaX, tradeButtonY, tradeButtonWidth, tradeButtonHeight, 0xFFA0A0A0);

                        String tradeBtnText = "交易";
                        int tradeBtnTextWidth = this.font.width(tradeBtnText);
                        int tradeBtnTextX = tradeAreaX + (tradeButtonWidth - tradeBtnTextWidth) / 2;
                        int tradeBtnTextY = tradeButtonY + (tradeButtonHeight - 9) / 2;
                        guiGraphics.drawString(this.font, tradeBtnText, tradeBtnTextX, tradeBtnTextY, 0x333333, false);
                    }
                }
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= sliderX && mouseX < sliderX + sliderWidth &&
                mouseY >= sliderY - 3 && mouseY < sliderY - 3 + 10 && button == 0) {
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