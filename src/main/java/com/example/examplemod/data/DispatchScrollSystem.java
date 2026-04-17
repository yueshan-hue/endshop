package com.example.examplemod.data;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DispatchScrollSystem {

    private static DispatchScrollSystem instance;
    private final Map<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();
    private Path savePath;
    private boolean dirty = false;

    private static final Map<UUID, Long> guiOpenTimes = new ConcurrentHashMap<>();
    private static final long GUI_CACHE_CLEANUP_DELAY_MS = 600000;
    private static final java.util.concurrent.ScheduledExecutorService guiCleanupScheduler =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor();

    static {
        guiCleanupScheduler.scheduleAtFixedRate(() -> {
            long currentTime = System.currentTimeMillis();
            java.util.List<UUID> toRemove = new java.util.ArrayList<>();
            for (Map.Entry<UUID, Long> entry : guiOpenTimes.entrySet()) {
                if (currentTime - entry.getValue() > GUI_CACHE_CLEANUP_DELAY_MS) {
                    toRemove.add(entry.getKey());
                }
            }
            for (UUID playerId : toRemove) {
                guiOpenTimes.remove(playerId);
            }
        }, 30, 30, java.util.concurrent.TimeUnit.SECONDS);
    }

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            guiCleanupScheduler.shutdown();
            try {
                if (!guiCleanupScheduler.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
                    guiCleanupScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                guiCleanupScheduler.shutdownNow();
            }
        }));
    }

    public static DispatchScrollSystem getInstance() {
        if (instance == null) {
            instance = new DispatchScrollSystem();
        }
        return instance;
    }

    private DispatchScrollSystem() {}

    public static void recordGuiOpen(UUID playerId) {
        if (playerId != null) {
            guiOpenTimes.put(playerId, System.currentTimeMillis());
        }
    }

    public static void recordGuiClose(UUID playerId) {
        if (playerId != null) {
            guiOpenTimes.put(playerId, System.currentTimeMillis());
        }
    }

    private void initSavePath(Level level) {
        if (savePath == null && level.getServer() != null) {
            savePath = level.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve("dispatch_scrolls.dat");
        }
    }

    public long getWuling(Player player) {
        if (player == null) return 0;
        return playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData()).wuling;
    }

    public void addWuling(Player player, long amount) {
        if (player == null || amount <= 0) return;
        PlayerData data = playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData());
        data.wuling += amount;
        dirty = true;
        if (!player.level().isClientSide()) {
            saveData(player.level());
        }
    }

    public boolean removeWuling(Player player, long amount) {
        if (player == null || amount <= 0) return false;
        PlayerData data = playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData());
        long toRemove = Math.min(data.wuling, amount);
        if (toRemove > 0) {
            data.wuling -= toRemove;
            dirty = true;
            if (!player.level().isClientSide()) {
                saveData(player.level());
            }
            return true;
        }
        return false;
    }

    public long getSihao(Player player) {
        if (player == null) return 0;
        return playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData()).sihao;
    }

    public void addSihao(Player player, long amount) {
        if (player == null || amount <= 0) return;
        PlayerData data = playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData());
        data.sihao += amount;
        dirty = true;
        if (!player.level().isClientSide()) {
            saveData(player.level());
        }
    }

    public boolean removeSihao(Player player, long amount) {
        if (player == null || amount <= 0) return false;
        PlayerData data = playerDataMap.computeIfAbsent(player.getUUID(), k -> new PlayerData());
        long toRemove = Math.min(data.sihao, amount);
        if (toRemove > 0) {
            data.sihao -= toRemove;
            dirty = true;
            if (!player.level().isClientSide()) {
                saveData(player.level());
            }
            return true;
        }
        return false;
    }

    public long getWulingByUUID(UUID playerId) {
        PlayerData data = playerDataMap.get(playerId);
        return data != null ? data.wuling : 0;
    }

    public long getSihaoByUUID(UUID playerId) {
        PlayerData data = playerDataMap.get(playerId);
        return data != null ? data.sihao : 0;
    }

    private void saveData(Level level) {
        if (level.isClientSide() || !dirty) return;

        try {
            initSavePath(level);
            if (savePath == null) return;

            CompoundTag rootTag = new CompoundTag();
            CompoundTag playersTag = new CompoundTag();

            for (Map.Entry<UUID, PlayerData> entry : playerDataMap.entrySet()) {
                CompoundTag playerTag = new CompoundTag();
                playerTag.putLong("wuling", entry.getValue().wuling);
                playerTag.putLong("sihao", entry.getValue().sihao);
                playersTag.put(entry.getKey().toString(), playerTag);
            }

            rootTag.put("players", playersTag);

            Files.createDirectories(savePath.getParent());

            File file = savePath.toFile();
            File tempFile = new File(file.getAbsolutePath() + ".tmp");

            try (DataOutputStream outputStream = new DataOutputStream(new FileOutputStream(tempFile))) {
                net.minecraft.nbt.NbtIo.write(rootTag, outputStream);
            }

            if (file.exists()) {
                file.delete();
            }
            tempFile.renameTo(file);

            dirty = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadData(Level level) {
        if (level.isClientSide()) return;

        try {
            initSavePath(level);
            if (savePath == null) return;

            File file = savePath.toFile();
            if (!file.exists()) return;

            CompoundTag rootTag;
            try (DataInputStream inputStream = new DataInputStream(new FileInputStream(file))) {
                rootTag = net.minecraft.nbt.NbtIo.read(inputStream);
            }

            playerDataMap.clear();

            if (rootTag.contains("players")) {
                CompoundTag playersTag = rootTag.getCompound("players");
                for (String key : playersTag.getAllKeys()) {
                    try {
                        UUID playerId = UUID.fromString(key);
                        CompoundTag playerTag = playersTag.getCompound(key);
                        PlayerData data = new PlayerData();
                        data.wuling = playerTag.getLong("wuling");
                        data.sihao = playerTag.getLong("sihao");
                        playerDataMap.put(playerId, data);
                    } catch (IllegalArgumentException e) {
                    }
                }
            }

            dirty = false;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void loadPlayerData(ServerPlayer player) {
        if (player.level().isClientSide()) return;

        if (playerDataMap.isEmpty()) {
            loadData(player.level());
        }

        getWuling(player);
        getSihao(player);

        if (!playerDataMap.isEmpty()) {
            dirty = true;
            saveData(player.level());
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            loadPlayerData(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (!player.level().isClientSide() && dirty) {
                saveData(player.level());
            }
            guiOpenTimes.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onWorldTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (!level.isClientSide() && level.getGameTime() % 200 == 0 && dirty) {
            saveData(level);
        }
    }

    @SubscribeEvent
    public void onWorldSave(net.neoforged.neoforge.event.level.LevelEvent.Save event) {
        if (!event.getLevel().isClientSide() && dirty) {
            saveData((Level) event.getLevel());
        }
    }

    private static class PlayerData {
        private long wuling = 0;
        private long sihao = 0;
    }
}