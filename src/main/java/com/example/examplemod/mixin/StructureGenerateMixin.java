package com.example.examplemod.mixin;

import com.example.examplemod.data.ModConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Structure.class)
public class StructureGenerateMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation TIANSHIZHU = ResourceLocation.fromNamespaceAndPath("endfieldstore", "tianshizhu");
    private static boolean hasLogged = false;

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

        registryAccess.registry(net.minecraft.core.registries.Registries.STRUCTURE).ifPresent(registry -> {
            ResourceLocation id = registry.getKey(thisStructure);

            if (id != null && id.equals(TIANSHIZHU)) {
                boolean hasCreate = ModList.get().isLoaded("create");
                boolean allowFromConfig = ModConfig.SERVER.tianshizhuGenerate.get();
                boolean allow = allowFromConfig && hasCreate;

                if (!allow) {
                    if (!hasLogged) {
                        if (allowFromConfig && !hasCreate) {
                            LOGGER.warn("[拦截] 天师柱生成失败：需要安装机械动力模组 (Create Mod)");
                        } else if (!allowFromConfig) {
                            LOGGER.info("[拦截] 天师柱生成配置已关闭");
                        }
                        hasLogged = true;
                    }
                    cir.setReturnValue(StructureStart.INVALID_START);
                }
            }
        });
    }
}