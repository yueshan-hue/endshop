package com.example.examplemod.common.block;

import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import com.example.examplemod.gui.KuaiDiXiangMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class KuaidiXiangBlock extends BaseEntityBlock {

    public static final MapCodec<KuaidiXiangBlock> CODEC = simpleCodec(KuaidiXiangBlock::new);

    public KuaidiXiangBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KuaidiXiangBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof KuaidiXiangBlockEntity entity) {
                if (entity.getPlayerId() != null && !entity.getPlayerId().equals(player.getUUID())) {
                    player.sendSystemMessage(Component.literal("§c这个快递箱不属于你！"));
                    return InteractionResult.FAIL;
                }

                // 修改这里：只传入 playerInventory 和 blockEntity，不再传入 Container
                ((ServerPlayer) player).openMenu(
                        new SimpleMenuProvider(
                                (id, inv, p) -> new KuaiDiXiangMenu(id, inv, entity),
                                Component.literal("快递箱")
                        ),
                        buf -> buf.writeBlockPos(pos)
                );
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null;
    }
}