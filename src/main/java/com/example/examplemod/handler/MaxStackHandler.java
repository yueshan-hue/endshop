package com.example.examplemod.handler;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@EventBusSubscriber(modid = "endfieldstore")
public class MaxStackHandler {

    private static final int BASE_STACK_SIZE = 1000;
    private static final int VANILLA_MAX_STACK = 64;

    // 检查类是否存在的标志
    private static boolean hasProtocolCoreBlock = true;
    private static boolean hasProtocolCoreScreenHandler = true;
    private static boolean hasProtocolCoreBlockEntity = true;

    static {
        try {
            Class.forName("com.besson.endfield.block.custom.ProtocolAnchorCoreBlock");
        } catch (ClassNotFoundException e) {
            hasProtocolCoreBlock = false;
        }
        try {
            Class.forName("com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler");
        } catch (ClassNotFoundException e) {
            hasProtocolCoreScreenHandler = false;
        }
        try {
            Class.forName("com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity");
        } catch (ClassNotFoundException e) {
            hasProtocolCoreBlockEntity = false;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!hasProtocolCoreScreenHandler) return;

        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        AbstractContainerMenu container = player.containerMenu;

        // 使用类名比较而非 instanceof
        String className = container.getClass().getName();
        if (!"com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler".equals(className)) return;
        if (player.tickCount % 20 != 0) return;

        try {
            // 反射获取 getPos 方法
            java.lang.reflect.Method getPos = container.getClass().getMethod("getPos");
            BlockPos pos = (BlockPos) getPos.invoke(container);

            int level = getCurrentBlockLevel(pos, player);
            int MAX_STACK_SIZE = BASE_STACK_SIZE + ((level - 1) * 1000);
            checkAndFixStacks(container, player, MAX_STACK_SIZE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!hasProtocolCoreScreenHandler) return;

        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        AbstractContainerMenu container = event.getContainer();
        String className = container.getClass().getName();
        if (!"com.besson.endfield.screen.custom.ProtocolAnchorCoreScreenHandler".equals(className)) return;

        try {
            java.lang.reflect.Method getPos = container.getClass().getMethod("getPos");
            BlockPos pos = (BlockPos) getPos.invoke(container);

            int level = getCurrentBlockLevel(pos, player);
            int MAX_STACK_SIZE = BASE_STACK_SIZE + ((level - 1) * 1000);
            checkAndFixStacks(container, player, MAX_STACK_SIZE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!hasProtocolCoreBlock || !hasProtocolCoreBlockEntity) return;

        if (event.getLevel().isClientSide()) return;

        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        // 使用类名比较检查方块类型
        String blockClassName = state.getBlock().getClass().getName();
        if (!"com.besson.endfield.block.custom.ProtocolAnchorCoreBlock".equals(blockClassName)) return;

        LevelAccessor levelAccessor = event.getLevel();
        if (!(levelAccessor instanceof Level level)) return;

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return;

        String beClassName = blockEntity.getClass().getName();
        if (!"com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity".equals(beClassName)) return;

        try {
            // 反射获取 getItemStackHandler 方法
            java.lang.reflect.Method getItemStackHandler = blockEntity.getClass().getMethod("getItemStackHandler");
            Object itemHandler = getItemStackHandler.invoke(blockEntity);

            java.lang.reflect.Method getStackInSlot = itemHandler.getClass().getMethod("getStackInSlot", int.class);
            java.lang.reflect.Method extractItem = itemHandler.getClass().getMethod("extractItem", int.class, int.class, boolean.class);

            for (int i = 0; i < 54; i++) {
                ItemStack stack = (ItemStack) getStackInSlot.invoke(itemHandler, i);
                if (stack.isEmpty()) continue;

                int count = stack.getCount();
                extractItem.invoke(itemHandler, i, count, false);

                int fullStacks = count / VANILLA_MAX_STACK;
                int remainder = count % VANILLA_MAX_STACK;

                for (int j = 0; j < fullStacks; j++) {
                    ItemStack newStack = stack.copy();
                    newStack.setCount(VANILLA_MAX_STACK);
                    Block.popResource(level, pos, newStack);
                }

                if (remainder > 0) {
                    ItemStack remainderStack = stack.copy();
                    remainderStack.setCount(remainder);
                    Block.popResource(level, pos, remainderStack);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static int getCurrentBlockLevel(BlockPos pos, Player player) {
        try {
            if (!(player.level() instanceof ServerLevel serverLevel)) return 1;

            Path worldPath = serverLevel.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
            File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();

            if (!dataFile.exists()) return 1;

            CompoundTag root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());
            String key = pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

            if (root.contains("levels")) {
                ListTag list = root.getList("levels", 10);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag entry = list.getCompound(i);
                    if (entry.getString("pos").equals(key)) {
                        int level = entry.getInt("level");
                        return level == 0 ? 1 : level;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return 1;
    }

    private static void checkAndFixStacks(AbstractContainerMenu container, Player player, int MAX_STACK_SIZE) {
        for (int i = 0; i < 54; i++) {
            Slot slot = container.getSlot(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;

            for (int j = i + 1; j < 54; j++) {
                Slot otherSlot = container.getSlot(j);
                ItemStack otherStack = otherSlot.getItem();
                if (otherStack.isEmpty()) continue;

                if (ItemStack.isSameItemSameComponents(stack, otherStack)) {
                    int space = MAX_STACK_SIZE - stack.getCount();
                    if (space > 0) {
                        int moveCount = Math.min(space, otherStack.getCount());
                        stack.grow(moveCount);
                        otherStack.shrink(moveCount);
                        if (otherStack.isEmpty()) otherSlot.set(ItemStack.EMPTY);
                    }
                }
            }

            if (stack.getCount() > MAX_STACK_SIZE) {
                int extra = stack.getCount() - MAX_STACK_SIZE;
                stack.setCount(MAX_STACK_SIZE);

                for (int j = 0; j < 54; j++) {
                    if (j == i) continue;
                    Slot emptySlot = container.getSlot(j);
                    if (emptySlot.getItem().isEmpty()) {
                        ItemStack newStack = stack.copy();
                        newStack.setCount(Math.min(extra, MAX_STACK_SIZE));
                        emptySlot.set(newStack);
                        extra -= newStack.getCount();
                        if (extra <= 0) break;
                    }
                }

                if (extra > 0) {
                    ItemStack returnStack = stack.copy();
                    returnStack.setCount(extra);
                    player.getInventory().placeItemBackInInventory(returnStack);
                }
            }
        }
    }
}