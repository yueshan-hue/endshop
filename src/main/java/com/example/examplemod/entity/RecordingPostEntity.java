package com.example.examplemod.entity;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.item.ModItems;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

public class RecordingPostEntity extends Animal implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean isKilledByFKey = false;  // 标记是否由F键触发

    public RecordingPostEntity(EntityType<? extends RecordingPostEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public void travel(net.minecraft.world.phys.Vec3 motion) {
        super.travel(net.minecraft.world.phys.Vec3.ZERO);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return true;
        }

        float newHealth = this.getHealth() - amount;

        if (newHealth <= 0) {
            // 只有非F键触发的正常攻击才掉落物品
            if (!isKilledByFKey && source.getEntity() instanceof Player player) {
                ItemStack itemStack = new ItemStack(ModItems.CAILUZHUANG.get());
                if (!player.addItem(itemStack)) {
                    player.drop(itemStack, false);
                }
            }
            return super.hurt(source, amount);
        }

        return super.hurt(source, amount);
    }

    // 按F键调用 - 掉落物品到玩家背包
    public void killWithDropToInventory(Player player) {
        if (!this.level().isClientSide && this.isAlive()) {
            isKilledByFKey = true;  // 标记为F键触发
            ItemStack itemStack = new ItemStack(ModItems.CAILUZHUANG.get());
            if (!player.addItem(itemStack)) {
                player.drop(itemStack, false);
            }
            // 直接杀死实体
            this.hurt(this.damageSources().playerAttack(player), this.getHealth());
        }
    }

    private PlayState predicate(AnimationState<RecordingPostEntity> state) {
        return PlayState.STOP;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // 不添加动画控制器
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @OnlyIn(Dist.CLIENT)
    public static class RecordingPostModel extends GeoModel<RecordingPostEntity> {
        @Override
        public ResourceLocation getModelResource(RecordingPostEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "geo/entity/recording_post.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(RecordingPostEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "textures/entity/recording_post.png");
        }

        @Override
        public ResourceLocation getAnimationResource(RecordingPostEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "animations/entity/recording_post.animation.json");
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class RecordingPostRenderer extends GeoEntityRenderer<RecordingPostEntity> {
        public RecordingPostRenderer(EntityRendererProvider.Context renderManager) {
            super(renderManager, new RecordingPostModel());
        }
    }
}