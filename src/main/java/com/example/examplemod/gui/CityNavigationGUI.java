package com.example.examplemod.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.*;
import java.nio.file.Path;

@OnlyIn(Dist.CLIENT)
public class CityNavigationGUI extends Screen {

    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final String LAST_POSITION_FILE = "lastposition.dat";

    // 虚空维度的ID
    private static final ResourceLocation VOID_WORLD_ID = ResourceLocation.parse("endfieldstore:void_world");

    // 原版维度列表
    private static final ResourceLocation OVERWORLD_ID = ResourceLocation.parse("minecraft:overworld");
    private static final ResourceLocation NETHER_ID = ResourceLocation.parse("minecraft:the_nether");
    private static final ResourceLocation END_ID = ResourceLocation.parse("minecraft:the_end");

    private final int guiType;
    private ShopGUI parentGUI;

    private int panelX, panelY, panelWidth, panelHeight;
    private int closeButtonX, closeButtonY;
    private int mainCityBtnX, mainCityBtnY, mainCityBtnWidth, mainCityBtnHeight;
    private int returnBtnX, returnBtnY, returnBtnWidth, returnBtnHeight;

    public CityNavigationGUI(int type, ShopGUI parent) {
        super(Component.literal("城市导航"));
        this.guiType = type;
        this.parentGUI = parent;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (parentGUI != null) {
            parentGUI.render(guiGraphics, mouseX, mouseY, partialTick);
        }

        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;
        panelHeight = (guiY + 225) - panelY;

        String mainCityBtnText = "前往主城";
        int mainCityBtnTextWidth = this.font.width(mainCityBtnText);
        mainCityBtnWidth = mainCityBtnTextWidth + 10;
        mainCityBtnHeight = 16;
        mainCityBtnX = panelX - 5;
        mainCityBtnY = panelY + 5;

        returnBtnX = mainCityBtnX + mainCityBtnWidth + 2;
        returnBtnY = mainCityBtnY;
        returnBtnHeight = mainCityBtnHeight;
        returnBtnWidth = (panelX + panelWidth - 5) - returnBtnX;

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);

        guiGraphics.fill(panelX, panelY,
                panelX + panelWidth, panelY + panelHeight,
                0xFFC0C0C0);
        guiGraphics.renderOutline(panelX, panelY, panelWidth, panelHeight, 0xFF808080);

        boolean mainCityHovered = mouseX >= mainCityBtnX && mouseX < mainCityBtnX + mainCityBtnWidth &&
                mouseY >= mainCityBtnY && mouseY < mainCityBtnY + mainCityBtnHeight;

        int mainCityBtnBgColor = mainCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(mainCityBtnX, mainCityBtnY,
                mainCityBtnX + mainCityBtnWidth, mainCityBtnY + mainCityBtnHeight,
                mainCityBtnBgColor);

        guiGraphics.renderOutline(mainCityBtnX, mainCityBtnY, mainCityBtnWidth, mainCityBtnHeight, 0xFF808080);

        int mainCityBtnTextX = mainCityBtnX + (mainCityBtnWidth - this.font.width(mainCityBtnText)) / 2;
        int mainCityBtnTextY = mainCityBtnY + (mainCityBtnHeight - 9) / 2;
        guiGraphics.drawString(this.font, mainCityBtnText, mainCityBtnTextX, mainCityBtnTextY, 0x333333, false);

        boolean returnHovered = mouseX >= returnBtnX && mouseX < returnBtnX + returnBtnWidth &&
                mouseY >= returnBtnY && mouseY < returnBtnY + returnBtnHeight;

        int returnBtnBgColor = returnHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(returnBtnX, returnBtnY,
                returnBtnX + returnBtnWidth, returnBtnY + returnBtnHeight,
                returnBtnBgColor);

        guiGraphics.renderOutline(returnBtnX, returnBtnY, returnBtnWidth, returnBtnHeight, 0xFF808080);

        String returnBtnText = "回到原位置";
        int returnBtnTextX = returnBtnX + (returnBtnWidth - this.font.width(returnBtnText)) / 2;
        int returnBtnTextY = returnBtnY + (returnBtnHeight - 9) / 2;
        guiGraphics.drawString(this.font, returnBtnText, returnBtnTextX, returnBtnTextY, 0x333333, false);

        int techCityButtonY = mainCityBtnY + mainCityBtnHeight + 10;
        int techCityButtonWidth = panelWidth - 10;
        int techCityButtonHeight = 20;
        int techCityButtonX = panelX + 5;

