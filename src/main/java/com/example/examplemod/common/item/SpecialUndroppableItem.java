package com.example.examplemod.common.item;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.data.PlayerTaskDataManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@EventBusSubscriber(modid = "endfieldstore")
public class SpecialUndroppableItem extends Item {
    private static final Random RANDOM = new Random();

    // 用于检测跳跃，记录玩家上一帧是否在地面上
    private static final Map<Player, Boolean> lastOnGround = new HashMap<>();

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

    @Override
    public void setDamage(ItemStack stack, int damage) {
        if (damage >= CUSTOM_DAMAGE_FLAG) {
            int actualDamage = damage - CUSTOM_DAMAGE_FLAG;
            if (actualDamage >= stack.getMaxDamage()) {
                // 耐久耗尽，销毁物品
                stack.shrink(1);
                return;
            }
            super.setDamage(stack, actualDamage);
        } else {
            int currentDamage = super.getDamage(stack);
            if (currentDamage == 0) {
                super.setDamage(stack, 1);
            }
        }
    }

    @Override
    public int getDamage(ItemStack stack) {
        int damage = super.getDamage(stack);
        if (damage == 0) {
            return 1;
        }
        return damage;
    }

    public void customDamage(ItemStack stack, int amount, Player player) {
        if (amount <= 0) return;

        int currentDamage = super.getDamage(stack);
        int maxDamage = stack.getMaxDamage();

        if (currentDamage == 0) {
            currentDamage = 1;
        }

        int newDamage = currentDamage + amount;

        if (newDamage > maxDamage) {
            newDamage = maxDamage;
        }

        // 检查是否耐久耗尽
        if (newDamage >= maxDamage) {
            onItemBroken(stack, player);  // ← 先标记失败
            setDamage(stack, newDamage + CUSTOM_DAMAGE_FLAG);  // ← 再销毁物品
        } else {
            setDamage(stack, newDamage + CUSTOM_DAMAGE_FLAG);
        }
    }

    public int getCurrentHealth(ItemStack stack) {
        int damage = super.getDamage(stack);
        int maxDamage = stack.getMaxDamage();
        if (damage == 0) {
            damage = 1;
        }
        int health = maxDamage - damage;
        if (health < 0) health = 0;
        if (health > maxDamage) health = maxDamage;
        return health;
    }

