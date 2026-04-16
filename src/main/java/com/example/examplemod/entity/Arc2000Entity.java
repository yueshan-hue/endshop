package com.example.examplemod.entity;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.block.ZhongmodiDitaiBlock;
import com.example.examplemod.common.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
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

public class Arc2000Entity extends IronGolem implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation XINGZOU = RawAnimation.begin().thenLoop("animation.arc2000.xingzou");
    private static final RawAnimation ZUOZHUAN = RawAnimation.begin().thenPlayAndHold("animation.arc2000.right_turn");
    private static final RawAnimation YOUZHUAN = RawAnimation.begin().thenPlayAndHold("animation.arc2000.left_turn");
    private static final RawAnimation ZUOZHUAN2 = RawAnimation.begin().thenPlayAndHold("animation.arc2000.right_turn_return");
    private static final RawAnimation YOUZHUAN2 = RawAnimation.begin().thenPlayAndHold("animation.arc2000.left_turn_return");

    private static final EntityDataAccessor<Boolean> DATA_SADDLE =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_ENERGY =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_IS_BEING_CARRIED =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_CARRIER_ID =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DRIVER_ID =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PASSENGER_ID =
            SynchedEntityData.defineId(Arc2000Entity.class, EntityDataSerializers.INT);

    private float maxSpeed = 0.8f;
    private float acceleration = 0.05f;
    private float turnSpeed = 5.0f;
    private float currentSpeed = 0.0f;
    private int climbCooldown = 0;
    private float lastYaw = 0.0f;
    private boolean wasTurningLeft = false;
    private boolean wasTurningRight = false;
    private int energyConsumeTimer = 0;
    private static final int ENERGY_CONSUME_INTERVAL = 20;
    private static final float ENERGY_CONSUME_AMOUNT = 0.0185f;

    public Arc2000Entity(EntityType<? extends IronGolem> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(false);

        // ✅ 使用 Attribute 修改步进高度
        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.0D);
    }

    @Override
    protected void registerGoals() {
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SADDLE, true);
        builder.define(DATA_ENERGY, 100.0f);
        builder.define(DATA_IS_BEING_CARRIED, false);
        builder.define(DATA_CARRIER_ID, -1);
        builder.define(DATA_DRIVER_ID, -1);
        builder.define(DATA_PASSENGER_ID, -1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddle", this.entityData.get(DATA_SADDLE));
        tag.putFloat("Energy", this.entityData.get(DATA_ENERGY));
        tag.putBoolean("IsBeingCarried", this.entityData.get(DATA_IS_BEING_CARRIED));
        tag.putInt("CarrierId", this.entityData.get(DATA_CARRIER_ID));
        tag.putInt("DriverId", this.entityData.get(DATA_DRIVER_ID));
        tag.putInt("PassengerId", this.entityData.get(DATA_PASSENGER_ID));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SADDLE, tag.getBoolean("Saddle"));
        if (tag.contains("Energy")) {
            this.entityData.set(DATA_ENERGY, tag.getFloat("Energy"));
        } else {
            this.entityData.set(DATA_ENERGY, 100.0f);
        }
        this.entityData.set(DATA_IS_BEING_CARRIED, tag.getBoolean("IsBeingCarried"));
        this.entityData.set(DATA_CARRIER_ID, tag.getInt("CarrierId"));
        this.entityData.set(DATA_DRIVER_ID, tag.getInt("DriverId"));
        this.entityData.set(DATA_PASSENGER_ID, tag.getInt("PassengerId"));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            if (isBeingCarried()) {
                setBeingCarried(false, null);
            }

            float currentEnergy = getEnergy();
            setEnergy(currentEnergy - 1);

            if (source.getDirectEntity() != null && !(source.getDirectEntity() instanceof Player)) {
                Entity projectile = source.getDirectEntity();
                if (!this.level().isClientSide) {
                    projectile.discard();
                }
            }
        }
        return false;
    }

    public float getEnergy() {
        return this.entityData.get(DATA_ENERGY);
    }

    public void setEnergy(float energy) {
        float newEnergy = Math.max(0, Math.min(100, energy));
        this.entityData.set(DATA_ENERGY, newEnergy);
        if (newEnergy <= 0 && !this.level().isClientSide) {
            explode();
        }
    }

    public boolean isBeingCarried() {
        return this.entityData.get(DATA_IS_BEING_CARRIED);
    }

    public void setBeingCarried(boolean carried, Player carrier) {
        this.entityData.set(DATA_IS_BEING_CARRIED, carried);
        if (carried && carrier != null) {
            this.entityData.set(DATA_CARRIER_ID, carrier.getId());
            this.setNoGravity(true);
            if (this.isVehicle()) {
                this.ejectPassengers();
            }
        } else {
            this.entityData.set(DATA_CARRIER_ID, -1);
            this.setNoGravity(false);
        }
    }

    public Player getCarrier() {
        if (isBeingCarried()) {
            int carrierId = this.entityData.get(DATA_CARRIER_ID);
            Entity entity = this.level().getEntity(carrierId);
            if (entity instanceof Player) {
                return (Player) entity;
            }
        }
        return null;
    }

    private void explode() {
        if (!this.level().isClientSide) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 3.0f, Level.ExplosionInteraction.MOB);
            this.discard();
        }
    }

    public double getPassengersRidingOffset() {
        return 0.5D;
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        boolean isDriver = (passenger.getId() == this.entityData.get(DATA_DRIVER_ID));

        Vec3 localOffset;
        if (isDriver) {
            localOffset = new Vec3(0.0, 0.4, -0.7);
        } else {
            localOffset = new Vec3(0.0, 0.6, -1.5);
        }

        float yaw = this.getYRot();
        double worldX = localOffset.x * Math.cos(Math.toRadians(yaw)) - localOffset.z * Math.sin(Math.toRadians(yaw));
        double worldZ = localOffset.x * Math.sin(Math.toRadians(yaw)) + localOffset.z * Math.cos(Math.toRadians(yaw));

        Vec3 defaultPos = super.getPassengerRidingPosition(passenger);

        return new Vec3(defaultPos.x + worldX, defaultPos.y + localOffset.y, defaultPos.z + worldZ);
    }

    public boolean isSaddled() {
        return this.entityData.get(DATA_SADDLE);
    }

    @Override
    public boolean isPushable() {
        return !this.isVehicle() && !isBeingCarried();
    }

    public boolean shouldRiderSpawnVehicleHealth(Player rider) {
        return false;
    }

    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                if (!isBeingCarried() && !this.isVehicle()) {
                    setBeingCarried(true, player);
                    player.displayClientMessage(Component.literal("§a举起了摩托车"), true);
                    player.swing(hand);
                } else if (this.isVehicle()) {
                    player.displayClientMessage(Component.literal("§c车上还有人，不能举起"), true);
                } else if (isBeingCarried()) {
                    player.displayClientMessage(Component.literal("§c摩托车正在被别人举着"), true);
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (!this.level().isClientSide && itemStack.getItem() == ModItems.YOU.get()) {
            if (!player.isCreative()) {
                itemStack.shrink(1);
            }
            setEnergy(100.0f);
            player.swing(hand);
            player.displayClientMessage(Component.literal("§a能量已恢复满！"), true);
            return InteractionResult.SUCCESS;
        }

        if (!this.level().isClientSide) {
            if (!isBeingCarried()) {
                int driverId = this.entityData.get(DATA_DRIVER_ID);
                int passengerId = this.entityData.get(DATA_PASSENGER_ID);

                if (driverId != -1 && passengerId != -1) {
                    player.displayClientMessage(Component.literal("§c摩托车已满员"), true);
                    return InteractionResult.SUCCESS;
                }

                if (itemStack.getItem() == ModItems.YAOSHI.get()) {
                    if (driverId != -1) {
                        player.displayClientMessage(Component.literal("§c驾驶位已被占用"), true);
                        return InteractionResult.SUCCESS;
                    }

                    player.startRiding(this);
                    this.entityData.set(DATA_DRIVER_ID, player.getId());
                    player.displayClientMessage(Component.literal("§a你坐在了驾驶员位置（前）"), true);
                    return InteractionResult.SUCCESS;
                }

                else if (itemStack.isEmpty()) {
                    if (passengerId != -1) {
                        player.displayClientMessage(Component.literal("§c后座已被占用"), true);
                        return InteractionResult.SUCCESS;
                    }

                    player.startRiding(this);
                    this.entityData.set(DATA_PASSENGER_ID, player.getId());

                    if (driverId == -1) {
                        player.displayClientMessage(Component.literal("§a你坐在了后座（等待驾驶员）"), true);
                    } else {
                        player.displayClientMessage(Component.literal("§a你坐在了后座"), true);
                    }
                    return InteractionResult.SUCCESS;
                }
            } else {
                player.displayClientMessage(Component.literal("§c摩托车正在被举起，不能骑乘"), true);
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public void removePassenger(Entity passenger) {
        int passengerId = passenger.getId();

        if (passengerId == this.entityData.get(DATA_DRIVER_ID)) {
            this.entityData.set(DATA_DRIVER_ID, -1);
        }

        if (passengerId == this.entityData.get(DATA_PASSENGER_ID)) {
            this.entityData.set(DATA_PASSENGER_ID, -1);
        }

        super.removePassenger(passenger);
    }

    public void placeOnBlock(BlockPos pos, float yaw) {
        if (!this.level().isClientSide) {
            this.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            this.setYRot(yaw);
            this.setBeingCarried(false, null);
        }
    }

    @Override
    public void tick() {
        this.setYRot(this.yRotO);
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();

        super.tick();

        if (climbCooldown > 0) {
            climbCooldown--;
        }

        if (isBeingCarried()) {
            Player carrier = getCarrier();
            if (carrier != null && carrier.isAlive()) {
                double offsetX = 0;
                double offsetY = 2.5;
                double offsetZ = 0;

                float yaw = carrier.getYRot();
                offsetX = -Math.sin(Math.toRadians(yaw)) * 0.5;
                offsetZ = Math.cos(Math.toRadians(yaw)) * 0.5;

                Vec3 carrierPos = carrier.position();
                this.setPos(
                        carrierPos.x + offsetX,
                        carrierPos.y + offsetY,
                        carrierPos.z + offsetZ
                );

                this.setYRot(carrier.getYRot());
                lastYaw = carrier.getYRot();

                this.setDeltaMovement(0, 0, 0);
            } else {
                setBeingCarried(false, null);
            }
        } else if (this.isVehicle()) {
            this.setYRot(lastYaw);
            this.yBodyRot = lastYaw;
            this.yHeadRot = lastYaw;

            if (!this.level().isClientSide) {
                energyConsumeTimer++;
                if (energyConsumeTimer >= ENERGY_CONSUME_INTERVAL) {
                    energyConsumeTimer = 0;
                    float currentEnergy = getEnergy();
                    float newEnergy = currentEnergy - ENERGY_CONSUME_AMOUNT;
                    setEnergy(newEnergy);
                    if (newEnergy <= 0) {
                        currentSpeed = 0;
                    }
                }
            }
        } else {
            lastYaw = this.getYRot();
            wasTurningLeft = false;
            wasTurningRight = false;
        }
    }

    @Override
    public void playSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    }

    @Override
    protected void playHurtSound(net.minecraft.world.damagesource.DamageSource source) {
    }

    @Override
    public void playAmbientSound() {
    }

    @Override
    protected void playSwimSound(float volume) {
    }

    protected void playFlySound(float volume) {
    }

    private PlayState predicate(AnimationState<Arc2000Entity> state) {
        if (isBeingCarried()) {
            return PlayState.STOP;
        }

        if (this.isVehicle()) {
            int driverId = this.entityData.get(DATA_DRIVER_ID);
            if (driverId != -1) {
                Entity driver = this.level().getEntity(driverId);
                if (driver instanceof Player player) {
                    float forward = player.zza;
                    float strafe = player.xxa;

                    if (strafe == 0) {
                        if (wasTurningLeft) {
                            wasTurningLeft = false;
                            state.getController().setAnimation(ZUOZHUAN2);
                            return PlayState.CONTINUE;
                        } else if (wasTurningRight) {
                            wasTurningRight = false;
                            state.getController().setAnimation(YOUZHUAN2);
                            return PlayState.CONTINUE;
                        }
                    }
                    if (strafe < 0) {
                        wasTurningLeft = true;
                        wasTurningRight = false;
                        state.getController().setAnimation(ZUOZHUAN);
                        return PlayState.CONTINUE;
                    } else if (strafe > 0) {
                        wasTurningLeft = false;
                        wasTurningRight = true;
                        state.getController().setAnimation(YOUZHUAN);
                        return PlayState.CONTINUE;
                    }

                    if (forward != 0 && getEnergy() > 0) {
                        state.getController().setAnimation(XINGZOU);
                        return PlayState.CONTINUE;
                    }
                }
            }
        }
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

    @Override
    public void travel(Vec3 travelVector) {
        if (isBeingCarried()) {
            return;
        }

        super.travel(travelVector);

        if (this.isAlive()) {
            int driverId = this.entityData.get(DATA_DRIVER_ID);
            if (driverId != -1) {
                Entity driver = this.level().getEntity(driverId);
                if (driver instanceof Player player) {

                    float forward = player.zza;
                    float strafe = player.xxa;

                    if (getEnergy() <= 0) {
                        currentSpeed = 0;
                        return;
                    }

                    if (forward > 0) {
                        currentSpeed = Math.min(currentSpeed + acceleration, maxSpeed);
                    } else if (forward < 0) {
                        currentSpeed = Math.max(currentSpeed - acceleration * 2, -maxSpeed * 0.5f);
                    } else {
                        if (currentSpeed > 0) {
                            currentSpeed = Math.max(currentSpeed - acceleration * 2, 0);
                        } else if (currentSpeed < 0) {
                            currentSpeed = Math.min(currentSpeed + acceleration * 2, 0);
                        }
                    }

                    if (strafe != 0 && Math.abs(currentSpeed) > 0.01f) {
                        float turnAmount = -strafe * turnSpeed;
                        float newYaw = this.getYRot() + turnAmount;
                        this.setYRot(newYaw);
                        lastYaw = newYaw;
                    }

                    float yaw = this.getYRot();
                    double moveX = Math.sin(Math.toRadians(-yaw)) * currentSpeed;
                    double moveZ = Math.cos(Math.toRadians(yaw)) * currentSpeed;

                    double currentVerticalSpeed = this.getDeltaMovement().y;

                    this.setDeltaMovement(moveX, currentVerticalSpeed, moveZ);

                    if (this.horizontalCollision && Math.abs(currentSpeed) > 0.1f && climbCooldown <= 0) {
                        this.setDeltaMovement(this.getDeltaMovement().x, 0.42D, this.getDeltaMovement().z);
                        climbCooldown = 10;
                    }
                } else {
                    currentSpeed = 0;
                }
            } else {
                currentSpeed = 0;
            }
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        int driverId = this.entityData.get(DATA_DRIVER_ID);
        if (driverId != -1) {
            Entity entity = this.level().getEntity(driverId);
            if (entity instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    // 模型类
    public static class Arc2000Model extends GeoModel<Arc2000Entity> {
        @Override
        public ResourceLocation getModelResource(Arc2000Entity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "geo/entity/arc2000.geo.json");
        }
        @Override
        public ResourceLocation getTextureResource(Arc2000Entity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "textures/entity/arc2000.png");
        }
        @Override
        public ResourceLocation getAnimationResource(Arc2000Entity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "animations/entity/arc2000.animation.json");
        }
    }

    // 渲染器类
    public static class Arc2000Renderer extends GeoEntityRenderer<Arc2000Entity> {
        public Arc2000Renderer(EntityRendererProvider.Context renderManager) {
            super(renderManager, new Arc2000Model());
        }
    }
}

// HUD事件
@EventBusSubscriber(modid = EndfieldStoreMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
class HudEvents {
    @SubscribeEvent
    public static void onRenderGui(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && player.getVehicle() instanceof Arc2000Entity vehicle) {
            GuiGraphics guiGraphics = event.getGuiGraphics();
            int width = mc.getWindow().getGuiScaledWidth();
            int height = mc.getWindow().getGuiScaledHeight();
            float energy = vehicle.getEnergy();
            int energyInt = (int) energy;
            int barWidth = 100;
            int barHeight = 10;
            int x = width - barWidth - 10;
            int y = height - barHeight - 10;
            guiGraphics.fill(x - 1, y - 1, x + barWidth + 1, y + barHeight + 1, 0xFF000000);
            guiGraphics.fill(x, y, x + barWidth, y + barHeight, 0xFF444444);
            int fillWidth = (int)(barWidth * (energy / 100.0f));
            int color;
            if (energy > 70) {
                color = 0xFF00FF00;
            } else if (energy > 30) {
                color = 0xFFFFFF00;
            } else {
                color = 0xFFFF0000;
            }
            guiGraphics.fill(x, y, x + fillWidth, y + barHeight, color);
            guiGraphics.drawString(mc.font, "⚡ " + energyInt + "%", x, y - 10, 0xFFFFFF);
        }
    }
}

// 放置事件
@EventBusSubscriber(modid = EndfieldStoreMod.MODID)
class PlaceEvents {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();

        if (!level.isClientSide && player.isShiftKeyDown()) {
            AABB searchBox = player.getBoundingBox().inflate(10.0D);

            for (Entity entity : level.getEntities(player, searchBox)) {
                if (entity instanceof Arc2000Entity motorcycle) {
                    if (motorcycle.isBeingCarried() && motorcycle.getCarrier() == player) {
                        BlockPos clickPos = event.getPos();
                        BlockState clickedBlock = level.getBlockState(clickPos);

                        if (clickedBlock.getBlock() instanceof ZhongmodiDitaiBlock) {
                            BlockEntity blockEntity = level.getBlockEntity(clickPos);
                            if (blockEntity instanceof ZhongmodiDitaiBlock.ZhongmodiDitaiEntity ditaiEntity) {
                                if (ditaiEntity.hasMotorcycle()) {
                                    player.displayClientMessage(Component.literal("§c这个展示台已经有一辆摩托车了"), true);
                                    event.setCanceled(true);
                                    event.setCancellationResult(InteractionResult.SUCCESS);
                                    break;
                                }

                                if (ditaiEntity.hasFreeSlot()) {
                                    int slot = ditaiEntity.getFirstAvailableSlot();
                                    if (slot != -1) {
                                        ditaiEntity.setMotorcycle(slot, player.getYRot());

                                        motorcycle.discard();

                                        player.displayClientMessage(Component.literal("§a摩托车已放入展示台，占用槽位 " + (slot + 1)), true);

                                        event.setCanceled(true);
                                        event.setCancellationResult(InteractionResult.SUCCESS);
                                        break;
                                    }
                                } else {
                                    player.displayClientMessage(Component.literal("§c展示台没有空槽位了"), true);
                                }
                            }
                        } else {
                            BlockPos placePos = clickPos.relative(event.getFace());
                            if (level.getBlockState(placePos).isAir()) {
                                motorcycle.placeOnBlock(placePos, player.getYRot());
                                player.displayClientMessage(Component.literal("§a放下了摩托车"), true);
                                event.setCanceled(true);
                                event.setCancellationResult(InteractionResult.SUCCESS);
                                break;
                            }
                        }
                        break;
                    }
                }
            }
        }
    }
}