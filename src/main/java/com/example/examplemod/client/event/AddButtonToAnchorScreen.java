package com.example.examplemod.client.event;

import com.besson.endfield.screen.custom.ProtocolAnchorCoreScreen;
import com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler;
import com.example.examplemod.common.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@EventBusSubscriber(modid = "endfieldstore", value = Dist.CLIENT)
public class AddButtonToAnchorScreen {

    private static Button upgradeButton;
    private static BlockPos lastBlockPos = null;
    private static int currentLevel = 1;
    private static long lastUpdateTime = 0;
    private static final long UPDATE_INTERVAL = 2000;

    private static String getKey(BlockPos pos) {
        return pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }

    private static int getLevelFromFile(BlockPos pos) {
        String key = getKey(pos);

        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return 1;

            String levelName = mc.getSingleplayerServer() != null ?
                    mc.getSingleplayerServer().getWorldData().getLevelName() :
                    "新的世界";

            Path worldPath = mc.gameDirectory.toPath().resolve("saves").resolve(levelName);
            File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();

            if (!dataFile.exists()) {
                return 1;
            }

            CompoundTag root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());

            if (root.contains("levels")) {
                ListTag list = root.getList("levels", 10);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag entry = list.getCompound(i);
                    String fileKey = entry.getString("pos");
                    int level = entry.getInt("level");
                    if (fileKey.equals(key)) {
                        return level;
                    }
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return 1;
    }

    private static void saveLevelToFile(BlockPos pos, int level) {
        String key = getKey(pos);

        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;

            String levelName = mc.getSingleplayerServer() != null ?
                    mc.getSingleplayerServer().getWorldData().getLevelName() :
                    "新的世界";

            Path worldPath = mc.gameDirectory.toPath().resolve("saves").resolve(levelName);
            File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();

            dataFile.getParentFile().mkdirs();

            CompoundTag root;
            ListTag list;

            if (dataFile.exists()) {
                root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());
                if (root.contains("levels")) {
                    list = root.getList("levels", 10);
                } else {
                    list = new ListTag();
                }
            } else {
                root = new CompoundTag();
                list = new ListTag();
            }

            boolean found = false;
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                if (entry.getString("pos").equals(key)) {
                    entry.putInt("level", level);
                    found = true;
                    break;
                }
            }

            if (!found) {
                CompoundTag newEntry = new CompoundTag();
                newEntry.putString("pos", key);
                newEntry.putInt("level", level);
                list.add(newEntry);
            }

            root.put("levels", list);
            NbtIo.writeCompressed(root, dataFile.toPath());

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen screen) {

            int imageWidth = 176;
            int imageHeight = 222;

            int guiX = (screen.width - imageWidth) / 2;
            int guiY = (screen.height - imageHeight) / 2;

            int buttonX = guiX + imageWidth / 2 - 40 - 160;
            int buttonY = guiY + imageHeight - 30;

            lastBlockPos = screen.getMenu() instanceof ProtocolAnchorCoreScreenHandler handler ?
                    handler.getPos() : null;

            if (lastBlockPos != null) {
                currentLevel = getLevelFromFile(lastBlockPos);
                lastUpdateTime = System.currentTimeMillis();
            }

            Player player = screen.getMinecraft().player;
            boolean hasItem = hasSJItem(player);
            boolean canUpgrade = hasItem && currentLevel < 80;

            upgradeButton = Button.builder(
                            Component.literal(getButtonText(currentLevel, canUpgrade)),
                            button -> {
                                if (screen.getMinecraft().player != null && canUpgrade && lastBlockPos != null) {
                                    Player p = screen.getMinecraft().player;

                                    int slotIndex = -1;
                                    for (int i = 0; i < p.getInventory().items.size(); i++) {
                                        ItemStack stack = p.getInventory().items.get(i);
                                        if (!stack.isEmpty() && stack.getItem() == ModItems.SJ.get()) {
                                            slotIndex = i;
                                            break;
                                        }
                                    }

                                    if (slotIndex != -1) {
                                        p.getInventory().items.get(slotIndex).shrink(1);
                                        saveLevelToFile(lastBlockPos, currentLevel + 1);

                                        currentLevel = getLevelFromFile(lastBlockPos);
                                        boolean newCanUpgrade = hasSJItem(p) && currentLevel < 80;
                                        upgradeButton.active = newCanUpgrade;
                                        upgradeButton.setMessage(Component.literal(getButtonText(currentLevel, newCanUpgrade)));
                                        lastUpdateTime = System.currentTimeMillis();

                                        p.sendSystemMessage(Component.literal("§a升级成功！当前等级: " + currentLevel));
                                    }
                                }
                            })
                    .bounds(buttonX, buttonY, 100, 20)
                    .build();

            upgradeButton.active = canUpgrade;
            event.addListener(upgradeButton);
        }
    }

    @SubscribeEvent
    public static void onScreenTick(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof ProtocolAnchorCoreScreen && upgradeButton != null && lastBlockPos != null) {
            if (System.currentTimeMillis() - lastUpdateTime > UPDATE_INTERVAL) {
                int newLevel = getLevelFromFile(lastBlockPos);
                if (newLevel != currentLevel) {
                    currentLevel = newLevel;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        boolean hasItem = hasSJItem(mc.player);
                        boolean canUpgrade = hasItem && currentLevel < 80;
                        upgradeButton.active = canUpgrade;
                        upgradeButton.setMessage(Component.literal(getButtonText(currentLevel, canUpgrade)));
                    }
                }
                lastUpdateTime = System.currentTimeMillis();
            }
        }
    }

    private static boolean hasSJItem(Player player) {
        if (player == null) return false;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.getItem() == ModItems.SJ.get()) {
                return true;
            }
        }
        return false;
    }

    private static String getButtonText(int level, boolean canUpgrade) {
        if (level >= 80) {
            return "升级 | 已满级";
        }
        return canUpgrade ? "升级 | 当前等级：" + level : "升级 | 当前等级：" + level + " (需要物品)";
    }
}