        boolean techCityHovered = mouseX >= techCityButtonX && mouseX < techCityButtonX + techCityButtonWidth &&
                mouseY >= techCityButtonY && mouseY < techCityButtonY + techCityButtonHeight;

        int techCityBgColor = techCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(techCityButtonX, techCityButtonY,
                techCityButtonX + techCityButtonWidth, techCityButtonY + techCityButtonHeight,
                techCityBgColor);
        guiGraphics.renderOutline(techCityButtonX, techCityButtonY, techCityButtonWidth, techCityButtonHeight, 0xFF808080);

        String techCityText = "科技主城1";
        int techCityTextColor = techCityHovered ? 0x333333 : 0x333333;
        int techCityTextX = techCityButtonX + (techCityButtonWidth - this.font.width(techCityText)) / 2;
        int techCityTextY = techCityButtonY + (techCityButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, techCityText, techCityTextX, techCityTextY, techCityTextColor, false);

        // 新建筑按钮 - 距离旧建筑边缘100个区块（1600格）
        int newBuildingButtonY = techCityButtonY + techCityButtonHeight + 5;
        int newBuildingButtonWidth = panelWidth - 10;
        int newBuildingButtonHeight = 20;
        int newBuildingButtonX = panelX + 5;

        boolean newBuildingHovered = mouseX >= newBuildingButtonX && mouseX < newBuildingButtonX + newBuildingButtonWidth &&
                mouseY >= newBuildingButtonY && mouseY < newBuildingButtonY + newBuildingButtonHeight;

        int newBuildingBgColor = newBuildingHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(newBuildingButtonX, newBuildingButtonY,
                newBuildingButtonX + newBuildingButtonWidth, newBuildingButtonY + newBuildingButtonHeight,
                newBuildingBgColor);
        guiGraphics.renderOutline(newBuildingButtonX, newBuildingButtonY, newBuildingButtonWidth, newBuildingButtonHeight, 0xFF808080);

        String newBuildingText = "太空基地";
        int newBuildingTextColor = newBuildingHovered ? 0x333333 : 0x333333;
        int newBuildingTextX = newBuildingButtonX + (newBuildingButtonWidth - this.font.width(newBuildingText)) / 2;
        int newBuildingTextY = newBuildingButtonY + (newBuildingButtonHeight - 9) / 2;
        guiGraphics.drawString(this.font, newBuildingText, newBuildingTextX, newBuildingTextY, newBuildingTextColor, false);

        // 第四空间站按钮
        int fourthSpaceStationY = newBuildingButtonY + newBuildingButtonHeight + 5;
        int fourthSpaceStationWidth = panelWidth - 10;
        int fourthSpaceStationHeight = 20;
        int fourthSpaceStationX = panelX + 5;

        boolean fourthSpaceStationHovered = mouseX >= fourthSpaceStationX && mouseX < fourthSpaceStationX + fourthSpaceStationWidth &&
                mouseY >= fourthSpaceStationY && mouseY < fourthSpaceStationY + fourthSpaceStationHeight;

        int fourthSpaceStationBgColor = fourthSpaceStationHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(fourthSpaceStationX, fourthSpaceStationY,
                fourthSpaceStationX + fourthSpaceStationWidth, fourthSpaceStationY + fourthSpaceStationHeight,
                fourthSpaceStationBgColor);
        guiGraphics.renderOutline(fourthSpaceStationX, fourthSpaceStationY, fourthSpaceStationWidth, fourthSpaceStationHeight, 0xFF808080);

        String fourthSpaceStationText = "第四空间站";
        int fourthSpaceStationTextColor = fourthSpaceStationHovered ? 0x333333 : 0x333333;
        int fourthSpaceStationTextX = fourthSpaceStationX + (fourthSpaceStationWidth - this.font.width(fourthSpaceStationText)) / 2;
        int fourthSpaceStationTextY = fourthSpaceStationY + (fourthSpaceStationHeight - 9) / 2;
        guiGraphics.drawString(this.font, fourthSpaceStationText, fourthSpaceStationTextX, fourthSpaceStationTextY, fourthSpaceStationTextColor, false);

        // 武陵城按钮
        int wulingCityY = fourthSpaceStationY + fourthSpaceStationHeight + 5;
        int wulingCityWidth = panelWidth - 10;
        int wulingCityHeight = 20;
        int wulingCityX = panelX + 5;

        boolean wulingCityHovered = mouseX >= wulingCityX && mouseX < wulingCityX + wulingCityWidth &&
                mouseY >= wulingCityY && mouseY < wulingCityY + wulingCityHeight;

