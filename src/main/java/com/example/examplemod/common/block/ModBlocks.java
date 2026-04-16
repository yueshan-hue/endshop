package com.example.examplemod.common.block;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.client.renderer.KuaidiFasheqiRenderer;
import com.example.examplemod.client.renderer.ZhongmodiDitaiRenderer;
import com.example.examplemod.common.block.blockentity.KuaidiFasheqiSideEntity;
import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, EndfieldStoreMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndfieldStoreMod.MODID);

    // 注册终末地地台方块
    public static final Supplier<Block> ZHONMODI_DITAI =
            BLOCKS.register("zhonmodi_ditai",
                    () -> new ZhongmodiDitaiBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion()));

    // 快递箱 - 改为带GUI的方块
    public static final Supplier<Block> KUAIDI_XIANG =
            BLOCKS.register("kuaidi_xiang",
                    () -> new KuaidiXiangBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f)
                            .noOcclusion()));

    // 注册快递发射器核心方块
    public static final Supplier<Block> KUAIDI_FASHEQI =
            BLOCKS.register("kuaidi_fasheqi",
                    () -> new KuaidiFasheqiBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f)
                            .noOcclusion()));

    // 注册快递发射器边角方块
    public static final Supplier<Block> KUAIDI_FASHEQI_SIDE =
            BLOCKS.register("kuaidi_fasheqi_side",
                    () -> new KuaidiFasheqiSideBlock(BlockBehaviour.Properties.of()
                            .strength(3.0f)
                            .noOcclusion()
                            .isRedstoneConductor((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false)
                            .dynamicShape()
                            .isValidSpawn((state, level, pos, entityType) -> false)
                            .noLootTable()
                    ));

    // 注册快递箱方块实体
    public static final Supplier<BlockEntityType<KuaidiXiangBlockEntity>> KUAIDI_XIANG_ENTITY =
            BLOCK_ENTITIES.register("kuaidi_xiang",
                    () -> BlockEntityType.Builder.of(
                            KuaidiXiangBlockEntity::new,
                            KUAIDI_XIANG.get()
                    ).build(null));

    // 注册快递发射器边角方块实体
    public static final Supplier<BlockEntityType<KuaidiFasheqiSideEntity>> KUAIDI_FASHEQI_SIDE_ENTITY =
            BLOCK_ENTITIES.register("kuaidi_fasheqi_side",
                    () -> BlockEntityType.Builder.of(
                            KuaidiFasheqiSideEntity::new,
                            KUAIDI_FASHEQI_SIDE.get()
                    ).build(null));

    // 注册终末地地台方块实体
    public static final Supplier<BlockEntityType<ZhongmodiDitaiBlock.ZhongmodiDitaiEntity>> ZHONMODI_DITAI_ENTITY =
            BLOCK_ENTITIES.register("zhonmodi_ditai",
                    () -> BlockEntityType.Builder.of(
                            ZhongmodiDitaiBlock.ZhongmodiDitaiEntity::new,
                            ZHONMODI_DITAI.get()
                    ).build(null));

    // 注册快递发射器方块实体
    public static final Supplier<BlockEntityType<KuaidiFasheqiBlock.KuaidiFasheqiEntity>> KUAIDI_FASHEQI_ENTITY =
            BLOCK_ENTITIES.register("kuaidi_fasheqi",
                    () -> BlockEntityType.Builder.of(
                            KuaidiFasheqiBlock.KuaidiFasheqiEntity::new,
                            KUAIDI_FASHEQI.get()
                    ).build(null));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);

        if (FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            modEventBus.addListener(ModBlocks::registerRenderers);
        }
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        System.out.println("!!! 正在注册方块实体渲染器 !!!");

        if (ZHONMODI_DITAI_ENTITY.get() != null) {
            event.registerBlockEntityRenderer(
                    ZHONMODI_DITAI_ENTITY.get(),
                    ZhongmodiDitaiRenderer::new
            );
            System.out.println("!!! 终末地地台渲染器注册成功 !!!");
        }

        if (KUAIDI_FASHEQI_ENTITY.get() != null) {
            event.registerBlockEntityRenderer(
                    KUAIDI_FASHEQI_ENTITY.get(),
                    KuaidiFasheqiRenderer::new
            );
            System.out.println("!!! 快递发射器渲染器注册成功 !!!");
        }
    }
}