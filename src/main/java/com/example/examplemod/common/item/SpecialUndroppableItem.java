package com.example.examplemod.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = "endfieldstore")
public class SpecialUndroppableItem extends Item {
    private static final Random RANDOM = new Random();

    public SpecialUndroppableItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        // 添加附魔光效，让物品更显眼
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        // 获取物品的NBT数据
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            String taskId = customData.copyTag().getString("TaskId");

            if (taskId != null && !taskId.isEmpty()) {
                tooltipComponents.add(Component.literal("§e委托ID: §f" + taskId));
            } else {
                tooltipComponents.add(Component.literal(""));
                tooltipComponents.add(Component.literal("§c委托ID: 未找到").withStyle(ChatFormatting.RED));
            }
        } else {
            tooltipComponents.add(Component.literal(""));
            tooltipComponents.add(Component.literal("§c委托ID: 无效").withStyle(ChatFormatting.RED));
        }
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