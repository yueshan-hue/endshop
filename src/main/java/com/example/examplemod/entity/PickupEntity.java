package com.example.examplemod.entity;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.item.ModItems;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PickupEntity extends Entity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // 定义动画
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.pickup.idle");

    // 定义数据同步
    private static final EntityDataAccessor<Float> DATA_ENERGY =
            SynchedEntityData.defineId(PickupEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEALTH =
            SynchedEntityData.defineId(PickupEntity.class, EntityDataSerializers.FLOAT);

    // 常量定义
    private static final float MAX_ENERGY = 12000.0f;      // 最大能量12000
    private static final float MAX_HEALTH = 500.0f;        // 最大血量500
    private static final int NUCLEAR_EXPLOSION_RADIUS = 33; // 核爆半径33格

    // 能量消耗相关（为以后乘骑做准备）
    private static final float ENERGY_CONSUME_PER_TICK = 0.3335f; // 每tick消耗能量
    private int energyConsumeTimer = 0;

    public PickupEntity(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ENERGY, 0.0f);           // 默认能量为0
        builder.define(DATA_HEALTH, MAX_HEALTH);     // 默认血量为满
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Energy")) {
            this.setEnergy(tag.getFloat("Energy"));
        } else {
            this.setEnergy(0.0f);
        }

        if (tag.contains("Health")) {
            this.setHealth(tag.getFloat("Health"));
        } else {
            this.setHealth(MAX_HEALTH);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Energy", this.getEnergy());
        tag.putFloat("Health", this.getHealth());
    }

    // 能量相关方法
    public float getEnergy() {
        return this.entityData.get(DATA_ENERGY);
    }

    public void setEnergy(float energy) {
        float newEnergy = Math.max(0, Math.min(MAX_ENERGY, energy));
        this.entityData.set(DATA_ENERGY, newEnergy);
    }

    // 血量相关方法
    public float getHealth() {
        return this.entityData.get(DATA_HEALTH);
    }

    public void setHealth(float health) {
        float newHealth = Math.max(0, Math.min(MAX_HEALTH, health));
        this.entityData.set(DATA_HEALTH, newHealth);

        // 血量为0时触发核爆
        if (newHealth <= 0 && !this.level().isClientSide) {
            nuclearExplode();
        }
    }

    // 核爆方法 - 破坏33*33范围的方块
    private void nuclearExplode() {
        if (!this.level().isClientSide) {
            // 创建核爆效果
            this.level().explode(this, this.getX(), this.getY(), this.getZ(),
                    NUCLEAR_EXPLOSION_RADIUS, Level.ExplosionInteraction.TNT);

            // 额外破坏33*33范围的方块
            BlockPos center = this.blockPosition();
            int radius = NUCLEAR_EXPLOSION_RADIUS / 2; // 约16格半径，覆盖33*33范围

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        BlockPos pos = center.offset(x, y, z);
                        double distance = Math.sqrt(x*x + y*y + z*z);
                        if (distance <= radius) {
                            this.level().destroyBlock(pos, true);
                        }
                    }
                }
            }

            // 移除实体
            this.discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            // 怪物攻击直接扣血
            if (source.getEntity() != null && !(source.getEntity() instanceof Player)) {
                float currentHealth = getHealth();
                setHealth(currentHealth - amount);
            }
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (!this.level().isClientSide) {
            // 使用油桶添加能量
            if (itemStack.getItem() == ModItems.YOU.get()) {
                float currentEnergy = getEnergy();
                if (currentEnergy < MAX_ENERGY) {
                    if (!player.isCreative()) {
                        itemStack.shrink(1);
                    }
                    setEnergy(currentEnergy + 1000.0f); // 一桶油回复1000能量
                    player.sendSystemMessage(Component.literal("§a能量 +1000，当前能量: " + (int)(currentEnergy + 1000) + "/" + (int)MAX_ENERGY));
                    player.swing(hand);
                } else {
                    player.sendSystemMessage(Component.literal("§c能量已满！"));
                }
                return InteractionResult.SUCCESS;
            }

            // 使用铁锭回复血量
            if (itemStack.getItem() == Items.IRON_INGOT) {
                float currentHealth = getHealth();
                if (currentHealth < MAX_HEALTH) {
                    if (!player.isCreative()) {
                        itemStack.shrink(1);
                    }
                    setHealth(currentHealth + 1.0f);
                    player.sendSystemMessage(Component.literal("§a血量 +1，当前血量: " + (int)(currentHealth + 1) + "/" + (int)MAX_HEALTH));
                    player.swing(hand);
                } else {
                    player.sendSystemMessage(Component.literal("§c血量已满！"));
                }
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public void tick() {
        super.tick();

        // 能量消耗逻辑（为以后乘骑做准备）
        // 当将来添加乘骑功能时，可以在驾驶状态下消耗能量
        // 能量为0时，车辆无法前进
    }

    // GeoEntity 动画相关方法
    private PlayState predicate(AnimationState<PickupEntity> state) {
        state.getController().setAnimation(IDLE_ANIMATION);
        return PlayState.CONTINUE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 5, this::predicate));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected void reorderBubbleStops() {
        // 不需要实现
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    // 模型类 - 作为内部类（不是public）
    public static class PickupModel extends GeoModel<PickupEntity> {
        @Override
        public ResourceLocation getModelResource(PickupEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "geo/entity/pickup.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(PickupEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "textures/entity/pickup.png");
        }

        @Override
        public ResourceLocation getAnimationResource(PickupEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "animations/entity/pickup.animation.json");
        }
    }

    // 渲染器类 - 作为内部类（不是public）
    public static class PickupRenderer extends GeoEntityRenderer<PickupEntity> {
        public PickupRenderer(EntityRendererProvider.Context renderManager) {
            super(renderManager, new PickupModel());
        }
    }
}