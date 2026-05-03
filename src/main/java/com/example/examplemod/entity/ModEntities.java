package com.example.examplemod.entity;

import com.example.examplemod.EndfieldStoreMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EndfieldStoreMod.MODID);

    // 注册 Arc2000Entity (摩托车)
    public static final Supplier<EntityType<Arc2000Entity>> ARC2000 =
            ENTITY_TYPES.register("arc2000",
                    () -> EntityType.Builder.<Arc2000Entity>of(Arc2000Entity::new, MobCategory.MISC)
                            .sized(2.5F, 1.5F)
                            .clientTrackingRange(10)
                            .build("arc2000"));

    // 注册 PickupEntity (皮卡)
    /*
    public static final Supplier<EntityType<PickupEntity>> PICKUP =
            ENTITY_TYPES.register("pickup",
                    () -> EntityType.Builder.<PickupEntity>of(PickupEntity::new, MobCategory.MISC)
                            .sized(3.0F, 2.0F)
                            .clientTrackingRange(10)
                            .build("pickup"));
                            */

    // 注册 RecordingPostEntity (采录桩)
    public static final Supplier<EntityType<RecordingPostEntity>> RECORDING_POST =
            ENTITY_TYPES.register("recording_post",
                    () -> EntityType.Builder.<RecordingPostEntity>of(RecordingPostEntity::new, MobCategory.CREATURE)
                            .sized(0.9F, 1.2F)
                            .clientTrackingRange(10)
                            .build("recording_post"));


    @EventBusSubscriber(modid = EndfieldStoreMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static class ModEvents {
        @SubscribeEvent
        public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
            // 注册摩托车的属性
            event.put(ARC2000.get(), Arc2000Entity.createAttributes().build());
            EndfieldStoreMod.LOGGER.info("Arc2000Entity 属性注册成功！");

            // 注册采录桩的属性
            event.put(RECORDING_POST.get(), RecordingPostEntity.createAttributes().build());
            EndfieldStoreMod.LOGGER.info("RecordingPostEntity 属性注册成功！");

            // 如果 PickupEntity 继承自 LivingEntity，也需要注册属性
            // event.put(PICKUP.get(), PickupEntity.createAttributes().build());
        }
    }

    // 只在客户端注册渲染器
    @EventBusSubscriber(modid = EndfieldStoreMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            // 注册摩托车的渲染器
            event.registerEntityRenderer(ARC2000.get(), Arc2000Entity.Arc2000Renderer::new);
            EndfieldStoreMod.LOGGER.info("Arc2000Entity 渲染器注册成功！");

            // 注册采录桩的渲染器
            event.registerEntityRenderer(RECORDING_POST.get(), RecordingPostEntity.RecordingPostRenderer::new);
            EndfieldStoreMod.LOGGER.info("RecordingPostEntity 渲染器注册成功！");

            // 注册皮卡的渲染器
            /*
            event.registerEntityRenderer(PICKUP.get(), PickupEntity.PickupRenderer::new);
            EndfieldStoreMod.LOGGER.info("PickupEntity 渲染器注册成功！");
             */
        }
    }
}