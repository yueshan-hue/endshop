package com.example.examplemod.common.block.blockentity;

import com.example.examplemod.common.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class KuaidiFasheqiSideEntity extends BlockEntity {

    private BlockPos coreBlockPos = null;
    private String customData = "";
    private int customValue = 0;

    public KuaidiFasheqiSideEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.KUAIDI_FASHEQI_SIDE_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("CoreBlockPos")) {
            this.coreBlockPos = BlockPos.of(tag.getLong("CoreBlockPos"));
        }
        if (tag.contains("CustomData")) {
            this.customData = tag.getString("CustomData");
        }
        if (tag.contains("CustomValue")) {
            this.customValue = tag.getInt("CustomValue");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (coreBlockPos != null) {
            tag.putLong("CoreBlockPos", coreBlockPos.asLong());
        }
        if (!this.customData.isEmpty()) {
            tag.putString("CustomData", this.customData);
        }
        tag.putInt("CustomValue", this.customValue);
    }

    public BlockPos getCoreBlockPos() {
        return coreBlockPos;
    }

    public void setCoreBlockPos(BlockPos pos) {
        this.coreBlockPos = pos;
        setChanged();
    }

    public String getCustomData() {
        return customData;
    }

    public void setCustomData(String data) {
        this.customData = data;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public int getCustomValue() {
        return customValue;
    }

    public void setCustomValue(int value) {
        this.customValue = value;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }
}