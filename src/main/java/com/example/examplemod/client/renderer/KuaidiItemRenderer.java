package com.example.examplemod.client.renderer;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = EndfieldStoreMod.MODID, value = Dist.CLIENT)
public class KuaidiItemRenderer {

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();

        boolean hasKuaidi = player.getInventory().items.stream()
                .anyMatch(s -> s.getItem() == ModItems.KUAIDI.get());

        if (!hasKuaidi) return;

        ItemStack stack = player.getInventory().items.stream()
                .filter(s -> s.getItem() == ModItems.KUAIDI.get())
                .findFirst().orElse(ItemStack.EMPTY);

        if (stack.isEmpty()) return;

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource bufferSource = event.getMultiBufferSource();

        poseStack.pushPose();

        poseStack.translate(0, player.getEyeHeight() - 0.5, 0);

        poseStack.mulPose(Axis.YP.rotationDegrees(-player.getYRot()));

        poseStack.translate(-0.06, -0.2, -6.5 / 16.0);
        poseStack.scale(2.0f, 2.0f, 2.0f);

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        itemRenderer.renderStatic(
                stack,
                ItemDisplayContext.FIXED,
                0xF000F0,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                player.level(),
                0
        );

        poseStack.popPose();
    }
}