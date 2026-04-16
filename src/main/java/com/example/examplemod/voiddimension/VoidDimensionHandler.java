package com.example.examplemod.voiddimension;

import com.example.examplemod.EndfieldStoreMod;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = EndfieldStoreMod.MODID)
public class VoidDimensionHandler {

    private static final String DIMENSION_NAME = "void_world";
    private static final ResourceLocation DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, DIMENSION_NAME);
    private static final ResourceKey<Level> VOID_DIMENSION_KEY =
            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, DIMENSION_ID);
    private static final String DIMENSION_PATH = "dimensions/endfieldstore/void_world";
    private static final Set<String> copiedWorlds = new HashSet<>();

    @SubscribeEvent
    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getDimension().location().equals(DIMENSION_ID)) return;

        MinecraftServer server = player.server;
        String worldIdentifier = server.getWorldPath(LevelResource.ROOT).toString();

        if (copiedWorlds.contains(worldIdentifier)) return;

        ServerLevel voidLevel = server.getLevel(VOID_DIMENSION_KEY);
        if (voidLevel == null) return;

        Path dimensionRootPath = voidLevel.getServer().getWorldPath(LevelResource.ROOT)
                .resolve(DIMENSION_PATH);

        if (copyDimensionFiles(dimensionRootPath)) {
            copiedWorlds.add(worldIdentifier);
        }
    }

    private static boolean copyDimensionFiles(Path dimensionRootPath) {
        try {
            Files.createDirectories(dimensionRootPath);

            String modId = EndfieldStoreMod.MODID;
            String sourceDir = "/data/" + modId + "/dimension/void_world/";

            var modResource = VoidDimensionHandler.class.getResource(sourceDir);
            if (modResource == null) return false;

            Path sourcePath;
            if (modResource.getProtocol().equals("jar")) {
                String jarPath = modResource.getPath().substring(5, modResource.getPath().indexOf("!"));
                try (FileSystem fs = FileSystems.newFileSystem(Paths.get(jarPath), (ClassLoader) null)) {
                    sourcePath = fs.getPath(sourceDir);
                    copyAllFiles(sourcePath, dimensionRootPath);
                }
            } else {
                sourcePath = Paths.get(modResource.toURI());
                copyAllFiles(sourcePath, dimensionRootPath);
            }

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    private static void copyAllFiles(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path relativePath = source.relativize(file);
                Path targetFile = target.resolve(relativePath.toString());
                Files.createDirectories(targetFile.getParent());
                Files.copy(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Path relativePath = source.relativize(dir);
                Path targetDir = target.resolve(relativePath.toString());
                Files.createDirectories(targetDir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public static void teleportToVoid(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + DIMENSION_ID + " run tp " + player.getName().getString() + " 0 100 0"
        );
    }

    public static boolean isInVoid(Level level) {
        return level != null && level.dimension().location().equals(DIMENSION_ID);
    }
}