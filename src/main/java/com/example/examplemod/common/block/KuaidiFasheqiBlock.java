package com.example.examplemod.common.block;

import com.besson.endfield.block.ElectrifiableDevice;
import com.besson.endfield.util.PowerNetworkManager;
import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.block.blockentity.KuaidiFasheqiSideEntity;
import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.data.PlayerTaskDataManager;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Random;

public class KuaidiFasheqiBlock extends BaseEntityBlock {
    public static final MapCodec<KuaidiFasheqiBlock> CODEC = simpleCodec(KuaidiFasheqiBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");
    public static final BooleanProperty HAS_BATTERY = BooleanProperty.create("has_battery");

    private static final int LEFT_EXTEND = 3;
    private static final int RIGHT_EXTEND = 2;
    private static final int X_LENGTH = 9;
    private static final int Y_HEIGHT = 7;
    private static final VoxelShape SHAPE = Shapes.block();

    public KuaidiFasheqiBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CONNECTED, false)
                .setValue(HAS_BATTERY, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECTED, HAS_BATTERY);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction direction = context.getHorizontalDirection().getOpposite();
        return this.defaultBlockState()
                .setValue(FACING, direction)
                .setValue(CONNECTED, false)
                .setValue(HAS_BATTERY, false);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KuaidiFasheqiEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.KUAIDI_FASHEQI_ENTITY.get(), KuaidiFasheqiEntity::tick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide) {
            generateSurroundingBlocks(level, pos, state.getValue(FACING), true);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()) {
            generateSurroundingBlocks(level, pos, state.getValue(FACING), false);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private void generateSurroundingBlocks(Level level, BlockPos centerPos, Direction facing, boolean place) {
        for (int length = 0; length < X_LENGTH; length++) {
            for (int y = 0; y < Y_HEIGHT; y++) {
                for (int width = -LEFT_EXTEND; width <= RIGHT_EXTEND; width++) {

                    BlockPos pos;
                    switch (facing) {
                        case EAST:
                            pos = centerPos.offset(-length, y, -width);
                            break;
                        case WEST:
                            pos = centerPos.offset(length, y, -width);
                            break;
                        case SOUTH:
                            pos = centerPos.offset(-width, y, -length);
                            break;
                        case NORTH:
                            pos = centerPos.offset(-width, y, length);
                            break;
                        default:
                            pos = centerPos.offset(length, y, width);
                            break;
                    }

                    if (length == 0 && y == 0 && width == 0) {
                        continue;
                    }

                    if (place) {
                        level.setBlock(pos, ModBlocks.KUAIDI_FASHEQI_SIDE.get().defaultBlockState(), 3);

                        BlockEntity blockEntity = level.getBlockEntity(pos);
                        if (blockEntity instanceof KuaidiFasheqiSideEntity sideEntity) {
                            sideEntity.setCoreBlockPos(centerPos);
                        }
                    } else {
                        if (level.getBlockState(pos).is(ModBlocks.KUAIDI_FASHEQI_SIDE.get())) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof KuaidiFasheqiEntity entity)) {
            return InteractionResult.PASS;
        }

        ItemStack heldItem = player.getItemInHand(InteractionHand.MAIN_HAND);

        // 检查是否手持快递物品
        boolean isHoldingKuaidi = !heldItem.isEmpty() && heldItem.getItem() == ModItems.KUAIDI.get();

        if (isHoldingKuaidi) {
            player.displayClientMessage(Component.literal("§e📦 快递箱已经放入快递发射器"), true);

            boolean hasPower = state.getValue(CONNECTED) || state.getValue(HAS_BATTERY);

            if (hasPower && player instanceof ServerPlayer serverPlayer) {
                CustomData customData = heldItem.get(DataComponents.CUSTOM_DATA);
                if (customData != null && !customData.isEmpty()) {
                    CompoundTag tag = customData.copyTag();
                    String taskId = tag.getString("TaskId");
                    String itemId = tag.getString("ItemId");

                    int maxDamage = heldItem.getMaxDamage();
                    int currentDamage = heldItem.getDamageValue();
                    int currentHealth = maxDamage - currentDamage;
                    if (currentHealth < 0) currentHealth = 0;
                    double durabilityPercent = (double) currentHealth / maxDamage;
                    durabilityPercent = Math.max(0.01, Math.min(1.0, durabilityPercent));

                    if (taskId != null && !taskId.isEmpty() && itemId != null && !itemId.isEmpty()) {
                        PlayerTaskDataManager.PlayerTaskData playerTaskData = PlayerTaskDataManager.getPlayerTaskData(
                                serverPlayer.getUUID(), serverPlayer.getName().getString());
                        if (playerTaskData != null) {
                            boolean found = false;
                            for (int taskIndex = 0; taskIndex < playerTaskData.getTasks().size(); taskIndex++) {
                                PlayerTaskDataManager.Task task = playerTaskData.getTask(taskIndex);
                                if (task != null && task.getTaskId().equals(taskId)) {
                                    for (PlayerTaskDataManager.TaskCategory category : task.getCategories()) {
                                        if (category != null && category.getItemId().equals(itemId)) {
                                            PlayerTaskDataManager.setCategoryCompletedServer(
                                                    serverPlayer.getUUID(),
                                                    serverPlayer.getName().getString(),
                                                    taskIndex,
                                                    category.getCategory(),
                                                    true,
                                                    durabilityPercent
                                            );
                                            found = true;
                                            break;
                                        }
                                    }
                                    break;
                                }
                            }
                            if (found) {
                                heldItem.shrink(1);
                                // 如果有电池，消耗电池
                                if (state.getValue(HAS_BATTERY)) {
                                    entity.setHasBattery(false);
                                    player.displayClientMessage(Component.literal("§e🔋 电池已消耗"), true);
                                }
                                player.displayClientMessage(Component.literal("§a✔ 快递已发送！"), true);
                            } else {
                                player.displayClientMessage(Component.literal("§c❌ 未找到对应的委托"), true);
                            }
                        } else {
                            player.displayClientMessage(Component.literal("§c❌ 无法加载玩家委托数据"), true);
                        }
                    } else {
                        player.displayClientMessage(Component.literal("§c❌ 快递物品数据无效"), true);
                    }
                } else {
                    player.displayClientMessage(Component.literal("§c❌ 快递物品数据为空"), true);
                }
            } else if (!hasPower) {
                player.displayClientMessage(Component.literal("§c⚠ 快递发射器未通电，无法处理快递！"), true);
            }
            return InteractionResult.SUCCESS;
        }

        // 检查是否手持电池
        boolean isHoldingBattery = !heldItem.isEmpty() && heldItem.getItem() == ModItems.DIANCHI.get();

        if (isHoldingBattery) {
            if (state.getValue(HAS_BATTERY)) {
                player.displayClientMessage(Component.literal("§c⚠ 已经有一块电池了！"), true);
                return InteractionResult.CONSUME;
            } else {
                entity.setHasBattery(true);
                heldItem.shrink(1);
                player.displayClientMessage(Component.literal("§a✔ 电池已放入"), true);
                return InteractionResult.SUCCESS;
            }
        } else {
            boolean connected = state.getValue(CONNECTED);
            boolean hasBattery = state.getValue(HAS_BATTERY);

            if (connected && hasBattery) {
                player.displayClientMessage(Component.literal("§a✔ 已连接供电 (有电池备用)"), true);
            } else if (connected && !hasBattery) {
                player.displayClientMessage(Component.literal("§a✔ 已连接供电"), true);
            } else if (!connected && hasBattery) {
                player.displayClientMessage(Component.literal("§e⚡ 使用电池供电"), true);
            } else {
                player.displayClientMessage(Component.literal("§c✘ 没有连接供电"), true);
            }

            return InteractionResult.SUCCESS;
        }
    }

    public static class KuaidiFasheqiEntity extends BlockEntity implements GeoBlockEntity, ElectrifiableDevice {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private int storePower = 0;
        private static final int MAX_POWER = 1000;
        private static final int POWER_PER_TICK = 20;
        private boolean isWorking = false;
        private boolean registeredToManager = false;
        private boolean hasPowerSource = false;
        private int tickCounter = 0;
        private static final int CHECK_INTERVAL = 20;
        private boolean firstTick = true;
        private long lastPowerReceivedTime = 0;
        private static final long POWER_TIMEOUT = 5000;
        private boolean lastGeneratorExists = false;
        private boolean hasBattery = false;
        private static final Random RANDOM = new Random();
        // 电池消耗概率已移除，改为在成功处理快递时消耗

        public KuaidiFasheqiEntity(BlockPos pos, BlockState state) {
            super(ModBlocks.KUAIDI_FASHEQI_ENTITY.get(), pos, state);
            this.hasPowerSource = state.getValue(CONNECTED);
            this.hasBattery = state.getValue(HAS_BATTERY);
        }

        @Override
        public void setLevel(Level pLevel) {
            super.setLevel(pLevel);
            if (!registeredToManager && pLevel instanceof ServerLevel serverLevel) {
                PowerNetworkManager.get(serverLevel).registerConsumer(
                        this.getBlockPos(),
                        () -> {
                            int demand = this.needsPower() ? POWER_PER_TICK : 0;
                            return demand;
                        },
                        (allocatedPower) -> {
                            this.receiveElectricCharge(allocatedPower);
                        }
                );
                registeredToManager = true;
                checkPowerStatus(serverLevel, worldPosition, serverLevel.getBlockState(worldPosition));
            }
        }

        @Override
        public void setRemoved() {
            if (level instanceof ServerLevel serverLevel) {
                PowerNetworkManager.get(serverLevel).unregisterConsumer(this.getBlockPos());
            }
            super.setRemoved();
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        public static void tick(Level level, BlockPos pos, BlockState state, KuaidiFasheqiEntity entity) {
            if (level.isClientSide()) return;

            long currentTime = System.currentTimeMillis();

            if (entity.firstTick) {
                entity.firstTick = false;
                if (level instanceof ServerLevel serverLevel) {
                    entity.checkPowerStatus(serverLevel, pos, state);
                }
            }

            entity.tickCounter++;
            if (entity.tickCounter >= CHECK_INTERVAL) {
                entity.tickCounter = 0;
                if (level instanceof ServerLevel serverLevel) {
                    entity.checkPowerStatus(serverLevel, pos, state);
                }
            }

            boolean hasExternalPower = entity.storePower >= POWER_PER_TICK;

            if (hasExternalPower) {
                entity.storePower -= POWER_PER_TICK;
                entity.isWorking = true;
                entity.setChanged();
            } else if (entity.hasBattery) {
                entity.isWorking = true;
                entity.setChanged();
                // 电池不在此处自动消耗，只在成功处理快递时消耗
            } else {
                if (entity.isWorking) {
                    entity.isWorking = false;
                    entity.setChanged();
                }
            }

            if (entity.hasPowerSource && currentTime - entity.lastPowerReceivedTime > POWER_TIMEOUT) {
                entity.hasPowerSource = false;
                BlockState newState = state.setValue(CONNECTED, false);
                level.setBlock(pos, newState, 3);
                entity.setChanged();
            }
        }

        private void checkPowerStatus(ServerLevel serverLevel, BlockPos pos, BlockState state) {
            boolean hadPowerSource = this.hasPowerSource;
            boolean hasAnyGenerator = checkIfAnyGeneratorExists(serverLevel);
            boolean shouldHavePower = this.storePower > 0 && hasAnyGenerator;

            if (hasAnyGenerator != lastGeneratorExists) {
                lastGeneratorExists = hasAnyGenerator;
            }

            if (shouldHavePower != this.hasPowerSource) {
                this.hasPowerSource = shouldHavePower;
                BlockState newState = state.setValue(CONNECTED, this.hasPowerSource);
                serverLevel.setBlock(pos, newState, 3);
                this.setChanged();
            }
        }

        private boolean checkIfAnyGeneratorExists(ServerLevel serverLevel) {
            try {
                PowerNetworkManager manager = PowerNetworkManager.get(serverLevel);
                Field generatorsField = PowerNetworkManager.class.getDeclaredField("generators");
                generatorsField.setAccessible(true);
                Map<?, ?> generators = (Map<?, ?>) generatorsField.get(manager);
                return !generators.isEmpty();
            } catch (Exception e) {
                return true;
            }
        }

        public void setHasBattery(boolean hasBattery) {
            this.hasBattery = hasBattery;
            if (level != null && !level.isClientSide()) {
                BlockState state = level.getBlockState(worldPosition);
                BlockState newState = state.setValue(HAS_BATTERY, hasBattery);
                level.setBlock(worldPosition, newState, 3);
                level.sendBlockUpdated(worldPosition, state, newState, 3);
            }
            setChanged();
        }

        public boolean hasBattery() {
            return hasBattery;
        }

        @Override
        public void receiveElectricCharge(int amount) {
            this.storePower += amount;
            if (this.storePower > MAX_POWER) {
                this.storePower = MAX_POWER;
            }
            setChanged();
            this.lastPowerReceivedTime = System.currentTimeMillis();

            if (level instanceof ServerLevel serverLevel) {
                boolean hasAnyGenerator = checkIfAnyGeneratorExists(serverLevel);
                if (!hasPowerSource && amount > 0 && hasAnyGenerator) {
                    hasPowerSource = true;
                    if (level != null && !level.isClientSide()) {
                        BlockState state = level.getBlockState(worldPosition);
                        level.setBlock(worldPosition, state.setValue(CONNECTED, true), 3);
                    }
                }
            }
        }

        @Override
        public boolean needsPower() {
            return this.storePower < POWER_PER_TICK;
        }

        @Override
        public int getRequiredPower() {
            return POWER_PER_TICK;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("storePower", this.storePower);
            tag.putBoolean("isWorking", this.isWorking);
            tag.putBoolean("hasPowerSource", this.hasPowerSource);
            tag.putLong("lastPowerReceivedTime", this.lastPowerReceivedTime);
            tag.putBoolean("lastGeneratorExists", this.lastGeneratorExists);
            tag.putBoolean("hasBattery", this.hasBattery);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            this.storePower = tag.getInt("storePower");
            this.isWorking = tag.getBoolean("isWorking");
            this.hasPowerSource = tag.getBoolean("hasPowerSource");
            this.lastPowerReceivedTime = tag.getLong("lastPowerReceivedTime");
            this.lastGeneratorExists = tag.getBoolean("lastGeneratorExists");
            this.hasBattery = tag.getBoolean("hasBattery");
        }

        public int getStorePower() {
            return storePower;
        }

        public boolean hasPowerSource() {
            return hasPowerSource;
        }

        public boolean isWorking() {
            return isWorking;
        }
    }
}