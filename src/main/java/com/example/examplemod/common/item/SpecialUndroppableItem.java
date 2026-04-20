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

    // 用于区分自定义扣除和游戏正常扣除的标记值
    private static final int CUSTOM_DAMAGE_FLAG = 10000;

    public SpecialUndroppableItem(Properties properties) {
        super(properties);
    }

    // ==================== 耐久相关方法 ====================

    @Override
    public boolean isDamageable(ItemStack stack) {
        return true;
    }

    /**
     * 混合耐久系统：
     * - 正常游戏操作（damage 为 1,2 等小数值）→ 不扣耐久，强制锁定为 1
     * - 通过 customDamage 方法传入的大数值（带标记）→ 正常扣除
     */
    @Override
    public void setDamage(ItemStack stack, int damage) {
        // 检查是否是自定义扣除（传入 damage >= CUSTOM_DAMAGE_FLAG）
        if (damage >= CUSTOM_DAMAGE_FLAG) {
            // 实际损耗 = 传入值 - 标记值
            int actualDamage = damage - CUSTOM_DAMAGE_FLAG;
            // 确保不超过最大耐久
            if (actualDamage > stack.getMaxDamage()) {
                actualDamage = stack.getMaxDamage();
            }
            if (actualDamage < 0) {
                actualDamage = 0;
            }
            super.setDamage(stack, actualDamage);
        } else {
            // 正常游戏操作：不扣耐久，保持当前 damage 不变
            // 但如果是初始状态或 damage 为 0，则设置为 1 以显示耐久条
            int currentDamage = super.getDamage(stack);
            if (currentDamage == 0) {
                super.setDamage(stack, 1);
            }
            // 其他情况保持原样，不做任何修改
        }
    }

    @Override
    public int getDamage(ItemStack stack) {
        int damage = super.getDamage(stack);
        // 如果 damage 为 0，返回 1（保证耐久条显示）
        if (damage == 0) {
            return 1;
        }
        return damage;
    }

    /**
     * 自定义扣除耐久方法（增量扣除）
     * @param stack 物品堆
     * @param amount 要扣除的耐久值（1-300）
     */
    public void customDamage(ItemStack stack, int amount) {
        if (amount <= 0) return;

        int currentDamage = super.getDamage(stack);
        int maxDamage = stack.getMaxDamage();

        // 确保 currentDamage 至少为 1
        if (currentDamage == 0) {
            currentDamage = 1;
        }

        int newDamage = currentDamage + amount;

        // 限制不超过最大耐久
        if (newDamage > maxDamage) {
            newDamage = maxDamage;
        }

        // 传入 标记值 + 新的总损耗值
        super.setDamage(stack, newDamage);
        // 触发自定义扣除逻辑（通过标记值重新调用 setDamage）
        // 但为了避免递归，直接设置并标记
        setDamage(stack, newDamage + CUSTOM_DAMAGE_FLAG);
    }

    /**
     * 获取当前剩余血量（耐久值）
     * @param stack 物品堆
     * @return 剩余血量（1-300）
     */
    public int getCurrentHealth(ItemStack stack) {
        int damage = super.getDamage(stack);
        int maxDamage = stack.getMaxDamage();
        // 如果 damage 为 0，视为 1
        if (damage == 0) {
            damage = 1;
        }
        int health = maxDamage - damage;
        // 确保血量在有效范围内
        if (health < 0) health = 0;
        if (health > maxDamage) health = maxDamage;
        return health;
    }

    /**
     * 根据血量百分比获取颜色
     */
    private ChatFormatting getHealthColor(double percent) {
        if (percent >= 0.75) {
            return ChatFormatting.GREEN;      // 绿色 - 充足 (≥75%)
        } else if (percent >= 0.50) {
            return ChatFormatting.BLUE;       // 蓝色 - 良好 (50%-75%)
        } else if (percent >= 0.25) {
            return ChatFormatting.YELLOW;     // 黄色 - 警告 (25%-50%)
        } else {
            return ChatFormatting.RED;        // 红色 - 危险 (<25%)
        }
    }

    // ==================== 提示框 ====================

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        // 添加委托ID
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            String taskId = customData.copyTag().getString("TaskId");
            if (taskId != null && !taskId.isEmpty()) {
                tooltipComponents.add(Component.literal("§e委托ID: §f" + taskId));
            } else {
                tooltipComponents.add(Component.literal("§c委托ID: 未找到").withStyle(ChatFormatting.RED));
            }
        } else {
            tooltipComponents.add(Component.literal("§c委托ID: 无效").withStyle(ChatFormatting.RED));
        }

        // 计算当前血量（剩余耐久值）
        int maxDamage = stack.getMaxDamage();  // 301
        int currentHealth = getCurrentHealth(stack);

        // 计算百分比（基于最大耐久301）
        double percent = (double) currentHealth / maxDamage;

        // 获取颜色
        ChatFormatting color = getHealthColor(percent);

        // 添加血量显示
        tooltipComponents.add(Component.literal("血量: ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal(String.valueOf(currentHealth)).withStyle(color)));
    }

    // ==================== 原有效果 ====================

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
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