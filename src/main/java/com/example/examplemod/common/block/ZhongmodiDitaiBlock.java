package com.example.examplemod.common.block;

import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.entity.Arc2000Entity;
import com.example.examplemod.entity.ModEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ZhongmodiDitaiBlock extends BaseEntityBlock {
    public static final MapCodec<ZhongmodiDitaiBlock> CODEC = simpleCodec(ZhongmodiDitaiBlock::new);
    private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0);

    public ZhongmodiDitaiBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ZhongmodiDitaiEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.ZHONMODI_DITAI_ENTITY.get(), ZhongmodiDitaiEntity::serverTick);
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
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ZhongmodiDitaiEntity entity)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            Vec3 eyePos = player.getEyePosition(1.0F);
            Vec3 lookVec = player.getLookAngle();
            Vec3 endPos = eyePos.add(lookVec.scale(5.0));

            if (entity.hasMotorcycle()) {
                int slot = entity.getMotorcycleSlot();
                Vec3 itemPos = entity.calculateTargetPosition(slot);
                AABB itemBox = new AABB(
                        itemPos.x - 0.4, itemPos.y, itemPos.z - 0.4,
                        itemPos.x + 0.4, itemPos.y + 0.8, itemPos.z + 0.4
                );

                Optional<Vec3> hit = itemBox.clip(eyePos, endPos);
                if (hit.isPresent()) {
                    Arc2000Entity newMotorcycle = new Arc2000Entity(ModEntities.ARC2000.get(), level);
                    newMotorcycle.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                    newMotorcycle.setYRot(entity.getMotorcycleYaw());
                    level.addFreshEntity(newMotorcycle);
                    entity.removeMotorcycle();
                    player.displayClientMessage(Component.literal("§a取出了摩托车"), true);
                    return InteractionResult.SUCCESS;
                }
            }

            for (int i = 0; i < 6; i++) {
                if (!entity.getItemInSlot(i).isEmpty()) {
                    Vec3 itemPos = entity.calculateTargetPosition(i);
                    AABB box = new AABB(
                            itemPos.x - 0.3, itemPos.y, itemPos.z - 0.3,
                            itemPos.x + 0.3, itemPos.y + 0.5, itemPos.z + 0.3
                    );

                    Optional<Vec3> hit = box.clip(eyePos, endPos);
                    if (hit.isPresent()) {
                        ItemStack storedStack = entity.getItemInSlot(i);
                        if (!player.getInventory().add(storedStack)) {
                            ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), storedStack.copy());
                            level.addFreshEntity(itemEntity);
                        }
                        entity.setItemInSlot(i, ItemStack.EMPTY);
                        entity.updateDisplayItems();
                        return InteractionResult.SUCCESS;
                    }
                }
            }

            for (int i = 0; i < 6; i++) {
                ItemStack storedStack = entity.getItemInSlot(i);
                if (!storedStack.isEmpty()) {
                    if (!player.getInventory().add(storedStack)) {
                        ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), storedStack.copy());
                        level.addFreshEntity(itemEntity);
                    }
                    entity.setItemInSlot(i, ItemStack.EMPTY);
                    entity.updateDisplayItems();
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ZhongmodiDitaiEntity entity)) {
            return ItemInteractionResult.FAIL;
        }

        if (player.isShiftKeyDown()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!entity.hasFreeSlot()) {
            player.displayClientMessage(Component.literal("§c没有空槽位了"), true);
            return ItemInteractionResult.FAIL;
        }

        int availableSlot = entity.getFirstAvailableSlot();
        if (availableSlot != -1) {
            ItemStack singleStack = stack.copy();
            singleStack.setCount(1);
            stack.shrink(1);
            entity.setItemInSlot(availableSlot, singleStack);
            entity.updateDisplayItems();
            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.FAIL;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ZhongmodiDitaiEntity entity) {
                if (!level.isClientSide) {
                    AABB searchBox = new AABB(pos).inflate(3);
                    List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, searchBox);

                    for (ItemEntity itemEntity : nearbyItems) {
                        CompoundTag persistentData = itemEntity.getPersistentData();
                        if (persistentData.getBoolean("IsDisplayItem") &&
                                persistentData.getInt("OwnerPosX") == pos.getX() &&
                                persistentData.getInt("OwnerPosY") == pos.getY() &&
                                persistentData.getInt("OwnerPosZ") == pos.getZ()) {
                            itemEntity.discard();
                        }
                    }

                    if (entity.hasMotorcycle()) {
                        Arc2000Entity newMotorcycle = new Arc2000Entity(ModEntities.ARC2000.get(), level);
                        newMotorcycle.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                        newMotorcycle.setYRot(entity.getMotorcycleYaw());
                        level.addFreshEntity(newMotorcycle);
                    }
                }

                for (int i = 0; i < 6; i++) {
                    ItemStack stack = entity.getItemInSlot(i);
                    if (!stack.isEmpty()) {
                        ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
                        level.addFreshEntity(itemEntity);
                    }
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    public static class ZhongmodiDitaiEntity extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private final NonNullList<ItemStack> storedItems = NonNullList.withSize(6, ItemStack.EMPTY);
        private final List<UUID> displayItemUUIDs = new ArrayList<>();
        private final List<Integer> displayItemIds = new ArrayList<>();
        private final List<ItemStack> lastDisplayedItems = new ArrayList<>();
        private boolean initialized = false;
        private boolean needRefresh = false;
        private int motorcycleSlot = -1;
        private boolean hasMotorcycle = false;
        private float motorcycleYaw = 0;
        private final Vec3[] ITEM_OFFSETS = new Vec3[] {
                new Vec3(0.58, -0.95, 0.12),
                new Vec3(0.3, -0.85, -0.2),
                new Vec3(0.3, -0.95, -0.52),
                new Vec3(-0.3, -0.85, -0.2),
                new Vec3(-0.58, -0.95, 0),
                new Vec3(-0.1, -0.85, 0.23)
        };

        public ZhongmodiDitaiEntity(BlockPos pos, BlockState state) {
            super(ModBlocks.ZHONMODI_DITAI_ENTITY.get(), pos, state);
        }

        public void setItemInSlot(int slot, ItemStack stack) {
            if (slot >= 0 && slot < 6) {
                if (slot == motorcycleSlot && hasMotorcycle()) {
                    return;
                }
                storedItems.set(slot, stack.copy());
                this.setChanged();
                if (level != null) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        }

        public ItemStack getItemInSlot(int slot) {
            if (slot >= 0 && slot < 6) {
                return storedItems.get(slot);
            }
            return ItemStack.EMPTY;
        }

        public NonNullList<ItemStack> getStoredItems() {
            return storedItems;
        }

        public void setItemOffset(int slot, double x, double y, double z) {
            if (slot >= 0 && slot < 6) {
                ITEM_OFFSETS[slot] = new Vec3(x, y, z);
                this.setChanged();
                if (level != null && !level.isClientSide) {
                    updateDisplayItems();
                }
            }
        }

        public Vec3 getItemOffset(int slot) {
            if (slot >= 0 && slot < 6) {
                return ITEM_OFFSETS[slot];
            }
            return Vec3.ZERO;
        }

        public Vec3 calculateTargetPosition(int slot) {
            double baseX = worldPosition.getX() + 0.5;
            double baseY = worldPosition.getY() + 1.0;
            double baseZ = worldPosition.getZ() + 0.5;
            Vec3 slotOffset = ITEM_OFFSETS[slot];
            return new Vec3(baseX + slotOffset.x, baseY + slotOffset.y, baseZ + slotOffset.z);
        }

        public boolean hasMotorcycle() {
            return motorcycleSlot != -1;
        }

        public int getMotorcycleSlot() {
            return motorcycleSlot;
        }

        public void setMotorcycle(int slot, float yaw) {
            if (hasMotorcycle()) {
                return;
            }
            if (!storedItems.get(slot).isEmpty()) {
                return;
            }
            this.motorcycleSlot = slot;
            this.hasMotorcycle = true;
            this.motorcycleYaw = yaw;
            this.setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateDisplayItems();
            }
        }

        public void removeMotorcycle() {
            this.motorcycleSlot = -1;
            this.hasMotorcycle = false;
            this.motorcycleYaw = 0;
            this.setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateDisplayItems();
            }
        }

        public float getMotorcycleYaw() {
            return motorcycleYaw;
        }

        public int getOccupiedSlotsCount() {
            int count = 0;
            for (ItemStack stack : storedItems) {
                if (!stack.isEmpty()) count++;
            }
            if (hasMotorcycle()) count++;
            return count;
        }

        public boolean hasFreeSlot() {
            return getOccupiedSlotsCount() < 6;
        }

        public boolean isSlotAvailable(int slot) {
            if (slot < 0 || slot >= 6) return false;
            return storedItems.get(slot).isEmpty() && motorcycleSlot != slot;
        }

        public int getFirstAvailableSlot() {
            for (int i = 0; i < 6; i++) {
                if (storedItems.get(i).isEmpty() && motorcycleSlot != i) {
                    return i;
                }
            }
            return -1;
        }

        public void handleItemInteraction(Player player, int slot) {
            if (level == null || level.isClientSide) return;
            if (player.isShiftKeyDown()) {
                ItemStack storedStack = getItemInSlot(slot);
                if (!storedStack.isEmpty()) {
                    if (!player.getInventory().add(storedStack)) {
                        ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), storedStack.copy());
                        level.addFreshEntity(itemEntity);
                    }
                    setItemInSlot(slot, ItemStack.EMPTY);
                    updateDisplayItems();
                }
            }
        }

        private void findAndFixExistingItems() {
            if (level == null || level.isClientSide) return;
            AABB searchBox = new AABB(worldPosition).inflate(3);
            List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, searchBox);
            List<UUID> foundUUIDs = new ArrayList<>();
            List<Integer> foundIds = new ArrayList<>();
            boolean foundMotorcycle = false;

            for (ItemEntity itemEntity : nearbyItems) {
                CompoundTag persistentData = itemEntity.getPersistentData();
                if (persistentData.getBoolean("IsDisplayItem") &&
                        persistentData.getInt("OwnerPosX") == worldPosition.getX() &&
                        persistentData.getInt("OwnerPosY") == worldPosition.getY() &&
                        persistentData.getInt("OwnerPosZ") == worldPosition.getZ()) {
                    int slot = persistentData.getInt("ItemSlot");
                    if (slot >= 0 && slot < 6) {
                        if (persistentData.getBoolean("IsMotorcycle")) {
                            foundMotorcycle = true;
                        }
                        Vec3 targetPos = calculateTargetPosition(slot);
                        itemEntity.setPos(targetPos.x, targetPos.y, targetPos.z);
                        itemEntity.setDeltaMovement(Vec3.ZERO);
                        foundUUIDs.add(itemEntity.getUUID());
                        foundIds.add(itemEntity.getId());
                    }
                }
            }

            if (hasMotorcycle() && !foundMotorcycle) {
                needRefresh = true;
            }

            displayItemUUIDs.clear();
            displayItemUUIDs.addAll(foundUUIDs);
            displayItemIds.clear();
            displayItemIds.addAll(foundIds);
        }

        public void updateDisplayItems() {
            if (level == null || level.isClientSide) return;
            findAndFixExistingItems();
            boolean hasChanged = needRefresh;
            needRefresh = false;

            if (lastDisplayedItems.size() != getNonEmptyItemsCount()) {
                hasChanged = true;
            } else {
                for (int i = 0; i < 6; i++) {
                    if (i == motorcycleSlot && hasMotorcycle()) continue;
                    ItemStack current = storedItems.get(i);
                    ItemStack last = i < lastDisplayedItems.size() ? lastDisplayedItems.get(i) : ItemStack.EMPTY;
                    if (!ItemStack.isSameItemSameComponents(current, last)) {
                        hasChanged = true;
                        break;
                    }
                }
            }

            if (!hasChanged && displayItemIds.size() == getOccupiedSlotsCount()) {
                return;
            }

            clearAllDisplayItems();
            lastDisplayedItems.clear();
            lastDisplayedItems.addAll(storedItems);
            createDisplayItems();
        }

        private int getNonEmptyItemsCount() {
            int count = 0;
            for (ItemStack stack : storedItems) {
                if (!stack.isEmpty()) count++;
            }
            return count;
        }

        private void createDisplayItems() {
            if (level == null || level.isClientSide) return;

            for (int i = 0; i < 6; i++) {
                if (i == motorcycleSlot && hasMotorcycle()) {
                    Vec3 targetPos = calculateTargetPosition(i);
                    ItemEntity itemEntity = new ItemEntity(level, targetPos.x, targetPos.y, targetPos.z, new ItemStack(ModItems.MOTUOCHE.get()));
                    itemEntity.setNoGravity(true);
                    itemEntity.setPickUpDelay(Integer.MAX_VALUE);
                    itemEntity.setUnlimitedLifetime();
                    itemEntity.setInvulnerable(true);
                    itemEntity.setPos(targetPos.x, targetPos.y, targetPos.z);
                    itemEntity.setDeltaMovement(Vec3.ZERO);
                    AABB box = new AABB(targetPos.x - 0.3, targetPos.y, targetPos.z - 0.3, targetPos.x + 0.3, targetPos.y + 0.5, targetPos.z + 0.3);
                    itemEntity.setBoundingBox(box);
                    CompoundTag persistentData = itemEntity.getPersistentData();
                    persistentData.putInt("OwnerPosX", worldPosition.getX());
                    persistentData.putInt("OwnerPosY", worldPosition.getY());
                    persistentData.putInt("OwnerPosZ", worldPosition.getZ());
                    persistentData.putInt("ItemSlot", i);
                    persistentData.putBoolean("IsDisplayItem", true);
                    persistentData.putBoolean("IsMotorcycle", true);
                    persistentData.putFloat("MotorcycleYaw", motorcycleYaw);
                    level.addFreshEntity(itemEntity);
                    displayItemUUIDs.add(itemEntity.getUUID());
                    displayItemIds.add(itemEntity.getId());
                    continue;
                }

                ItemStack stack = storedItems.get(i);
                if (stack.isEmpty()) continue;
                Vec3 targetPos = calculateTargetPosition(i);
                ItemEntity itemEntity = new ItemEntity(level, targetPos.x, targetPos.y, targetPos.z, stack.copy());
                itemEntity.setNoGravity(true);
                itemEntity.setPickUpDelay(Integer.MAX_VALUE);
                itemEntity.setUnlimitedLifetime();
                itemEntity.setInvulnerable(true);
                itemEntity.setPos(targetPos.x, targetPos.y, targetPos.z);
                itemEntity.setDeltaMovement(Vec3.ZERO);
                AABB box = new AABB(targetPos.x - 0.3, targetPos.y, targetPos.z - 0.3, targetPos.x + 0.3, targetPos.y + 0.5, targetPos.z + 0.3);
                itemEntity.setBoundingBox(box);
                CompoundTag persistentData = itemEntity.getPersistentData();
                persistentData.putInt("OwnerPosX", worldPosition.getX());
                persistentData.putInt("OwnerPosY", worldPosition.getY());
                persistentData.putInt("OwnerPosZ", worldPosition.getZ());
                persistentData.putInt("ItemSlot", i);
                persistentData.putBoolean("IsDisplayItem", true);
                level.addFreshEntity(itemEntity);
                displayItemUUIDs.add(itemEntity.getUUID());
                displayItemIds.add(itemEntity.getId());
            }
        }

        public void clearAllDisplayItems() {
            if (level == null || level.isClientSide) return;
            AABB searchBox = new AABB(worldPosition).inflate(3);
            List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, searchBox);
            for (ItemEntity itemEntity : nearbyItems) {
                CompoundTag persistentData = itemEntity.getPersistentData();
                if (persistentData.getBoolean("IsDisplayItem") &&
                        persistentData.getInt("OwnerPosX") == worldPosition.getX() &&
                        persistentData.getInt("OwnerPosY") == worldPosition.getY() &&
                        persistentData.getInt("OwnerPosZ") == worldPosition.getZ()) {
                    itemEntity.discard();
                }
            }
            displayItemUUIDs.clear();
            displayItemIds.clear();
            lastDisplayedItems.clear();
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, ZhongmodiDitaiEntity entity) {
            entity.tickDisplayItems();
        }

        private void tickDisplayItems() {
            if (level == null || level.isClientSide) return;
            List<UUID> validUUIDs = new ArrayList<>();
            List<Integer> validIds = new ArrayList<>();

            for (int i = 0; i < displayItemIds.size(); i++) {
                Integer id = displayItemIds.get(i);
                UUID uuid = i < displayItemUUIDs.size() ? displayItemUUIDs.get(i) : null;
                Entity entity = level.getEntity(id);
                if (entity instanceof ItemEntity itemEntity && entity.isAlive()) {
                    CompoundTag persistentData = itemEntity.getPersistentData();
                    if (persistentData.getBoolean("IsDisplayItem")) {
                        int slot = persistentData.getInt("ItemSlot");
                        Vec3 targetPos = calculateTargetPosition(slot);
                        itemEntity.setPos(targetPos.x, targetPos.y, targetPos.z);
                        itemEntity.setDeltaMovement(Vec3.ZERO);
                        validIds.add(id);
                        if (uuid != null) validUUIDs.add(uuid);
                    }
                }
            }
            displayItemIds.retainAll(validIds);
            displayItemUUIDs.retainAll(validUUIDs);
        }

        @Override
        public void setLevel(Level level) {
            super.setLevel(level);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide && !initialized) {
                initialized = true;
                findAndFixExistingItems();
                lastDisplayedItems.clear();
                lastDisplayedItems.addAll(storedItems);
                if (hasMotorcycle()) {
                    createDisplayItems();
                }
            }
        }

        @Override
        public void setRemoved() {
            clearAllDisplayItems();
            super.setRemoved();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ListTag itemsList = new ListTag();
            for (int i = 0; i < 6; i++) {
                if (!storedItems.get(i).isEmpty()) {
                    CompoundTag itemTag = new CompoundTag();
                    itemTag.putInt("Slot", i);
                    itemTag.put("Item", storedItems.get(i).save(registries));
                    itemsList.add(itemTag);
                }
            }
            tag.put("StoredItems", itemsList);

            ListTag offsetsList = new ListTag();
            for (int i = 0; i < 6; i++) {
                CompoundTag offsetTag = new CompoundTag();
                offsetTag.putDouble("X", ITEM_OFFSETS[i].x);
                offsetTag.putDouble("Y", ITEM_OFFSETS[i].y);
                offsetTag.putDouble("Z", ITEM_OFFSETS[i].z);
                offsetsList.add(offsetTag);
            }
            tag.put("ItemOffsets", offsetsList);

            tag.putInt("MotorcycleSlot", motorcycleSlot);
            tag.putBoolean("HasMotorcycle", hasMotorcycle);
            tag.putFloat("MotorcycleYaw", motorcycleYaw);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            for (int i = 0; i < 6; i++) {
                storedItems.set(i, ItemStack.EMPTY);
            }
            if (tag.contains("StoredItems", Tag.TAG_LIST)) {
                ListTag itemsList = tag.getList("StoredItems", Tag.TAG_COMPOUND);
                for (int i = 0; i < itemsList.size(); i++) {
                    CompoundTag itemTag = itemsList.getCompound(i);
                    int slot = itemTag.getInt("Slot");
                    if (slot >= 0 && slot < 6) {
                        if (itemTag.contains("Item", Tag.TAG_COMPOUND)) {
                            CompoundTag itemStackTag = itemTag.getCompound("Item");
                            ItemStack.parse(registries, itemStackTag).ifPresent(stack -> {
                                storedItems.set(slot, stack);
                            });
                        }
                    }
                }
            }

            if (tag.contains("ItemOffsets", Tag.TAG_LIST)) {
                ListTag offsetsList = tag.getList("ItemOffsets", Tag.TAG_COMPOUND);
                for (int i = 0; i < Math.min(6, offsetsList.size()); i++) {
                    CompoundTag offsetTag = offsetsList.getCompound(i);
                    double x = offsetTag.getDouble("X");
                    double y = offsetTag.getDouble("Y");
                    double z = offsetTag.getDouble("Z");
                    ITEM_OFFSETS[i] = new Vec3(x, y, z);
                }
            }

            motorcycleSlot = tag.getInt("MotorcycleSlot");
            hasMotorcycle = tag.getBoolean("HasMotorcycle");
            motorcycleYaw = tag.getFloat("MotorcycleYaw");
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}