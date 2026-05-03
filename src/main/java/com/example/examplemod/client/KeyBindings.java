package com.example.examplemod.client;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.entity.RecordingPostEntity;
import com.example.examplemod.network.RecordingPostKillPacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = EndfieldStoreMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class KeyBindings {

    public static final String KEY_CATEGORY = "key.category." + EndfieldStoreMod.MODID;
    public static final String KEY_RECORDING_POST = "key." + EndfieldStoreMod.MODID + ".recording_post";

    public static KeyMapping recordingPostKey = new KeyMapping(
            KEY_RECORDING_POST,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F,
            KEY_CATEGORY
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(recordingPostKey);
        EndfieldStoreMod.LOGGER.info("采录桩按键绑定注册成功！");
    }

    @EventBusSubscriber(modid = EndfieldStoreMod.MODID, value = Dist.CLIENT)
    public static class KeyInputHandler {

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Pre event) {
            Minecraft mc = Minecraft.getInstance();

            if (mc.player == null || mc.screen != null) {
                return;
            }

            if (recordingPostKey.consumeClick()) {
                EndfieldStoreMod.LOGGER.info("F键被按下！");

                Entity target = getTargetEntity(mc.player);

                if (target instanceof RecordingPostEntity recordingPost) {
                    EndfieldStoreMod.LOGGER.info("准星指向采录桩，发送网络包！");
                    // 发送网络包到服务器
                    PacketDistributor.sendToServer(new RecordingPostKillPacket(recordingPost.getId()));
                }
            }
        }

        private static Entity getTargetEntity(Player player) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
                return ((EntityHitResult) mc.hitResult).getEntity();
            }
            return null;
        }
    }
}