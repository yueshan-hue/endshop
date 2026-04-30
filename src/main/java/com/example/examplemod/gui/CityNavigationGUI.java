package com.example.examplemod.gui;

import com.example.examplemod.network.StructureSelectSyncPacket;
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
    private static final int BUTTON_SPACING = 5;

    private static final ResourceLocation VOID_WORLD_ID = ResourceLocation.parse("endfieldstore:void_world");
    private static final ResourceLocation OVERWORLD_ID = ResourceLocation.parse("minecraft:overworld");
    private static final ResourceLocation NETHER_ID = ResourceLocation.parse("minecraft:the_nether");
    private static final ResourceLocation END_ID = ResourceLocation.parse("minecraft:the_end");

    // 庄方宜的工作地点维度ID
    private static final ResourceLocation ZHUANGFANGYI_WORK_ID = ResourceLocation.parse("endfieldstore:zhuangfangyi_work");

    // 从服务端同步的配置值
    private static volatile int serverStructureSelect = 0;

    public static void setStructureSelect(int value) {
        serverStructureSelect = value;
    }

    private boolean isZhuangfangyiButtonEnabled() {
        return serverStructureSelect == 2;
    }

    private final int guiType;
    private ShopGUI parentGUI;

    private int panelX, panelY, panelWidth, panelHeight;
    private int closeButtonX, closeButtonY;
    private int mainCityBtnX, mainCityBtnY, mainCityBtnWidth, mainCityBtnHeight;
    private int returnBtnX, returnBtnY, returnBtnWidth, returnBtnHeight;

    private int techCityButtonX, techCityButtonY, techCityButtonWidth, techCityButtonHeight;
    private int newBuildingButtonX, newBuildingButtonY, newBuildingButtonWidth, newBuildingButtonHeight;
    private int fourthSpaceStationX, fourthSpaceStationY, fourthSpaceStationWidth, fourthSpaceStationHeight;
    private int wulingCityX, wulingCityY, wulingCityWidth, wulingCityHeight;
    private int zhuangfangyiX, zhuangfangyiY, zhuangfangyiWidth, zhuangfangyiHeight;

    public CityNavigationGUI(int type, ShopGUI parent) {
        super(Component.literal("城市导航"));
        this.guiType = type;
        this.parentGUI = parent;
    }

    private void calculateButtonPositions() {
        techCityButtonWidth = panelWidth - 10;
        techCityButtonHeight = 20;
        techCityButtonX = panelX + 5;

        newBuildingButtonWidth = panelWidth - 10;
        newBuildingButtonHeight = 20;
        newBuildingButtonX = panelX + 5;

        fourthSpaceStationWidth = panelWidth - 10;
        fourthSpaceStationHeight = 20;
        fourthSpaceStationX = panelX + 5;

        wulingCityWidth = panelWidth - 10;
        wulingCityHeight = 20;
        wulingCityX = panelX + 5;

        zhuangfangyiWidth = panelWidth - 10;
        zhuangfangyiHeight = 20;
        zhuangfangyiX = panelX + 5;

        int currentY = panelY + 40;

        techCityButtonY = currentY;
        currentY += techCityButtonHeight + BUTTON_SPACING;

        newBuildingButtonY = currentY;
        currentY += newBuildingButtonHeight + BUTTON_SPACING;

        fourthSpaceStationY = currentY;
        currentY += fourthSpaceStationHeight + BUTTON_SPACING;

        wulingCityY = currentY;
        currentY += wulingCityHeight + BUTTON_SPACING;

        // 庄方宜按钮：只有配置值为2时才占位
        if (isZhuangfangyiButtonEnabled()) {
            zhuangfangyiY = currentY;
            currentY += zhuangfangyiHeight + BUTTON_SPACING;
        }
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

        calculateButtonPositions();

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

        // 前往主城按钮
        boolean mainCityHovered = mouseX >= mainCityBtnX && mouseX < mainCityBtnX + mainCityBtnWidth &&
                mouseY >= mainCityBtnY && mouseY < mainCityBtnY + mainCityBtnHeight;
        guiGraphics.fill(mainCityBtnX, mainCityBtnY,
                mainCityBtnX + mainCityBtnWidth, mainCityBtnY + mainCityBtnHeight,
                mainCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(mainCityBtnX, mainCityBtnY, mainCityBtnWidth, mainCityBtnHeight, 0xFF808080);
        guiGraphics.drawString(this.font, mainCityBtnText,
                mainCityBtnX + (mainCityBtnWidth - this.font.width(mainCityBtnText)) / 2,
                mainCityBtnY + (mainCityBtnHeight - 9) / 2, 0x333333, false);

        // 回到原位置按钮
        boolean returnHovered = mouseX >= returnBtnX && mouseX < returnBtnX + returnBtnWidth &&
                mouseY >= returnBtnY && mouseY < returnBtnY + returnBtnHeight;
        guiGraphics.fill(returnBtnX, returnBtnY,
                returnBtnX + returnBtnWidth, returnBtnY + returnBtnHeight,
                returnHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(returnBtnX, returnBtnY, returnBtnWidth, returnBtnHeight, 0xFF808080);
        guiGraphics.drawString(this.font, "回到原位置",
                returnBtnX + (returnBtnWidth - this.font.width("回到原位置")) / 2,
                returnBtnY + (returnBtnHeight - 9) / 2, 0x333333, false);

        // 科技主城1
        boolean techCityHovered = mouseX >= techCityButtonX && mouseX < techCityButtonX + techCityButtonWidth &&
                mouseY >= techCityButtonY && mouseY < techCityButtonY + techCityButtonHeight;
        guiGraphics.fill(techCityButtonX, techCityButtonY,
                techCityButtonX + techCityButtonWidth, techCityButtonY + techCityButtonHeight,
                techCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(techCityButtonX, techCityButtonY, techCityButtonWidth, techCityButtonHeight, 0xFF808080);
        guiGraphics.drawString(this.font, "科技主城1",
                techCityButtonX + (techCityButtonWidth - this.font.width("科技主城1")) / 2,
                techCityButtonY + (techCityButtonHeight - 9) / 2, 0x333333, false);

        // 太空基地
        boolean newBuildingHovered = mouseX >= newBuildingButtonX && mouseX < newBuildingButtonX + newBuildingButtonWidth &&
                mouseY >= newBuildingButtonY && mouseY < newBuildingButtonY + newBuildingButtonHeight;
        guiGraphics.fill(newBuildingButtonX, newBuildingButtonY,
                newBuildingButtonX + newBuildingButtonWidth, newBuildingButtonY + newBuildingButtonHeight,
                newBuildingHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(newBuildingButtonX, newBuildingButtonY, newBuildingButtonWidth, newBuildingButtonHeight, 0xFF808080);
        guiGraphics.drawString(this.font, "太空基地",
                newBuildingButtonX + (newBuildingButtonWidth - this.font.width("太空基地")) / 2,
                newBuildingButtonY + (newBuildingButtonHeight - 9) / 2, 0x333333, false);

        // 第四空间站
        boolean fourthSpaceStationHovered = mouseX >= fourthSpaceStationX && mouseX < fourthSpaceStationX + fourthSpaceStationWidth &&
                mouseY >= fourthSpaceStationY && mouseY < fourthSpaceStationY + fourthSpaceStationHeight;
        guiGraphics.fill(fourthSpaceStationX, fourthSpaceStationY,
                fourthSpaceStationX + fourthSpaceStationWidth, fourthSpaceStationY + fourthSpaceStationHeight,
                fourthSpaceStationHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(fourthSpaceStationX, fourthSpaceStationY, fourthSpaceStationWidth, fourthSpaceStationHeight, 0xFF808080);
        guiGraphics.drawString(this.font, "第四空间站",
                fourthSpaceStationX + (fourthSpaceStationWidth - this.font.width("第四空间站")) / 2,
                fourthSpaceStationY + (fourthSpaceStationHeight - 9) / 2, 0x333333, false);

        // 武陵城（始终显示）
        boolean wulingCityHovered = mouseX >= wulingCityX && mouseX < wulingCityX + wulingCityWidth &&
                mouseY >= wulingCityY && mouseY < wulingCityY + wulingCityHeight;
        guiGraphics.fill(wulingCityX, wulingCityY,
                wulingCityX + wulingCityWidth, wulingCityY + wulingCityHeight,
                wulingCityHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
        guiGraphics.renderOutline(wulingCityX, wulingCityY, wulingCityWidth, wulingCityHeight, 0xFF808080);
        guiGraphics.drawString(this.font, "武陵城",
                wulingCityX + (wulingCityWidth - this.font.width("武陵城")) / 2,
                wulingCityY + (wulingCityHeight - 9) / 2, 0x333333, false);

        // 庄方宜的工作地点按钮（仅当配置值为2时显示）
        if (isZhuangfangyiButtonEnabled()) {
            boolean zhuangfangyiHovered = mouseX >= zhuangfangyiX && mouseX < zhuangfangyiX + zhuangfangyiWidth &&
                    mouseY >= zhuangfangyiY && mouseY < zhuangfangyiY + zhuangfangyiHeight;
            guiGraphics.fill(zhuangfangyiX, zhuangfangyiY,
                    zhuangfangyiX + zhuangfangyiWidth, zhuangfangyiY + zhuangfangyiHeight,
                    zhuangfangyiHovered ? 0xFFE0E0E0 : 0xFFA0A0A0);
            guiGraphics.renderOutline(zhuangfangyiX, zhuangfangyiY, zhuangfangyiWidth, zhuangfangyiHeight, 0xFF808080);
            guiGraphics.drawString(this.font, "庄方宜的工作地点",
                    zhuangfangyiX + (zhuangfangyiWidth - this.font.width("庄方宜的工作地点")) / 2,
                    zhuangfangyiY + (zhuangfangyiHeight - 9) / 2, 0x333333, false);
        }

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

        calculateButtonPositions();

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

        // 前往主城
        if (mouseX >= mainCityBtnX && mouseX < mainCityBtnX + mainCityBtnWidth &&
                mouseY >= mainCityBtnY && mouseY < mainCityBtnY + mainCityBtnHeight && button == 0) {
            Minecraft.getInstance().setScreen(new ShopGUI(guiType));
            return true;
        }

        // 回到原位置
        if (mouseX >= returnBtnX && mouseX < returnBtnX + returnBtnWidth &&
                mouseY >= returnBtnY && mouseY < returnBtnY + returnBtnHeight && button == 0) {
            teleportToLastPosition();
            return true;
        }

        // 科技主城1
        if (mouseX >= techCityButtonX && mouseX < techCityButtonX + techCityButtonWidth &&
                mouseY >= techCityButtonY && mouseY < techCityButtonY + techCityButtonHeight && button == 0) {
            if (!isInVoidWorld()) saveCurrentPosition();
            Minecraft.getInstance().setScreen(null);
            executeCommand("godown endfieldstore:void_world 0 66 0");
            return true;
        }

        // 太空基地
        if (mouseX >= newBuildingButtonX && mouseX < newBuildingButtonX + newBuildingButtonWidth &&
                mouseY >= newBuildingButtonY && mouseY < newBuildingButtonY + newBuildingButtonHeight && button == 0) {
            if (!isInVoidWorld()) saveCurrentPosition();
            Minecraft.getInstance().setScreen(null);
            executeCommand("godown endfieldstore:void_world 2300 4 280");
            return true;
        }

        // 第四空间站
        if (mouseX >= fourthSpaceStationX && mouseX < fourthSpaceStationX + fourthSpaceStationWidth &&
                mouseY >= fourthSpaceStationY && mouseY < fourthSpaceStationY + fourthSpaceStationHeight && button == 0) {
            if (!isInVoidWorld()) saveCurrentPosition();
            Minecraft.getInstance().setScreen(null);
            executeCommand("godown endfieldstore:space 128 158 19");
            return true;
        }

        // 武陵城（始终可用）
        if (mouseX >= wulingCityX && mouseX < wulingCityX + wulingCityWidth &&
                mouseY >= wulingCityY && mouseY < wulingCityY + wulingCityHeight && button == 0) {
            if (!isInVoidWorld()) saveCurrentPosition();
            Minecraft.getInstance().setScreen(null);
            executeCommand("godown endfieldstore:wuling_city 256 67 -256");
            sendDelayedChatMessage("§d✨ 地图作者：芦笋呦 ✨");
            return true;
        }

        // 庄方宜的工作地点（仅当配置值为2时可点击）
        if (isZhuangfangyiButtonEnabled() &&
                mouseX >= zhuangfangyiX && mouseX < zhuangfangyiX + zhuangfangyiWidth &&
                mouseY >= zhuangfangyiY && mouseY < zhuangfangyiY + zhuangfangyiHeight && button == 0) {
            // 如果不在庄方宜工作地点维度，才保存当前位置
            if (!isInZhuangfangyiWorkWorld()) {
                saveCurrentPosition();
            }
            Minecraft.getInstance().setScreen(null);
            // 传送到庄方宜的工作地点维度
            executeCommand("godown endfieldstore:zhuangfangyi_work 394 218 19");
            return true;
        }

        return false;
    }

    private void sendDelayedChatMessage(String message) {
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Minecraft.getInstance().execute(() -> {
                    if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player.displayClientMessage(Component.literal(message), false);
                    }
                });
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private boolean isInVoidWorld() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        return player.level().dimension().location().equals(VOID_WORLD_ID);
    }

    /**
     * 判断是否在庄方宜的工作地点维度
     */
    private boolean isInZhuangfangyiWorkWorld() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        return player.level().dimension().location().equals(ZHUANGFANGYI_WORK_ID);
    }

    private boolean isVanillaDimension() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        ResourceLocation dim = player.level().dimension().location();
        return dim.equals(OVERWORLD_ID) || dim.equals(NETHER_ID) || dim.equals(END_ID);
    }

    private void saveCurrentPosition() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        // 只保存原版维度和庄方宜工作地点维度的位置
        if (!isVanillaDimension() && !isInZhuangfangyiWorkWorld()) return;

        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", player.level().dimension().location().toString());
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

        if (!dataFile.exists()) return;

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

        dataFile.delete();
        Minecraft.getInstance().setScreen(null);
        player.setYRot(yaw);
        player.setXRot(pitch);
        executeCommand(String.format("godown %s %.0f %.0f %.0f", dimension, x, y, z));
    }

    private void executeCommand(String command) {
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}