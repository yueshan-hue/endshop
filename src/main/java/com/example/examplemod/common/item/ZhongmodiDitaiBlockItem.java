package com.example.examplemod.common.item;

import com.example.examplemod.EndfieldStoreMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class ZhongmodiDitaiBlockItem extends BlockItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ZhongmodiDitaiBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, state -> PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            consumer.accept(new IClientItemExtensions() {
                private Renderer renderer;

                @Override
                public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    if (renderer == null) {
                        renderer = new Renderer();
                    }
                    return renderer;
                }
            });
        } else {
            consumer.accept(new IClientItemExtensions() {});
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class Renderer extends GeoItemRenderer<ZhongmodiDitaiBlockItem> {
        public Renderer() {
            super(new GeoModel<ZhongmodiDitaiBlockItem>() {
                @Override
                public ResourceLocation getModelResource(ZhongmodiDitaiBlockItem animatable) {
                    return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "geo/block/zhonmodi_ditai.geo.json");
                }

                @Override
                public ResourceLocation getTextureResource(ZhongmodiDitaiBlockItem animatable) {
                    return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "textures/block/zhonmodi_ditai.png");
                }

                @Override
                public ResourceLocation getAnimationResource(ZhongmodiDitaiBlockItem animatable) {
                    return null;
                }
            });
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext transformType, PoseStack poseStack,
                                 MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
            poseStack.pushPose();

            if (transformType == ItemDisplayContext.GUI) {
                poseStack.scale(0.4f, 0.4f, 0.4f);
                poseStack.translate(0.8, -0.2, 0);
            } else {
                poseStack.scale(0.4f, 0.4f, 0.4f);
                poseStack.translate(0.8, 0, 0);
            }

            super.renderByItem(stack, transformType, poseStack, bufferSource, packedLight, packedOverlay);
            poseStack.popPose();
        }
    }
}