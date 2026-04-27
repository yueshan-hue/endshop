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

    // 虚空维度
    private static final String VOID_DIMENSION_NAME = "void_world";
    private static final ResourceLocation VOID_DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, VOID_DIMENSION_NAME);
    private static final ResourceKey<Level> VOID_DIMENSION_KEY =
            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, VOID_DIMENSION_ID);
    private static final String VOID_DIMENSION_PATH = "dimensions/endfieldstore/void_world";

    // 太空维度
    private static final String SPACE_DIMENSION_NAME = "space";
    private static final ResourceLocation SPACE_DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, SPACE_DIMENSION_NAME);
    private static final ResourceKey<Level> SPACE_DIMENSION_KEY =
            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, SPACE_DIMENSION_ID);
    private static final String SPACE_DIMENSION_PATH = "dimensions/endfieldstore/space";

    // 武陵城维度
    private static final String WULING_CITY_DIMENSION_NAME = "wuling_city";
    private static final ResourceLocation WULING_CITY_DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, WULING_CITY_DIMENSION_NAME);
    private static final ResourceKey<Level> WULING_CITY_DIMENSION_KEY =
            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, WULING_CITY_DIMENSION_ID);
    private static final String WULING_CITY_DIMENSION_PATH = "dimensions/endfieldstore/wuling_city";

    // 庄方宜的工作地点维度 (新增)
    private static final String ZHUANGFANGYI_WORK_DIMENSION_NAME = "zhuangfangyi_work";
    private static final ResourceLocation ZHUANGFANGYI_WORK_DIMENSION_ID =
            ResourceLocation.fromNamespaceAndPath(EndfieldStoreMod.MODID, ZHUANGFANGYI_WORK_DIMENSION_NAME);
    private static final ResourceKey<Level> ZHUANGFANGYI_WORK_DIMENSION_KEY =
            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ZHUANGFANGYI_WORK_DIMENSION_ID);
    private static final String ZHUANGFANGYI_WORK_DIMENSION_PATH = "dimensions/endfieldstore/zhuangfangyi_work";

    private static final Set<String> copiedWorlds = new HashSet<>();

    @SubscribeEvent
    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ResourceLocation targetDim = event.getDimension().location();

        // 判断是哪个维度
        String dimensionName = null;
        String dimensionPath = null;
        ResourceKey<Level> dimensionKey = null;

        if (targetDim.equals(VOID_DIMENSION_ID)) {
            dimensionName = VOID_DIMENSION_NAME;
            dimensionPath = VOID_DIMENSION_PATH;
            dimensionKey = VOID_DIMENSION_KEY;
        } else if (targetDim.equals(SPACE_DIMENSION_ID)) {
            dimensionName = SPACE_DIMENSION_NAME;
            dimensionPath = SPACE_DIMENSION_PATH;
            dimensionKey = SPACE_DIMENSION_KEY;
        } else if (targetDim.equals(WULING_CITY_DIMENSION_ID)) {
            dimensionName = WULING_CITY_DIMENSION_NAME;
            dimensionPath = WULING_CITY_DIMENSION_PATH;
            dimensionKey = WULING_CITY_DIMENSION_KEY;
        } else if (targetDim.equals(ZHUANGFANGYI_WORK_DIMENSION_ID)) {  // 新增
            dimensionName = ZHUANGFANGYI_WORK_DIMENSION_NAME;
            dimensionPath = ZHUANGFANGYI_WORK_DIMENSION_PATH;
            dimensionKey = ZHUANGFANGYI_WORK_DIMENSION_KEY;
        } else {
            return; // 不是我们的维度，忽略
        }

        MinecraftServer server = player.server;
        String worldIdentifier = server.getWorldPath(LevelResource.ROOT).toString();

        if (copiedWorlds.contains(worldIdentifier + "_" + dimensionName)) return;

        ServerLevel targetLevel = server.getLevel(dimensionKey);
        if (targetLevel == null) return;

        Path dimensionRootPath = targetLevel.getServer().getWorldPath(LevelResource.ROOT)
                .resolve(dimensionPath);

        if (copyDimensionFiles(dimensionRootPath, dimensionName)) {
            copiedWorlds.add(worldIdentifier + "_" + dimensionName);
        }
    }

    private static boolean copyDimensionFiles(Path dimensionRootPath, String dimensionName) {
        try {
            Files.createDirectories(dimensionRootPath);

            String modId = EndfieldStoreMod.MODID;
            String sourceDir = "/data/" + modId + "/dimension/" + dimensionName + "/";

            var modResource = VoidDimensionHandler.class.getResource(sourceDir);
            if (modResource == null) {
                System.out.println("!!! 找不到资源: " + sourceDir + " !!!");
                return false;
            }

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

            System.out.println("!!! 已复制 " + dimensionName + " 维度文件 !!!");
            return true;

        } catch (Exception e) {
            System.out.println("!!! 复制 " + dimensionName + " 维度文件失败: " + e.getMessage() + " !!!");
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

    // 传送到虚空维度
    public static void teleportToVoid(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + VOID_DIMENSION_ID + " run tp " + player.getName().getString() + " 0 100 0"
        );
    }

    // 传送到太空维度
    public static void teleportToSpace(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + SPACE_DIMENSION_ID + " run tp " + player.getName().getString() + " 0 100 0"
        );
    }

    // 传送到武陵城维度
    public static void teleportToWulingCity(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + WULING_CITY_DIMENSION_ID + " run tp " + player.getName().getString() + " 0 100 0"
        );
    }

    // 传送到庄方宜的工作地点维度 (新增)
    public static void teleportToZhuangfangyiWork(ServerPlayer player) {
        if (player == null) return;
        player.server.getCommands().performPrefixedCommand(
                player.server.createCommandSourceStack(),
                "execute in " + ZHUANGFANGYI_WORK_DIMENSION_ID + " run tp " + player.getName().getString() + " 0 66 0"
        );
    }

    public static boolean isInVoid(Level level) {
        return level != null && level.dimension().location().equals(VOID_DIMENSION_ID);
    }

    public static boolean isInSpace(Level level) {
        return level != null && level.dimension().location().equals(SPACE_DIMENSION_ID);
    }

    public static boolean isInWulingCity(Level level) {
        return level != null && level.dimension().location().equals(WULING_CITY_DIMENSION_ID);
    }

    // 判断是否在庄方宜的工作地点维度 (新增)
    public static boolean isInZhuangfangyiWork(Level level) {
        return level != null && level.dimension().location().equals(ZHUANGFANGYI_WORK_DIMENSION_ID);
    }
}