        int wulingCityBgColor = wulingCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(wulingCityX, wulingCityY,
                wulingCityX + wulingCityWidth, wulingCityY + wulingCityHeight,
                wulingCityBgColor);
        guiGraphics.renderOutline(wulingCityX, wulingCityY, wulingCityWidth, wulingCityHeight, 0xFF808080);

        String wulingCityText = "武陵城";
        int wulingCityTextColor = wulingCityHovered ? 0x333333 : 0x333333;
        int wulingCityTextX = wulingCityX + (wulingCityWidth - this.font.width(wulingCityText)) / 2;
        int wulingCityTextY = wulingCityY + (wulingCityHeight - 9) / 2;
        guiGraphics.drawString(this.font, wulingCityText, wulingCityTextX, wulingCityTextY, wulingCityTextColor, false);

        pose.popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;

        String mainCityBtnText = "前往主城";
        int mainCityBtnTextWidth = this.font.width(mainCityBtnText);
        mainCityBtnWidth = mainCityBtnTextWidth + 10;
        mainCityBtnHeight = 16;
        mainCityBtnX = panelX - 5;
        mainCityBtnY = panelY + 5;

        returnBtnX = mainCityBtnX + mainCityBtnWidth + 2;
        returnBtnY = mainCityBtnY;
        returnBtnHeight = mainCityBtnHeight;
        returnBtnWidth = (panelX + panelWidth - 5) - returnBtnX;

        boolean clickedMainCity = mouseX >= mainCityBtnX && mouseX < mainCityBtnX + mainCityBtnWidth &&
                mouseY >= mainCityBtnY && mouseY < mainCityBtnY + mainCityBtnHeight;

        if (clickedMainCity && button == 0) {
            Minecraft.getInstance().setScreen(new ShopGUI(guiType));
            return true;
        }

        boolean clickedReturn = mouseX >= returnBtnX && mouseX < returnBtnX + returnBtnWidth &&
                mouseY >= returnBtnY && mouseY < returnBtnY + returnBtnHeight;

        if (clickedReturn && button == 0) {
            // 直接调用传送方法，让传送方法自己处理文件存在性检查和删除
            teleportToLastPosition();
            return true;
        }

        int techCityButtonY = mainCityBtnY + mainCityBtnHeight + 10;
        int techCityButtonWidth = panelWidth - 10;
        int techCityButtonHeight = 20;
        int techCityButtonX = panelX + 5;

        boolean clickedTechCity = mouseX >= techCityButtonX && mouseX < techCityButtonX + techCityButtonWidth &&
                mouseY >= techCityButtonY && mouseY < techCityButtonY + techCityButtonHeight;

        if (clickedTechCity && button == 0) {
            // 检查是否在虚空维度，只有在原版维度才保存位置
            if (!isInVoidWorld()) {
                saveCurrentPosition();
            }
            // 关闭GUI
            Minecraft.getInstance().setScreen(null);
            // 使用 godown 命令传送到科技主城
            executeCommand("godown endfieldstore:void_world 0 66 0");
            return true;
        }

        // 新建筑按钮点击处理
        int newBuildingButtonY = techCityButtonY + techCityButtonHeight + 5;
        int newBuildingButtonWidth = panelWidth - 10;
        int newBuildingButtonHeight = 20;
        int newBuildingButtonX = panelX + 5;

        boolean clickedNewBuilding = mouseX >= newBuildingButtonX && mouseX < newBuildingButtonX + newBuildingButtonWidth &&
                mouseY >= newBuildingButtonY && mouseY < newBuildingButtonY + newBuildingButtonHeight;

        if (clickedNewBuilding && button == 0) {
            // 检查是否在虚空维度，只有在原版维度才保存位置
            if (!isInVoidWorld()) {
                saveCurrentPosition();
            }
            // 关闭GUI
            Minecraft.getInstance().setScreen(null);
            // 使用 godown 命令传送到太空基地入口 (坐标 2300, 4, 280)
            executeCommand("godown endfieldstore:void_world 2300 4 280");
            return true;
        }

        // 第四空间站按钮点击处理
        int fourthSpaceStationY = newBuildingButtonY + newBuildingButtonHeight + 5;
        int fourthSpaceStationWidth = panelWidth - 10;
        int fourthSpaceStationHeight = 20;
        int fourthSpaceStationX = panelX + 5;

        boolean clickedFourthSpaceStation = mouseX >= fourthSpaceStationX && mouseX < fourthSpaceStationX + fourthSpaceStationWidth &&
                mouseY >= fourthSpaceStationY && mouseY < fourthSpaceStationY + fourthSpaceStationHeight;

