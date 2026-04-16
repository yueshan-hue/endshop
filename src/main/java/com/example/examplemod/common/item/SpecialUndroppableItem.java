package com.example.examplemod.common.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import java.util.Random;

@EventBusSubscriber(modid = "endfieldstore")
public class SpecialUndroppableItem extends Item {
    private static final Random RANDOM = new Random();

    public SpecialUndroppableItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Level level = entity.level();
        if (!level.isClientSide) {
            AABB box = entity.getBoundingBox().inflate(10.0D);
            for (Player player : level.getEntitiesOfClass(Player.class, box)) {
                if (player.getInventory().add(stack)) {
                    entity.discard();
                    player.displayClientMessage(
                            Component.literal("快递无法丢弃").withStyle(ChatFormatting.RED),
                            true
                    );
                    return false;
                } else {
                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack invStack = player.getInventory().getItem(i);
                        if (!invStack.isEmpty() && !(invStack.getItem() instanceof SpecialUndroppableItem)) {
                            if (RANDOM.nextInt(3) == 0) {
                                player.drop(invStack.copy(), false);
                                player.getInventory().setItem(i, ItemStack.EMPTY);
                                break;
                            }
                        }
                    }
                    if (player.getInventory().add(stack)) {
                        entity.discard();
                        player.displayClientMessage(
                                Component.literal("快递无法丢弃").withStyle(ChatFormatting.RED),
                                true
                        );
                        return false;
                    }
                }
            }
            entity.lifespan = Integer.MAX_VALUE;
        }
        return false;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (player.tickCount % 10 != 0) return;

        AbstractContainerMenu container = player.containerMenu;
        if (container == null) return;

        for (int i = 0; i < container.slots.size(); i++) {
            Slot slot = container.getSlot(i);
            ItemStack stack = slot.getItem();

            if (stack.getItem() instanceof SpecialUndroppableItem) {
                if (!slot.container.equals(player.getInventory())) {
                    ItemStack takeStack = slot.remove(stack.getCount());
                    if (!player.getInventory().add(takeStack)) {
                        for (int j = 0; j < player.getInventory().getContainerSize(); j++) {
                            ItemStack invStack = player.getInventory().getItem(j);
                            if (!invStack.isEmpty() && !(invStack.getItem() instanceof SpecialUndroppableItem)) {
                                if (RANDOM.nextInt(3) == 0) {
                                    player.drop(invStack.copy(), false);
                                    player.getInventory().setItem(j, ItemStack.EMPTY);
                                    break;
                                }
                            }
                        }
                        if (!player.getInventory().add(takeStack)) {
                            player.drop(takeStack, false);
                        }
                    } else {
                        player.displayClientMessage(
                                Component.literal("快递无法放入GUI").withStyle(ChatFormatting.RED),
                                true
                        );
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        AbstractContainerMenu container = event.getContainer();
        if (container == null) return;

        for (int i = 0; i < container.slots.size(); i++) {
            Slot slot = container.getSlot(i);
            ItemStack stack = slot.getItem();

            if (stack.getItem() instanceof SpecialUndroppableItem) {
                if (!slot.container.equals(player.getInventory())) {
                    ItemStack takeStack = slot.remove(stack.getCount());
                    if (!player.getInventory().add(takeStack)) {
                        for (int j = 0; j < player.getInventory().getContainerSize(); j++) {
                            ItemStack invStack = player.getInventory().getItem(j);
                            if (!invStack.isEmpty() && !(invStack.getItem() instanceof SpecialUndroppableItem)) {
                                if (RANDOM.nextInt(3) == 0) {
                                    player.drop(invStack.copy(), false);
                                    player.getInventory().setItem(j, ItemStack.EMPTY);
                                    break;
                                }
                            }
                        }
                        if (!player.getInventory().add(takeStack)) {
                            player.drop(takeStack, false);
                        }
                    } else {
                        player.displayClientMessage(
                                Component.literal("快递无法放入GUI").withStyle(ChatFormatting.RED),
                                true
                        );
                    }
                }
            }
        }
    }
}