package com.example.examplemod.client.event;

import com.besson.endfield.screen.custom.ProtocolAnchorCoreScreen;
import com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@EventBusSubscriber(modid = "endfieldstore", value = Dist.CLIENT)
public class AddInputBoxToAnchorScreen {

    private static EditBox inputBox;
    private static boolean isInputBoxAdded = false;

    private static List<ItemInfo> allItems = new ArrayList<>();
    private static List<ItemInfo> filteredItems = new ArrayList<>();
    private static boolean isSearchActive = false;

    private static List<Integer> matchedSlots = new ArrayList<>();

    public static class ItemInfo {
        public ItemStack itemStack;
        public String registryName;
        public String displayName;
        public String englishName;

        public ItemInfo(ItemStack stack, String registryName, String displayName) {
            this.itemStack = stack;
            this.registryName = registryName;
            this.displayName = displayName;
            this.englishName = registryName.contains(":") ?
                    registryName.substring(registryName.indexOf(":") + 1) : registryName;
        }
    }

    private static void initAllItems() {
        if (!allItems.isEmpty()) return;

        BuiltInRegistries.ITEM.stream().forEach(item -> {
            ItemStack stack = new ItemStack(item);
            String registryName = BuiltInRegistries.ITEM.getKey(item).toString();
            String displayName = stack.getHoverName().getString();

            if (item != Items.AIR && !displayName.isEmpty()) {
                allItems.add(new ItemInfo(stack, registryName, displayName));
            }
        });

        allItems.sort((a, b) -> a.displayName.compareToIgnoreCase(b.displayName));
        filteredItems = new ArrayList<>(allItems);
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen screen) {
            isInputBoxAdded = false;
            matchedSlots.clear();

            initAllItems();

            int imageWidth = 176;
            int imageHeight = 222;
            int guiX = (screen.width - imageWidth) / 2;
            int guiY = (screen.height - imageHeight) / 2;

            Font font = Minecraft.getInstance().font;

            int inputBoxWidth = 100;
            int inputBoxHeight = font.lineHeight + 8;
            int inputBoxX = guiX + imageWidth - inputBoxWidth;
            int inputBoxY = guiY - inputBoxHeight - 2;

            inputBox = new EditBox(font, inputBoxX, inputBoxY, inputBoxWidth, inputBoxHeight,
                    Component.literal(""));
            inputBox.setValue("");
            inputBox.setMaxLength(50);
            inputBox.setBordered(true);
            inputBox.setVisible(true);
            inputBox.setCanLoseFocus(true);

            event.addListener(inputBox);
            isInputBoxAdded = true;

            filteredItems = new ArrayList<>(allItems);
            isSearchActive = false;
        }
    }

    @SubscribeEvent
    public static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen && isInputBoxAdded && inputBox != null) {
            double mouseX = event.getMouseX();
            double mouseY = event.getMouseY();

            boolean isClickInsideInputBox = mouseX >= inputBox.getX() &&
                    mouseX <= inputBox.getX() + inputBox.getWidth() &&
                    mouseY >= inputBox.getY() &&
                    mouseY <= inputBox.getY() + inputBox.getHeight();

            if (!isClickInsideInputBox) {
                inputBox.setFocused(false);
            } else {
                inputBox.setFocused(true);
            }
        }
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen && isInputBoxAdded && inputBox != null) {
            if (inputBox.isFocused()) {
                int keyCode = event.getKeyCode();
                int scanCode = event.getScanCode();
                int modifiers = event.getModifiers();

                inputBox.keyPressed(keyCode, scanCode, modifiers);
                updateSearchResults();

                if (keyCode == 257 || keyCode == 335) {
                    inputBox.setFocused(false);
                }
            }
        }
    }

    private static String lastSearchText = "";

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen screen && isInputBoxAdded && inputBox != null) {
            String currentText = inputBox.getValue();
            if (!currentText.equals(lastSearchText)) {
                lastSearchText = currentText;
                updateSearchResults();
            }

            renderSearchHighlights(event.getGuiGraphics(), screen);
        }
    }

    private static void updateSearchResults() {
        if (inputBox == null) return;

        String searchText = inputBox.getValue().toLowerCase().trim();

        if (searchText.isEmpty()) {
            isSearchActive = false;
            filteredItems = new ArrayList<>(allItems);
            matchedSlots.clear();
        } else {
            isSearchActive = true;
            filteredItems = allItems.stream()
                    .filter(item ->
                            item.displayName.toLowerCase().contains(searchText) ||
                                    item.englishName.toLowerCase().contains(searchText) ||
                                    item.registryName.toLowerCase().contains(searchText))
                    .collect(Collectors.toList());

            updateMatchedSlots(searchText);
        }
    }

    private static void updateMatchedSlots(String searchText) {
        matchedSlots.clear();

        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ProtocolAnchorCoreScreen screen) {
            if (screen.getMenu() instanceof ProtocolAnchorCoreScreenHandler handler) {
                for (int i = 0; i < 54 && i < handler.slots.size(); i++) {
                    Slot slot = handler.slots.get(i);
                    ItemStack stack = slot.getItem();

                    if (!stack.isEmpty()) {
                        String displayName = stack.getHoverName().getString().toLowerCase();
                        String registryName = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase();
                        String englishName = registryName.contains(":") ?
                                registryName.substring(registryName.indexOf(":") + 1) : registryName;

                        if (displayName.contains(searchText) ||
                                englishName.contains(searchText) ||
                                registryName.contains(searchText)) {
                            matchedSlots.add(i);
                        }
                    }
                }
            }
        }
    }

    private static void renderSearchHighlights(GuiGraphics context, ProtocolAnchorCoreScreen screen) {
        int imageWidth = 176;
        int imageHeight = 222;
        int guiX = (screen.width - imageWidth) / 2;
        int guiY = (screen.height - imageHeight) / 2;

        if (isSearchActive) {
            String statusText;
            int statusColor;

            if (matchedSlots.isEmpty()) {
                statusText = "❌ 无匹配物品";
                statusColor = 0xFF5555;
            } else {
                statusText = "✓ 找到 " + matchedSlots.size() + " 个";
                statusColor = 0x55FF55;
            }

            context.drawString(screen.getMinecraft().font,
                    Component.literal(statusText),
                    inputBox.getX() - screen.getMinecraft().font.width(statusText) - 5,
                    inputBox.getY() + (inputBox.getHeight() - 9) / 2,
                    statusColor, false);

            if (!matchedSlots.isEmpty()) {
                for (int slotIndex : matchedSlots) {
                    if (slotIndex < screen.getMenu().slots.size()) {
                        Slot slot = screen.getMenu().slots.get(slotIndex);

                        int slotX = guiX + slot.x;
                        int slotY = guiY + slot.y;

                        context.fill(slotX - 1, slotY - 1,
                                slotX + 17, slotY + 17,
                                0x55FFFF00);
                    }
                }
            }
        } else if (!inputBox.getValue().isEmpty()) {
            String searchText = inputBox.getValue();
            context.drawString(screen.getMinecraft().font,
                    Component.literal("🔍 搜索: " + searchText),
                    inputBox.getX() - screen.getMinecraft().font.width("🔍 搜索: " + searchText) - 5,
                    inputBox.getY() + (inputBox.getHeight() - 9) / 2,
                    0xFFFFFF, false);
        }
    }

    @SubscribeEvent
    public static void onScreenClose(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen) {
            isInputBoxAdded = false;
            inputBox = null;
            matchedSlots.clear();
        }
    }

    public static List<ItemInfo> getDisplayItems() {
        return filteredItems;
    }

    public static List<ItemInfo> getAllItems() {
        return allItems;
    }

    public static boolean isSearchActive() {
        return isSearchActive;
    }

    public static String getSearchText() {
        return inputBox != null ? inputBox.getValue() : "";
    }

    public static void setInputText(String text) {
        if (inputBox != null) {
            inputBox.setValue(text);
            updateSearchResults();
        }
    }

    public static ItemStack getItemStack(ItemInfo info) {
        return info.itemStack.copy();
    }

    public static String getItemDisplayName(ItemInfo info) {
        return info.displayName;
    }

    public static String getItemRegistryName(ItemInfo info) {
        return info.registryName;
    }

    public static String getItemEnglishName(ItemInfo info) {
        return info.englishName;
    }
}