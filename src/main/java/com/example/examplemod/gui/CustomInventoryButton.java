package com.example.examplemod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "endfieldstore", value = Dist.CLIENT)
public class CustomInventoryButton {

    private static final int OVERLAY_WIDTH = 50;
    private static final int OVERLAY_HEIGHT = 40;

    private static final int OFFSET_X = 80;
    private static final int OFFSET_Y = 10;

    public static boolean isVisible = true;
    public static boolean isSelected = false;
    private static long selectionStartTime = 0;

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/custom_overlay.png");

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen)) {
            return;
        }

        if (!isVisible) {
            return;
        }

        GuiGraphics guiGraphics = event.getGuiGraphics();

        int x = OFFSET_X;
        int y = OFFSET_Y;

        double mouseX = event.getMouseX();
        double mouseY = event.getMouseY();

        boolean wasSelected = isSelected;
        isSelected = mouseX >= x && mouseX < x + OVERLAY_WIDTH &&
                mouseY >= y && mouseY < y + OVERLAY_HEIGHT;

        if (isSelected && !wasSelected) {
            selectionStartTime = System.currentTimeMillis();
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        guiGraphics.blit(TEXTURE, x, y, 0, 0,
                OVERLAY_WIDTH, OVERLAY_HEIGHT,
                OVERLAY_WIDTH, OVERLAY_HEIGHT);

        if (isSelected) {
            renderHighlightBorder(guiGraphics, x, y);
        }

        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void onMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen)) {
            return;
        }

        if (!isVisible) {
            return;
        }

        int x = OFFSET_X;
        int y = OFFSET_Y;

        boolean clicked = event.getMouseX() >= x && event.getMouseX() < x + OVERLAY_WIDTH &&
                event.getMouseY() >= y && event.getMouseY() < y + OVERLAY_HEIGHT;

        if (clicked && event.getButton() == 0) {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new ShopGUI(1-1));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onKeyPress(InputEvent.Key event) {
        if (event.getKey() == GLFW.GLFW_KEY_Y && event.getAction() == GLFW.GLFW_PRESS) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof AbstractContainerScreen) {
                isVisible = !isVisible;
            }
        }
    }

    private static void renderHighlightBorder(GuiGraphics guiGraphics, int x, int y) {
        int borderColor = 0xFFFF0000;

        int w = OVERLAY_WIDTH;
        int h = OVERLAY_HEIGHT;

        guiGraphics.fill(x, y, x + w, y + 2, borderColor);
        guiGraphics.fill(x, y + h - 2, x + w, y + h, borderColor);
        guiGraphics.fill(x, y, x + 2, y + h, borderColor);
        guiGraphics.fill(x + w - 2, y, x + w, y + h, borderColor);
    }

    public static void toggleVisible() {
        isVisible = !isVisible;
    }

    public static void setVisible(boolean visible) {
        isVisible = visible;
    }

    public static boolean isVisible() {
        return isVisible;
    }
}