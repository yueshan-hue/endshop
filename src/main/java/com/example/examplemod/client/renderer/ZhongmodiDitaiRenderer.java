package com.example.examplemod.client.renderer;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.block.ZhongmodiDitaiBlock;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

@OnlyIn(Dist.CLIENT)
public class ZhongmodiDitaiRenderer extends GeoBlockRenderer<ZhongmodiDitaiBlock.ZhongmodiDitaiEntity> {

    public ZhongmodiDitaiRenderer(BlockEntityRendererProvider.Context context) {
        super(new ZhongmodiDitaiModel());
    }

    @OnlyIn(Dist.CLIENT)
    public static class ZhongmodiDitaiModel extends GeoModel<ZhongmodiDitaiBlock.ZhongmodiDitaiEntity> {
        @Override
        public ResourceLocation getModelResource(ZhongmodiDitaiBlock.ZhongmodiDitaiEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "geo/block/zhonmodi_ditai.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(ZhongmodiDitaiBlock.ZhongmodiDitaiEntity animatable) {
            return ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, "textures/block/zhonmodi_ditai.png");
        }

        @Override
        public ResourceLocation getAnimationResource(ZhongmodiDitaiBlock.ZhongmodiDitaiEntity animatable) {
            return null;
        }
    }
}