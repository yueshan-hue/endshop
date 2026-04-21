package com.example.examplemod.mixin;

import com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity;
import com.example.examplemod.handler.LargeStackItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@Mixin(ProtocolAnchorCoreBlockEntity.class)
public abstract class ProtocolAnchorCoreBlockEntityMixin extends BlockEntity {

    @Unique
    private LargeStackItemHandler customItemHandler;

    public ProtocolAnchorCoreBlockEntityMixin(BlockPos pos, BlockState state) {
        super(null, pos, state);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        int level = getLevelFromFile();
        int maxStackSize = 1000 + (level - 1) * 1000;
        this.customItemHandler = new LargeStackItemHandler(54, maxStackSize);
    }

    @Inject(method = "getItemStackHandler", at = @At("HEAD"), cancellable = true)
    private void onGetItemStackHandler(CallbackInfoReturnable<IItemHandler> cir) {
        if (customItemHandler != null) {
            cir.setReturnValue(customItemHandler);
        }
    }

    @Inject(method = "getItemHandler", at = @At("HEAD"), cancellable = true)
    private void onGetItemHandler(CallbackInfoReturnable<IItemHandler> cir) {
        if (customItemHandler != null) {
            cir.setReturnValue(customItemHandler);
        }
    }

    @Inject(method = "saveAdditional", at = @At("HEAD"))
    private void onSaveAdditional(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (customItemHandler != null) {
            tag.put("inventory", customItemHandler.serializeNBT(registries));
        }
    }

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void onLoadAdditional(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (customItemHandler != null && tag.contains("inventory")) {
            customItemHandler.deserializeNBT(registries, tag.getCompound("inventory"));
        }
    }

    @Unique
    private int getLevelFromFile() {
        try {
            BlockPos pos = this.getBlockPos();
            if (!(this.getLevel() instanceof ServerLevel serverLevel)) return 1;

            Path worldPath = serverLevel.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
            File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();

            if (!dataFile.exists()) return 1;

            CompoundTag root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());
            String key = pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

            if (root.contains("levels")) {
                ListTag list = root.getList("levels", 10);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag entry = list.getCompound(i);
                    if (entry.getString("pos").equals(key)) {
                        int level = entry.getInt("level");
                        return level == 0 ? 1 : level;
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return 1;
    }
}