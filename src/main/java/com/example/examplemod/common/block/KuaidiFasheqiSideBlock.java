package com.example.examplemod.common.block;

import com.example.examplemod.common.block.blockentity.KuaidiFasheqiSideEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class KuaidiFasheqiSideBlock extends BaseEntityBlock {
    public static final MapCodec<KuaidiFasheqiSideBlock> CODEC = simpleCodec(KuaidiFasheqiSideBlock::new);

    private static final VoxelShape SHAPE = Shapes.block();

    public KuaidiFasheqiSideBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(ModBlocks.KUAIDI_FASHEQI.get());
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
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    public boolean isValidSpawn(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> entityType) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KuaidiFasheqiSideEntity(pos, state);
    }

    // ==================== 修改：右键边角方块时模拟右键核心方块 ====================
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // 获取方块实体
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof KuaidiFasheqiSideEntity sideEntity) {
            BlockPos corePos = sideEntity.getCoreBlockPos();

            if (corePos != null) {
                // 检查核心方块是否还在
                BlockState coreState = level.getBlockState(corePos);
                if (coreState.is(ModBlocks.KUAIDI_FASHEQI.get())) {

                    // 创建一个指向核心方块的虚拟点击结果
                    BlockHitResult coreHitResult = new BlockHitResult(
                            hitResult.getLocation(),
                            hitResult.getDirection(),
                            corePos,
                            hitResult.isInside()
                    );

                    // 直接获取核心方块并调用它的 useWithoutItem
                    Block coreBlock = coreState.getBlock();
                    if (coreBlock instanceof KuaidiFasheqiBlock) {
                        return ((KuaidiFasheqiBlock) coreBlock).useWithoutItem(coreState, level, corePos, player, coreHitResult);
                    }
                }
            }
        }

        return InteractionResult.PASS;
    }

    // 当边角方块被破坏时
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()) {
            // 获取方块实体
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof KuaidiFasheqiSideEntity sideEntity) {
                BlockPos corePos = sideEntity.getCoreBlockPos();
                if (corePos != null) {
                    // 检查核心方块是否还在
                    BlockState coreState = level.getBlockState(corePos);
                    if (coreState.is(ModBlocks.KUAIDI_FASHEQI.get())) {
                        // 破坏核心方块
                        level.destroyBlock(corePos, true);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}