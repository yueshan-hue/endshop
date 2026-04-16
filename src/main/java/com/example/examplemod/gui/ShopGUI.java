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
public class ShopGUI extends Screen {

    private static final ResourceLocation BACKGROUND_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wldq.png");
    private static final ResourceLocation BACKGROUND_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgddq.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;

    private static final int BUTTON_WIDTH = 60;
    private static final int BUTTON_HEIGHT = 20;

    private static final int CLOSE_BUTTON_SIZE = 20;

    private static final int BASE_BUTTON_WIDTH = 150;
    private static final int BASE_BUTTON_HEIGHT = 50;

    private static final int SUB_BUTTON_HEIGHT = BASE_BUTTON_HEIGHT / 2;
    private static final int SUB_BUTTON_WIDTH = (BASE_BUTTON_WIDTH - 3) / 2;
    private static final int BUTTON_SPACING = 3;

    private static final int PROFIT_BUTTON_WIDTH = 52;
    private static final int PROFIT_BUTTON_HEIGHT = 29;

    private static final int ICON_SIZE = 12;
    private static final int SPACING = 2;

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int guiType;
    private ResourceLocation currentBackground;
    private ResourceLocation currentIcon;

    private int numberButtonX, numberButtonY, numberButtonWidth, numberButtonHeight;
    private int bigNumberX, bigNumberY;

    // 缓存的数值 - 只从网络同步更新
    private long cachedValue = 0;
    private UUID playerId;

    // 是否已经请求过数据
    private boolean hasRequested = false;

    public ShopGUI(int type) {
        super(Component.literal("商店界面"));
        this.guiType = type;

        if (type == REGION_WULING) {
            currentBackground = BACKGROUND_WLDQ;
            currentIcon = ICON_WLDQ;
        } else {
            currentBackground = BACKGROUND_SHGDDQ;
            currentIcon = ICON_SHGDDQ;
        }

        if (Minecraft.getInstance().player != null) {
            this.playerId = Minecraft.getInstance().player.getUUID();
        }
    }

    /**
     * 请求服务端同步调度券数据
     */
    private void requestDispatchData() {
        if (playerId != null && !hasRequested) {
            hasRequested = true;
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

        // 请求服务端同步调度券数据（只请求一次）
        requestDispatchData();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int switchButtonX = guiX + 5;
        int switchButtonY = guiY + GUI_HEIGHT / 2 - BUTTON_HEIGHT / 2;

        Button switchButton = new Button(switchButtonX, switchButtonY, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.literal("切换"),
                button -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (guiType == REGION_WULING) {
                        mc.setScreen(new ShopGUI(REGION_SIHAO));
                    } else {
                        mc.setScreen(new ShopGUI(REGION_WULING));
                    }
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                String text = "切换";
                int textWidth = minecraft.font.width(text);
                int textX = this.getX() + (this.width - textWidth) / 2;
                int textY = this.getY() + (this.height - 9) / 2;

                guiGraphics.drawString(minecraft.font, text, textX, textY, 0xFFFFFF, true);
            }
        };
        this.addRenderableWidget(switchButton);

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        Button closeButton = new Button(closeButtonX, closeButtonY, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.literal("×"),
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

                String text = "×";
                int textWidth = minecraft.font.width(text);
                int textX = this.getX() + (this.width - textWidth) / 2;
                int textY = this.getY() + (this.height - 9) / 2;

                guiGraphics.drawString(minecraft.font, text, textX, textY, 0xFFFFFF, true);
            }
        };
        this.addRenderableWidget(closeButton);

        int baseButtonX = closeButtonX + CLOSE_BUTTON_SIZE - BASE_BUTTON_WIDTH;
        int baseButtonY = closeButtonY + CLOSE_BUTTON_SIZE + 50;