        if (clickedFourthSpaceStation && button == 0) {
            // 检查是否在虚空维度，只有在原版维度才保存位置
            if (!isInVoidWorld()) {
                saveCurrentPosition();
            }
            // 关闭GUI
            Minecraft.getInstance().setScreen(null);
            // 传送到第四空间站
            executeCommand("godown endfieldstore:space 128 158 19");
            return true;
        }

        // 武陵城按钮点击处理
        int wulingCityY = fourthSpaceStationY + fourthSpaceStationHeight + 5;
        int wulingCityWidth = panelWidth - 10;
        int wulingCityHeight = 20;
        int wulingCityX = panelX + 5;

        boolean clickedWulingCity = mouseX >= wulingCityX && mouseX < wulingCityX + wulingCityWidth &&
                mouseY >= wulingCityY && mouseY < wulingCityY + wulingCityHeight;

        if (clickedWulingCity && button == 0) {
            // 检查是否在虚空维度，只有在原版维度才保存位置
            if (!isInVoidWorld()) {
                saveCurrentPosition();
            }
            // 关闭GUI
            Minecraft.getInstance().setScreen(null);
            // 先传送
            executeCommand("godown endfieldstore:wuling_city 256 67 -256");
            // 延迟发送聊天框提示（等待传送完成）
            sendDelayedChatMessage("§d✨ 地图作者：芦笋呦 ✨");
            return true;
        }

        return false;
    }

    private void sendDelayedChatMessage(String message) {
        new Thread(() -> {
            try {
                // 等待传送完成（通常需要0.5-1秒）
                Thread.sleep(1000);
                Minecraft.getInstance().execute(() -> {
                    if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player.displayClientMessage(
                                Component.literal(message), false
                        );
                    }
                });
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }


    /**
     * 检查玩家是否在虚空维度
     */
    private boolean isInVoidWorld() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;

        ResourceLocation currentDimension = player.level().dimension().location();
        return currentDimension.equals(VOID_WORLD_ID);
    }

    /**
     * 检查当前维度是否是原版维度
     */
    private boolean isVanillaDimension() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;

        ResourceLocation currentDimension = player.level().dimension().location();
        return currentDimension.equals(OVERWORLD_ID) ||
                currentDimension.equals(NETHER_ID) ||
                currentDimension.equals(END_ID);
    }

    private void saveCurrentPosition() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        ResourceLocation currentDimension = player.level().dimension().location();

        // 只有在原版维度才保存位置
        if (!isVanillaDimension()) {
            return;
        }

        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", currentDimension.toString());
        tag.putDouble("x", player.getX());
        tag.putDouble("y", player.getY());
        tag.putDouble("z", player.getZ());
        tag.putFloat("yaw", player.getYRot());
        tag.putFloat("pitch", player.getXRot());

        Path worldPath = Minecraft.getInstance().getSingleplayerServer()
                .getWorldPath(LevelResource.ROOT);
        File dataFile = worldPath.resolve(LAST_POSITION_FILE).toFile();

        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(dataFile))) {
            dos.writeUTF(tag.getString("dimension"));
            dos.writeDouble(tag.getDouble("x"));
            dos.writeDouble(tag.getDouble("y"));
            dos.writeDouble(tag.getDouble("z"));
            dos.writeFloat(tag.getFloat("yaw"));
            dos.writeFloat(tag.getFloat("pitch"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void teleportToLastPosition() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        Path worldPath = Minecraft.getInstance().getSingleplayerServer()
                .getWorldPath(LevelResource.ROOT);
        File dataFile = worldPath.resolve(LAST_POSITION_FILE).toFile();

        if (!dataFile.exists()) {
            return;
        }

        String dimension = null;
        double x = 0, y = 0, z = 0;
        float yaw = 0, pitch = 0;

        try (DataInputStream dis = new DataInputStream(new FileInputStream(dataFile))) {
            dimension = dis.readUTF();
            x = dis.readDouble();
            y = dis.readDouble();
            z = dis.readDouble();
            yaw = dis.readFloat();
            pitch = dis.readFloat();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        // 先删除文件，防止重复点击
        dataFile.delete();

        // 关闭GUI
        Minecraft.getInstance().setScreen(null);

        // 设置视角方向
        player.setYRot(yaw);
        player.setXRot(pitch);

        // 使用 godown 命令返回原位置
        String command = String.format("godown %s %.0f %.0f %.0f", dimension, x, y, z);
        executeCommand(command);
    }

    private void executeCommand(String command) {
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 不渲染背景，让父GUI的背景保持显示
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}