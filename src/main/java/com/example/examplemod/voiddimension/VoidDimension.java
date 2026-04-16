package com.example.examplemod.voiddimension;

import com.example.examplemod.EndfieldStoreMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class VoidDimension {
    public static final String DIMENSION_NAME = "void_world";
    public static final ResourceLocation DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, DIMENSION_NAME);

    public static void teleportToVoid(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + EndfieldStoreMod.MODID + ":" + DIMENSION_NAME + " run tp " + player.getName().getString() + " 0 100 0"
        );
    }

    public static boolean isInVoid(Level level) {
        return level != null && level.dimension().location().equals(DIMENSION_ID);
    }
}