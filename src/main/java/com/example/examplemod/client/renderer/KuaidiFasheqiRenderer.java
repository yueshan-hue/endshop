package com.example.examplemod.client.renderer;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.block.KuaidiFasheqiBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

@OnlyIn(Dist.CLIENT)
public class KuaidiFasheqiRenderer extends GeoBlockRenderer<KuaidiFasheqiBlock.KuaidiFasheqiEntity> {

    private static final float NORTH_SELF_ROTATION = 270.0f;
    private static final float NORTH_OFFSET_X = 4.0f;
    private static final float NORTH_OFFSET_Y = 0.0f;
    private static final float NORTH_OFFSET_Z = 2.0f;

    private static final float SOUTH_SELF_ROTATION = 90.0f;
    private static final float SOUTH_OFFSET_X = -4.0f;
    private static final float SOUTH_OFFSET_Y = 0.0f;
    private static final float SOUTH_OFFSET_Z = -1.0f;

    private static final float EAST_SELF_ROTATION = 180.0f;
    private static final float EAST_OFFSET_X = -1.0f;
    private static final float EAST_OFFSET_Y = 0.0f;
    private static final float EAST_OFFSET_Z = 5.0f;

    private static final float WEST_SELF_ROTATION = 0.0f;
    private static final float WEST_OFFSET_X = 2.0f;
    private static final float WEST_OFFSET_Y = 0.0f;
    private static final float WEST_OFFSET_Z = -3.0f;

    private static final float BASE_SCALE = 3.0f;

    public KuaidiFasheqiRenderer(BlockEntityRendererProvider.Context context) {
        super(new KuaidiFasheqiModel());
    }

    @Override
    public void render(KuaidiFasheqiBlock.KuaidiFasheqiEntity animatable, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {

        Direction facing = animatable.getBlockState().getValue(KuaidiFasheqiBlock.FACING);

        float selfRotation = 0.0f;
        float offsetX = 0.0f;
        float offsetY = 0.0f;
        float offsetZ = 0.0f;

        switch (facing) {
            case NORTH:
                selfRotation = NORTH_SELF_ROTATION;
                offsetX = NORTH_OFFSET_X;
                offsetY = NORTH_OFFSET_Y;
                offsetZ = NORTH_OFFSET_Z;
                break;
            case SOUTH:
                selfRotation = SOUTH_SELF_ROTATION;
                offsetX = SOUTH_OFFSET_X;
                offsetY = SOUTH_OFFSET_Y;
                offsetZ = SOUTH_OFFSET_Z;
                break;
            case EAST:
                selfRotation = EAST_SELF_ROTATION;
                offsetX = EAST_OFFSET_X;
                offsetY = EAST_OFFSET_Y;
                offsetZ = EAST_OFFSET_Z;
                break;
            case WEST:
                selfRotation = WEST_SELF_ROTATION;
                offsetX = WEST_OFFSET_X;
                offsetY = WEST_OFFSET_Y;
                offsetZ = WEST_OFFSET_Z;
                break;
        }

        poseStack.pushPose();
        poseStack.translate(3.0, 0, -1.0);

        switch (facing) {
            case SOUTH:
                poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0f));
                break;
            case EAST:
                poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90.0f));
                break;
            case WEST:
                poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90.0f));
                break;
        }

        if (selfRotation != 0.0f) {
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(selfRotation));
        }
        if (offsetX != 0.0f || offsetY != 0.0f || offsetZ != 0.0f) {
            poseStack.translate(offsetX, offsetY, offsetZ);
        }

        poseStack.scale(BASE_SCALE, BASE_SCALE, BASE_SCALE);
        super.render(animatable, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
        poseStack.popPose();
    }

    @OnlyIn(Dist.CLIENT)
    public static class KuaidiFasheqiModel extends GeoModel<KuaidiFasheqiBlock.KuaidiFasheqiEntity> {

        // 两个不同的模型
        private static final ResourceLocation MODEL_NORMAL = ResourceLocation.fromNamespaceAndPath(
                EndfieldStoreMod.MODID, "geo/block/kuaidifasheqi_1.geo.json");
        private static final ResourceLocation MODEL_WITH_BATTERY = ResourceLocation.fromNamespaceAndPath(
                EndfieldStoreMod.MODID, "geo/block/kuaidifasheqi_2.geo.json");

        // 未连接用 kuaidifasheqi1，已连接用 kuaidifasheqi2
        private static final ResourceLocation TEXTURE_DISCONNECTED = ResourceLocation.fromNamespaceAndPath(
                EndfieldStoreMod.MODID, "textures/block/kuaidifasheqi1.png");
        private static final ResourceLocation TEXTURE_CONNECTED = ResourceLocation.fromNamespaceAndPath(
                EndfieldStoreMod.MODID, "textures/block/kuaidifasheqi2.png");

        private static final ResourceLocation ANIMATION = null;

        @Override
        public ResourceLocation getModelResource(KuaidiFasheqiBlock.KuaidiFasheqiEntity animatable) {
            // 如果有电池，使用电池模型
            boolean hasBattery = animatable.getBlockState().getValue(KuaidiFasheqiBlock.HAS_BATTERY);
            return hasBattery ? MODEL_WITH_BATTERY : MODEL_NORMAL;
        }

        @Override
        public ResourceLocation getTextureResource(KuaidiFasheqiBlock.KuaidiFasheqiEntity animatable) {
            // 只要有电池就用已连接的材质（kuaidifasheqi2.png）
            boolean hasBattery = animatable.getBlockState().getValue(KuaidiFasheqiBlock.HAS_BATTERY);
            boolean connected = animatable.getBlockState().getValue(KuaidiFasheqiBlock.CONNECTED);

            // 有电池或者已连接供电，都用已连接的材质
            if (hasBattery || connected) {
                return TEXTURE_CONNECTED;
            } else {
                return TEXTURE_DISCONNECTED;
            }
        }

        @Override
        public ResourceLocation getAnimationResource(KuaidiFasheqiBlock.KuaidiFasheqiEntity animatable) {
            return ANIMATION;
        }
    }
}