        Button baseButton = new Button(baseButtonX, baseButtonY, BASE_BUTTON_WIDTH, BASE_BUTTON_HEIGHT,
                Component.literal("据点管理"),
                button -> {
                    Minecraft.getInstance().setScreen(new BaseManagementGUI(guiType));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                String text = "据点管理";
                int textX = this.getX() + 5;
                int textY = this.getY() + 5;

                var pose = guiGraphics.pose();
                pose.pushPose();
                pose.translate(textX, textY, 0);
                pose.scale(1.5F, 1.5F, 1.0F);
                guiGraphics.drawString(minecraft.font, text, 0, 0, 0xFFFFFF, true);
                pose.popPose();

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(baseButton);

        int subButtonsY = baseButtonY + BASE_BUTTON_HEIGHT + BUTTON_SPACING;

        int resourceButtonX = baseButtonX;

        Button resourceButton = new Button(resourceButtonX, subButtonsY, SUB_BUTTON_WIDTH, SUB_BUTTON_HEIGHT,
                Component.literal("物资调研"),
                button -> {
                    Minecraft.getInstance().setScreen(new ResourceGUI(guiType));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textX = this.getX() + 3;
                int textY = this.getY() + 3;
                guiGraphics.drawString(minecraft.font, "物资调研", textX, textY, 0xFFFFFF, true);

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(resourceButton);

        int warehouseButtonX = baseButtonX + SUB_BUTTON_WIDTH + BUTTON_SPACING;

        Button warehouseButton = new Button(warehouseButtonX, subButtonsY, SUB_BUTTON_WIDTH, SUB_BUTTON_HEIGHT,
                Component.literal("仓库节点"),
                button -> {
                    Minecraft.getInstance().setScreen(new WarehouseGUI(guiType));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textX = this.getX() + 3;
                int textY = this.getY() + 3;
                guiGraphics.drawString(minecraft.font, "仓库节点", textX, textY, 0xFFFFFF, true);

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(warehouseButton);

        int environmentButtonY = subButtonsY + SUB_BUTTON_HEIGHT + BUTTON_SPACING;

        // 在 ShopGUI.java 中找到 environmentButton 的定义部分（大约在第 200-230 行），将其修改为：

        Button environmentButton = new Button(resourceButtonX, environmentButtonY, SUB_BUTTON_WIDTH, SUB_BUTTON_HEIGHT,
                Component.literal("环境检测"),
                button -> {
                    Minecraft.getInstance().setScreen(new EnvironmentMonitorGUI(guiType));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textX = this.getX() + 3;
                int textY = this.getY() + 3;
                guiGraphics.drawString(minecraft.font, "环境检测", textX, textY, 0xFFFFFF, true);

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(environmentButton);

        // 前往主城按钮
        int cityNavButtonX = resourceButtonX + SUB_BUTTON_WIDTH + BUTTON_SPACING;
        int cityNavButtonY = environmentButtonY;

        Button cityNavButton = new Button(cityNavButtonX, cityNavButtonY, SUB_BUTTON_WIDTH, SUB_BUTTON_HEIGHT,
                Component.literal("前往主城"),
                button -> {
                    Minecraft.getInstance().setScreen(new CityNavigationGUI(guiType, this));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textX = this.getX() + 3;
                int textY = this.getY() + 3;
                guiGraphics.drawString(minecraft.font, "前往主城", textX, textY, 0xFFFFFF, true);

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(cityNavButton);

        int protocolCoreButtonY = cityNavButtonY + SUB_BUTTON_HEIGHT + BUTTON_SPACING;

        Button protocolCoreButton = new Button(resourceButtonX, protocolCoreButtonY, BASE_BUTTON_WIDTH, SUB_BUTTON_HEIGHT,
                Component.literal("协议核心存储"),
                button -> {
                    Minecraft.getInstance().setScreen(new ProtocolCoreStorageGUI(guiType, this));
                },
                (component) -> Component.literal("")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textX = this.getX() + 3;
                int textY = this.getY() + 3;
                guiGraphics.drawString(minecraft.font, "协议核心存储", textX, textY, 0xFFFFFF, true);

                if (this.isHovered()) {
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, 0xFFC0C0C0);
                }
            }
        };
        this.addRenderableWidget(protocolCoreButton);

        int profitButtonX = baseButtonX + BASE_BUTTON_WIDTH - PROFIT_BUTTON_WIDTH;
        int profitButtonY = baseButtonY - PROFIT_BUTTON_HEIGHT - 3;

        Button profitButton = new Button(profitButtonX, profitButtonY, PROFIT_BUTTON_WIDTH, PROFIT_BUTTON_HEIGHT,
                Component.literal("收支简报"),
                button -> {
                    Minecraft.getInstance().setScreen(new IncomePanelGUI(guiType, this));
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

                String text = "收支简报";
                int textWidth = minecraft.font.width(text);
                int textX = this.getX() + (this.width - textWidth) / 2;
                int textY = this.getY() + (this.height - 9) / 2;

                guiGraphics.drawString(minecraft.font, text, textX, textY, 0xFFFFFF, true);
            }
        };
        this.addRenderableWidget(profitButton);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 不再每2秒从本地更新，只显示网络同步的数据
        String displayText;
        if (cachedValue == 0 && !hasRequested) {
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

        guiGraphics.blit(currentBackground, guiX, guiY,
                GUI_WIDTH, GUI_HEIGHT,
                0, 0, GUI_WIDTH, GUI_HEIGHT,
                GUI_WIDTH, GUI_HEIGHT);

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        String topLeftText = "//地区建设";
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

        int switchButtonX = guiX + 5;
        int switchButtonY = guiY + GUI_HEIGHT / 2 - BUTTON_HEIGHT / 2;

        int baseButtonX = closeButtonX + CLOSE_BUTTON_SIZE - BASE_BUTTON_WIDTH;
        int baseButtonY = closeButtonY + CLOSE_BUTTON_SIZE + 50;

        int subButtonsY = baseButtonY + BASE_BUTTON_HEIGHT + BUTTON_SPACING;
        int resourceButtonX = baseButtonX;
        int resourceButtonY = subButtonsY;

        String levelText = "地区建设等级";
        int levelTextX = this.width / 2 - this.font.width(levelText) / 2;
        int levelTextY = resourceButtonY + 3;
        guiGraphics.drawString(this.font, levelText, levelTextX, levelTextY, 0xFFFFFF, true);

        String numberText = "1";
        int numberWidth = this.font.width(numberText) * 2;
        int levelTextRightX = levelTextX + this.font.width(levelText);
        bigNumberX = levelTextRightX - numberWidth;
        bigNumberY = levelTextY - 13;

        numberButtonX = bigNumberX;
        numberButtonY = bigNumberY;
        numberButtonWidth = numberWidth;
        numberButtonHeight = 18;

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(bigNumberX, bigNumberY, 0);
        pose.scale(2.0F, 2.0F, 1.0F);

        boolean numberHovered = mouseX >= bigNumberX && mouseX < bigNumberX + numberWidth &&
                mouseY >= bigNumberY && mouseY < bigNumberY + 18;
        int numberColor = numberHovered ? 0xFFFFAA00 : 0xFFFFFF;

        guiGraphics.drawString(this.font, numberText, 0, 0, numberColor, false);
        pose.popPose();

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= numberButtonX && mouseX < numberButtonX + numberButtonWidth &&
                mouseY >= numberButtonY && mouseY < numberButtonY + numberButtonHeight && button == 0) {
            Minecraft.getInstance().setScreen(new ConstructionGUI(guiType));
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}