package com.example.examplemod.mixin;

import com.example.examplemod.data.ModConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Structure.class)
public class StructureGenerateMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation TIANSHIZHU = ResourceLocation.fromNamespaceAndPath("endfieldstore", "tianshizhu");

    // 注入结构生成最开始
    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void cancelTianshizhu(net.minecraft.core.RegistryAccess registryAccess,
                                  net.minecraft.world.level.chunk.ChunkGenerator chunkGenerator,
                                  net.minecraft.world.level.biome.BiomeSource biomeSource,
                                  net.minecraft.world.level.levelgen.RandomState randomState,
                                  net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager structureTemplateManager,
                                  long seed,
                                  net.minecraft.world.level.ChunkPos chunkPos,
                                  int references,
                                  net.minecraft.world.level.LevelHeightAccessor levelHeightAccessor,
                                  java.util.function.Predicate<net.minecraft.world.level.levelgen.structure.Structure> structurePredicate,
                                  CallbackInfoReturnable<StructureStart> cir) {

        Structure thisStructure = (Structure) (Object) this;

        // 从世界注册表获取结构 ID（1.21.1 唯一正确写法）
        registryAccess.registry(net.minecraft.core.registries.Registries.STRUCTURE).ifPresent(registry -> {
            ResourceLocation id = registry.getKey(thisStructure);

            if (id != null && id.equals(TIANSHIZHU)) {
                // 读取配置
                boolean allow = ModConfig.SERVER.tianshizhuGenerate.get();
                LOGGER.info("[拦截] 天师柱生成：{}", allow ? "允许" : "禁止");

                // 配置关闭 → 直接禁止生成
                if (!allow) {
                    cir.setReturnValue(StructureStart.INVALID_START);
                }
            }
        });
    }
}