    /**
     * 物品耐久耗尽时调用，通知服务端标记任务失败
     */
    private void onItemBroken(ItemStack stack, Player player) {
        if (player == null) return;
        if (player.level().isClientSide) return; // 只在服务端执行

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            CompoundTag tag = customData.copyTag();
            String taskId = tag.getString("TaskId");
            String itemId = tag.getString("ItemId");

            if (taskId != null && !taskId.isEmpty() && player instanceof ServerPlayer serverPlayer) {
                EndfieldStoreMod.LOGGER.info("【调试】快递物品耐久耗尽，标记失败 - taskId: {}, itemId: {}, player: {}",
                        taskId, itemId, player.getName().getString());
                PlayerTaskDataManager.markTaskCategoryFailedByItem(taskId, itemId, serverPlayer);
            }
        }
    }

    private ChatFormatting getHealthColor(double percent) {
        if (percent >= 0.75) {
            return ChatFormatting.GREEN;
        } else if (percent >= 0.50) {
            return ChatFormatting.BLUE;
        } else if (percent >= 0.25) {
            return ChatFormatting.YELLOW;
        } else {
            return ChatFormatting.RED;
        }
    }

    // ==================== 静态辅助方法：在玩家背包中查找并扣除血量 ====================

    /**
     * 在玩家背包中查找该物品并扣除血量
     * @param player 玩家
     * @param amount 扣除的血量
     */
    private static void tryDamageInInventory(Player player, int amount) {
        if (player == null) return;

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SpecialUndroppableItem specialItem) {
                int currentHealth = specialItem.getCurrentHealth(stack);
                if (currentHealth >= amount) {
                    specialItem.customDamage(stack, amount, player);
                    return;
                } else if (currentHealth > 0) {
                    specialItem.customDamage(stack, currentHealth, player);
                    return;
                }
            }
        }
    }

    /**
     * 扣除背包中特殊物品一定百分比的当前生命值
     * @param player 玩家
     * @param percent 扣除百分比（如0.25表示25%）
     */
    private static void damageItemByPercent(Player player, float percent) {
        if (player == null) return;
        if (percent <= 0 || percent > 1) return;

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SpecialUndroppableItem specialItem) {
                int currentHealth = specialItem.getCurrentHealth(stack);
                if (currentHealth > 0) {
                    int damageAmount = Math.max(1, (int) (currentHealth * percent));
                    specialItem.customDamage(stack, damageAmount, player);
                    // 只扣除第一个找到的特殊物品，如果需要扣除所有特殊物品，可以删除这行break
                    break;
                }
            }
        }
    }

    // ==================== 事件监听 ====================

    /**
     * 玩家攻击实体时，检查背包中是否有该物品，扣除1血量
     */
    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        tryDamageInInventory(player, 1);
    }

    /**
     * 玩家被攻击时，检查背包中是否有该物品，扣除1血量
     */
    @SubscribeEvent
    public static void onPlayerHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        tryDamageInInventory(player, 1);
    }

    /**
     * 玩家跳跃时，检查背包中是否有该物品，扣除10血量
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        // 检测跳跃
        boolean isOnGround = player.onGround();
        boolean wasOnGround = lastOnGround.getOrDefault(player, true);

        if (!isOnGround && wasOnGround && !player.isFallFlying()) {
            tryDamageInInventory(player, 10);
        }

        lastOnGround.put(player, isOnGround);
    }

    /**
     * 玩家死亡时，保留该物品在物品栏中（不掉落）
     */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player player = event.getEntity();

        for (int i = 0; i < original.getInventory().getContainerSize(); i++) {
            ItemStack stack = original.getInventory().getItem(i);
            if (stack.getItem() instanceof SpecialUndroppableItem) {
                player.getInventory().setItem(i, stack.copy());
                original.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /**
     * 玩家使用末影珍珠、紫颂果等传送时，扣除当前生命值的25%
     */
    @SubscribeEvent
    public static void onEnderPearlTeleport(EntityTeleportEvent.EnderPearl event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) return;

        damageItemByPercent(player, 0.25f);
    }

    /**
     * 玩家使用紫颂果传送时，扣除当前生命值的25%
     */
    @SubscribeEvent
    public static void onChorusFruitTeleport(EntityTeleportEvent.ChorusFruit event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) return;

        damageItemByPercent(player, 0.25f);
    }

    /**
     * 玩家改变维度时，如果目标维度是虚空维度则不扣除生命值
     * godown 命令传送到虚空维度会触发此事件
     */
    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        // 获取目标维度
        ResourceLocation targetDimension = event.getTo().location();

        // 如果目标维度是虚空维度，则不扣除生命值
        if (targetDimension.equals(ResourceLocation.parse("endfieldstore:void_world"))) {
            return;
        }

        damageItemByPercent(player, 0.25f);
    }

    /**
     * 其他类型的传送（不包括末影珍珠和紫颂果），扣除当前生命值的25%
     * 注意：godown命令会触发此事件，但由于无法获取目标维度，所以保留此事件用于非维度变化的传送
     */
    @SubscribeEvent
    public static void onEntityTeleport(EntityTeleportEvent event) {
        // 排除已经单独处理的末影珍珠和紫颂果事件
        if (event instanceof EntityTeleportEvent.EnderPearl) return;
        if (event instanceof EntityTeleportEvent.ChorusFruit) return;

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) return;

        // 对于不改变维度的传送（如原地传送），正常扣除生命值
        damageItemByPercent(player, 0.25f);
    }

    // ==================== 提示框 ====================

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            CompoundTag tag = customData.copyTag();
            String taskId = tag.getString("TaskId");
            String itemId = tag.getString("ItemId");
            if (taskId != null && !taskId.isEmpty()) {
                tooltipComponents.add(Component.literal("§e委托ID: §f" + taskId));
            } else {
                tooltipComponents.add(Component.literal("§c委托ID: 未找到").withStyle(ChatFormatting.RED));
            }
            if (itemId != null && !itemId.isEmpty()) {
                // 显示物品名称
                ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
                if (itemResource != null) {
                    Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(itemResource);
                    if (item != null) {
                        String itemName = new ItemStack(item).getHoverName().getString();
                        tooltipComponents.add(Component.literal("§e物品: §f" + itemName));
                    }
                }
            }
        } else {
            tooltipComponents.add(Component.literal("§c委托ID: 无效").withStyle(ChatFormatting.RED));
        }

        int maxDamage = stack.getMaxDamage();
        int currentHealth = getCurrentHealth(stack);
        double percent = (double) currentHealth / maxDamage;
        ChatFormatting color = getHealthColor(percent);

        tooltipComponents.add(Component.literal("血量: ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal(String.valueOf(currentHealth)).withStyle(color)));

        tooltipComponents.add(Component.literal("§d灵魂绑定§7 - 死亡不会掉落").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltipComponents.add(Component.literal("§c传送时扣除25%当前生命值").withStyle(ChatFormatting.RED));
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