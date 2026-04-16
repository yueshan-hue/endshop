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

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class EnvironmentMonitorGUI extends Screen {

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int SPACING = 2;

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/yuanjiao_bg.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int guiType;
    private ResourceLocation currentIcon;
    private String mapName;
    private long cachedValue = 0;
    private boolean hasRequested = false;
    private UUID playerId;

    public EnvironmentMonitorGUI(int type) {
        super(Component.literal("城郊检测终端"));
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

    private void requestDispatchData() {
        if (playerId != null && !hasRequested) {
            hasRequested = true;
            DispatchDataRequestPacket packet = new DispatchDataRequestPacket(playerId);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
        }
    }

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
                return (long)val + "万/3000万";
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

        requestDispatchData();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        // 叉号按钮 - 关闭当前GUI
        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        Button closeButton = new Button(closeButtonX, closeButtonY, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.literal(""),
                button -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.setScreen(null);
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

        // 单个标签按钮 - 城郊检测终端
        int tabY = guiY + 5 + 9 + 5;
        int tabX = guiX + 10;
        int tabWidth = this.font.width("城郊检测终端") + 20;

        Button tabButton = new Button(tabX, tabY, tabWidth, 16,
                Component.literal("城郊检测终端"),
                button -> {
                    // 标签点击刷新数据
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                boolean isHovered = this.isHovered();

                int backgroundColor = isHovered ? 0xFFA0A0A0 : 0xFF4A90E2;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFF2A70C0);

                int textColor = 0xFFFFFF;
                int textX = this.getX() + 5;
                int textY = this.getY() + (this.height - 9) / 2;
                guiGraphics.drawString(minecraft.font, "城郊检测终端", textX, textY, textColor, false);
            }
        };
        this.addRenderableWidget(tabButton);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        String displayText;
        if (cachedValue == 0 && !hasRequested) {
            displayText = "加载中.../3000万";
        } else {
            displayText = formatValue(cachedValue);
        }

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        // 背景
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

        // 左上角文字
        String topLeftText = "//地区建设 /城郊检测终端";
        int topLeftTextX = guiX + 5;
        int topLeftTextY = guiY + 5;
        guiGraphics.drawString(this.font, topLeftText, topLeftTextX, topLeftTextY, 0xFFFFFF, true);

        // 右上角调度券显示
        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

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

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}