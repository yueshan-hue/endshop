package com.example.examplemod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

@EventBusSubscriber(modid = "endfieldstore", bus = EventBusSubscriber.Bus.GAME)
public class WorldDataInitializer {

    private static final String PRICES_FILE_NAME = "sihaoitem_prices.dat";
    private static final String PURCHASES_FILE_NAME = "sihaoitem_purchases.dat";
    private static final String DATA_SUBFOLDER = "data";

    private static final int PLAYER_CACHE_MAX_SIZE = 500;
    private static final long PLAYER_CACHE_EXPIRE_TIME_MS = 300000;
    private static final long PRICE_CACHE_EXPIRE_TIME_MS = 60000;
    private static final long DELAYED_WRITE_MS = 3000;
    private static final long GUI_CACHE_CLEANUP_DELAY_MS = 600000;

    private static Map<String, Integer> itemPrices = new ConcurrentHashMap<>();
    private static Map<String, int[]> itemLimitRules = new ConcurrentHashMap<>();

    private static Map<UUID, Map<String, Integer>> playerItemPurchases = new ConcurrentHashMap<>();
    private static Map<UUID, Map<String, Long>> playerPurchaseTimestamps = new ConcurrentHashMap<>();
    private static Map<UUID, Map<String, Integer>> playerItemStocks = new ConcurrentHashMap<>();
    private static Map<UUID, Map<String, Integer>> playerItemMaxStocks = new ConcurrentHashMap<>();
    private static Map<UUID, Integer> playerFlexibleLimits = new ConcurrentHashMap<>();
    private static Map<UUID, Map<String, Double>> playerItemMultipliers = new ConcurrentHashMap<>();
    private static Map<String, Integer> defaultItemStocks = new ConcurrentHashMap<>();

    private static boolean isStockShared = false;
    private static int lastResetDay = 0;
    private static final int DEFAULT_FLEXIBLE_LIMIT = 320;
    private static final Random RANDOM = new Random();
    private static final Set<String> ITEMS_WITH_MULTIPLIER = new HashSet<>();

    static {
        ITEMS_WITH_MULTIPLIER.add("bjljmhz");
        ITEMS_WITH_MULTIPLIER.add("yhktkhz");
        ITEMS_WITH_MULTIPLIER.add("jjzkghz");
        ITEMS_WITH_MULTIPLIER.add("sskpzhz");
        ITEMS_WITH_MULTIPLIER.add("yshymhz");
        ITEMS_WITH_MULTIPLIER.add("tjpkfyz");
        ITEMS_WITH_MULTIPLIER.add("gdsprhz");
        ITEMS_WITH_MULTIPLIER.add("tssxthz");
        ITEMS_WITH_MULTIPLIER.add("hskzhz");
        ITEMS_WITH_MULTIPLIER.add("xksdhz");
        ITEMS_WITH_MULTIPLIER.add("mdcjhz");
        ITEMS_WITH_MULTIPLIER.add("xtjkhz");
    }

    private static Path pricesPath;
    private static Path purchasesPath;
    private static MinecraftServer serverInstance;
    private static int tickCounter = 0;
    private static final int CHECK_INTERVAL = 100;

    public static final int REFRESH_DAILY = 0;
    public static final int REFRESH_WEEKLY = 1;
    public static final int REFRESH_BIWEEKLY = 2;
    public static final int REFRESH_THREE_DAYS = 3;
    public static final int REFRESH_ONCE = 4;

    public static final long TICKS_PER_DAY = 24000;
    public static final long TICKS_PER_WEEK = 7 * TICKS_PER_DAY;
    public static final long TICKS_PER_TWO_DAYS = 2 * TICKS_PER_DAY;
    public static final long TICKS_PER_THREE_DAYS = 3 * TICKS_PER_DAY;

    private static class PlayerDataCache {
        UUID playerId;
        Map<String, Integer> purchases;
        Map<String, Long> timestamps;
        Map<String, Integer> stocks;
        Map<String, Integer> maxStocks;
        Map<String, Double> multipliers;
        Integer flexibleLimit;
        long lastAccessTime;
        boolean dirty;

        PlayerDataCache(UUID playerId) {
            this.playerId = playerId;
            this.purchases = new ConcurrentHashMap<>();
            this.timestamps = new ConcurrentHashMap<>();
            this.stocks = new ConcurrentHashMap<>();
            this.maxStocks = new ConcurrentHashMap<>();
            this.multipliers = new ConcurrentHashMap<>();
            this.flexibleLimit = null;
            this.lastAccessTime = System.currentTimeMillis();
            this.dirty = false;
        }

        boolean isExpired() {
            return System.currentTimeMillis() - lastAccessTime > PLAYER_CACHE_EXPIRE_TIME_MS;
        }

        void updateAccessTime() {
            this.lastAccessTime = System.currentTimeMillis();
        }

        void markDirty() {
            this.dirty = true;
            if (getCacheManager() != null) {
                getCacheManager().scheduleDelayedWrite(this.playerId);
            }
        }

        boolean hasMultipliers() {
            return !multipliers.isEmpty();
        }

        void initializeMultipliers() {
            for (String itemId : ITEMS_WITH_MULTIPLIER) {
                if (!multipliers.containsKey(itemId)) {
                    multipliers.put(itemId, generateRandomMultiplier());
                }
            }
            markDirty();
        }
    }

    private static class PriceCacheEntry {
        int price;
        long expireTime;

        PriceCacheEntry(int price) {
            this.price = price;
            this.expireTime = System.currentTimeMillis() + PRICE_CACHE_EXPIRE_TIME_MS;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expireTime;
        }
    }

    private static class RuleCacheEntry {
        int[] rule;
        long expireTime;

        RuleCacheEntry(int[] rule) {
            this.rule = rule;
            this.expireTime = System.currentTimeMillis() + PRICE_CACHE_EXPIRE_TIME_MS;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expireTime;
        }
    }

    private static class CacheManager {
        private final Map<UUID, PlayerDataCache> playerCache = new ConcurrentHashMap<>();
        private final LinkedHashMap<UUID, PlayerDataCache> lruCache = new LinkedHashMap<UUID, PlayerDataCache>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, PlayerDataCache> eldest) {
                if (size() > PLAYER_CACHE_MAX_SIZE) {
                    if (eldest.getValue().dirty) {
                        writePlayerDataToDisk(eldest.getValue());
                    }
                    return true;
                }
                return false;
            }
        };

        private final Map<String, PriceCacheEntry> priceCache = new ConcurrentHashMap<>();
        private final Map<String, RuleCacheEntry> ruleCache = new ConcurrentHashMap<>();
        private final Map<String, Integer> defaultStockCache = new ConcurrentHashMap<>();
        private long defaultStockCacheTime = 0;
        private static final long DEFAULT_STOCK_CACHE_TIME = 60000;

        private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        private final Map<UUID, ScheduledFuture<?>> pendingWrites = new ConcurrentHashMap<>();

        private final AtomicLong playerCacheHits = new AtomicLong(0);
        private final AtomicLong playerCacheMisses = new AtomicLong(0);
        private final AtomicLong priceCacheHits = new AtomicLong(0);
        private final AtomicLong priceCacheMisses = new AtomicLong(0);

        synchronized PlayerDataCache getPlayerCache(UUID playerId) {
            PlayerDataCache cache = lruCache.get(playerId);
            if (cache != null) {
                if (cache.isExpired()) {
                    lruCache.remove(playerId);
                    playerCache.remove(playerId);
                    playerCacheMisses.incrementAndGet();
                    return loadPlayerDataToCache(playerId);
                }
                cache.updateAccessTime();
                playerCacheHits.incrementAndGet();
                return cache;
            }

            cache = playerCache.get(playerId);
            if (cache != null) {
                if (cache.isExpired()) {
                    playerCache.remove(playerId);
                    playerCacheMisses.incrementAndGet();
                    return loadPlayerDataToCache(playerId);
                }
                cache.updateAccessTime();
                lruCache.put(playerId, cache);
                playerCacheHits.incrementAndGet();
                return cache;
            }

            playerCacheMisses.incrementAndGet();
            return loadPlayerDataToCache(playerId);
        }

        private PlayerDataCache loadPlayerDataToCache(UUID playerId) {
            PlayerDataCache cache = new PlayerDataCache(playerId);

            cache.purchases.putAll(playerItemPurchases.getOrDefault(playerId, new ConcurrentHashMap<>()));
            cache.timestamps.putAll(playerPurchaseTimestamps.getOrDefault(playerId, new ConcurrentHashMap<>()));
            cache.stocks.putAll(playerItemStocks.getOrDefault(playerId, new ConcurrentHashMap<>()));
            cache.maxStocks.putAll(playerItemMaxStocks.getOrDefault(playerId, new ConcurrentHashMap<>()));
            cache.multipliers.putAll(playerItemMultipliers.getOrDefault(playerId, new ConcurrentHashMap<>()));
            cache.flexibleLimit = playerFlexibleLimits.get(playerId);
            cache.dirty = false;

            if (!cache.hasMultipliers()) {
                cache.initializeMultipliers();
            }

            playerCache.put(playerId, cache);
            lruCache.put(playerId, cache);
            return cache;
        }

        void markPlayerDirty(UUID playerId) {
            PlayerDataCache cache = playerCache.get(playerId);
            if (cache != null) {
                cache.markDirty();
            } else {
                getPlayerCache(playerId).markDirty();
            }
        }

        void scheduleDelayedWrite(UUID playerId) {
            ScheduledFuture<?> existing = pendingWrites.get(playerId);
            if (existing != null) {
                existing.cancel(false);
            }

            ScheduledFuture<?> future = scheduler.schedule(() -> {
                writePlayerDataIfDirty(playerId);
                pendingWrites.remove(playerId);
            }, DELAYED_WRITE_MS, TimeUnit.MILLISECONDS);

            pendingWrites.put(playerId, future);
        }

        private void writePlayerDataIfDirty(UUID playerId) {
            PlayerDataCache cache = playerCache.get(playerId);
            if (cache != null && cache.dirty) {
                writePlayerDataToDisk(cache);
            }
        }

        private void writePlayerDataToDisk(PlayerDataCache cache) {
            if (cache == null) return;

            if (!cache.purchases.isEmpty()) {
                playerItemPurchases.put(cache.playerId, new ConcurrentHashMap<>(cache.purchases));
            } else {
                playerItemPurchases.remove(cache.playerId);
            }

            if (!cache.timestamps.isEmpty()) {
                playerPurchaseTimestamps.put(cache.playerId, new ConcurrentHashMap<>(cache.timestamps));
            } else {
                playerPurchaseTimestamps.remove(cache.playerId);
            }

            if (!cache.stocks.isEmpty()) {
                playerItemStocks.put(cache.playerId, new ConcurrentHashMap<>(cache.stocks));
            } else {
                playerItemStocks.remove(cache.playerId);
            }

            if (!cache.maxStocks.isEmpty()) {
                playerItemMaxStocks.put(cache.playerId, new ConcurrentHashMap<>(cache.maxStocks));
            } else {
                playerItemMaxStocks.remove(cache.playerId);
            }

            if (!cache.multipliers.isEmpty()) {
                playerItemMultipliers.put(cache.playerId, new ConcurrentHashMap<>(cache.multipliers));
            } else {
                playerItemMultipliers.remove(cache.playerId);
            }

            if (cache.flexibleLimit != null) {
                playerFlexibleLimits.put(cache.playerId, cache.flexibleLimit);
            } else {
                playerFlexibleLimits.remove(cache.playerId);
            }

            cache.dirty = false;
        }

        int getPrice(String itemId) {
            PriceCacheEntry entry = priceCache.get(itemId);
            if (entry != null && !entry.isExpired()) {
                priceCacheHits.incrementAndGet();
                return entry.price;
            }

            priceCacheMisses.incrementAndGet();
            int price = itemPrices.getOrDefault(itemId, 1200);
            priceCache.put(itemId, new PriceCacheEntry(price));
            return price;
        }

        void updatePrice(String itemId, int price) {
            priceCache.put(itemId, new PriceCacheEntry(price));
            itemPrices.put(itemId, price);
        }

        int[] getRule(String itemId) {
            RuleCacheEntry entry = ruleCache.get(itemId);
            if (entry != null && !entry.isExpired()) {
                return entry.rule;
            }

            int[] rule = itemLimitRules.get(itemId);
            if (rule != null) {
                ruleCache.put(itemId, new RuleCacheEntry(rule.clone()));
            }
            return rule;
        }

        void updateRule(String itemId, int[] rule) {
            if (rule != null) {
                ruleCache.put(itemId, new RuleCacheEntry(rule.clone()));
                itemLimitRules.put(itemId, rule);
            }
        }

        int getDefaultStock(String itemId) {
            long now = System.currentTimeMillis();
            if (now - defaultStockCacheTime < DEFAULT_STOCK_CACHE_TIME) {
                return defaultStockCache.getOrDefault(itemId, -1);
            }

            defaultStockCache.clear();
            defaultStockCache.putAll(defaultItemStocks);
            defaultStockCacheTime = now;
            return defaultStockCache.getOrDefault(itemId, -1);
        }

        void updateDefaultStock(String itemId, int stock) {
            defaultStockCache.put(itemId, stock);
            defaultItemStocks.put(itemId, stock);
            defaultStockCacheTime = System.currentTimeMillis();
        }

        void flushAll() {
            for (PlayerDataCache cache : playerCache.values()) {
                if (cache.dirty) {
                    writePlayerDataToDisk(cache);
                }
            }

            for (ScheduledFuture<?> future : pendingWrites.values()) {
                future.cancel(false);
            }
            pendingWrites.clear();
        }

        String getCacheStats() {
            long playerTotal = playerCacheHits.get() + playerCacheMisses.get();
            double playerHitRate = playerTotal > 0 ? playerCacheHits.get() * 100.0 / playerTotal : 0;
            long priceTotal = priceCacheHits.get() + priceCacheMisses.get();
            double priceHitRate = priceTotal > 0 ? priceCacheHits.get() * 100.0 / priceTotal : 0;

            return String.format(Locale.US, "玩家缓存 - 命中: %d, 未命中: %d, 命中率: %.2f%%; 价格缓存 - 命中: %d, 未命中: %d, 命中率: %.2f%%",
                    playerCacheHits.get(), playerCacheMisses.get(), playerHitRate,
                    priceCacheHits.get(), priceCacheMisses.get(), priceHitRate);
        }

        void clearAllCache() {
            flushAll();
            playerCache.clear();
            lruCache.clear();
            priceCache.clear();
            ruleCache.clear();
            defaultStockCache.clear();
            defaultStockCacheTime = 0;

            playerCacheHits.set(0);
            playerCacheMisses.set(0);
            priceCacheHits.set(0);
            priceCacheMisses.set(0);
        }

        void clearPlayerCache(UUID playerId) {
            PlayerDataCache cache = playerCache.get(playerId);
            if (cache != null && cache.dirty) {
                writePlayerDataToDisk(cache);
            }
            playerCache.remove(playerId);
            lruCache.remove(playerId);
        }

        void clearPriceCache() {
            priceCache.clear();
        }

        void clearRuleCache() {
            ruleCache.clear();
        }

        void shutdown() {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
        }
    }

    private static CacheManager cacheManager = new CacheManager();

    private static CacheManager getCacheManager() {
        return cacheManager;
    }

    private static final Map<UUID, Long> guiOpenTimes = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService guiCleanupScheduler = Executors.newSingleThreadScheduledExecutor();

    static {
        guiCleanupScheduler.scheduleAtFixedRate(() -> {
            long currentTime = System.currentTimeMillis();
            List<UUID> toRemove = new ArrayList<>();
            for (Map.Entry<UUID, Long> entry : guiOpenTimes.entrySet()) {
                if (currentTime - entry.getValue() > GUI_CACHE_CLEANUP_DELAY_MS) {
                    toRemove.add(entry.getKey());
                }
            }
            for (UUID playerId : toRemove) {
                guiOpenTimes.remove(playerId);
                if (cacheManager != null) {
                    cacheManager.clearPlayerCache(playerId);
                }
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (cacheManager != null) {
                cacheManager.flushAll();
                cacheManager.shutdown();
            }
            guiCleanupScheduler.shutdown();
        }));
    }

    public static void recordGuiOpen(UUID playerId) {
        if (playerId != null) {
            guiOpenTimes.put(playerId, System.currentTimeMillis());
            getPlayerStocks(playerId);
        }
    }

    public static void recordGuiClose(UUID playerId) {
        if (playerId != null) {
            guiOpenTimes.put(playerId, System.currentTimeMillis());
        }
    }

    public static void forceClearPlayerCache(UUID playerId) {
        if (playerId != null && cacheManager != null) {
            cacheManager.clearPlayerCache(playerId);
            guiOpenTimes.remove(playerId);
        }
    }

    public static String getCacheStats() {
        return cacheManager.getCacheStats();
    }

    public static void clearAllCache() {
        cacheManager.clearAllCache();
    }

    public static void clearPlayerCache(UUID playerId) {
        cacheManager.clearPlayerCache(playerId);
    }

    public static void clearPriceCache() {
        cacheManager.clearPriceCache();
    }

    public static void clearRuleCache() {
        cacheManager.clearRuleCache();
    }

    public static void flushAllCache() {
        cacheManager.flushAll();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            UUID playerId = player.getUUID();
            getPlayerStocks(playerId);
            ensurePlayerMultipliers(playerId);
        }
    }

    private static void ensurePlayerMultipliers(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        if (cache != null && !cache.hasMultipliers()) {
            cache.initializeMultipliers();
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        serverInstance = server;
        initializeConfig(server);
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (!event.getLevel().isClientSide()) {
            MinecraftServer server = event.getLevel().getServer();
            if (server != null) {
                serverInstance = server;
                initializeConfig(server);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;
        if (tickCounter >= CHECK_INTERVAL) {
            tickCounter = 0;
            checkDayChange();
        }
    }

    private static void checkDayChange() {
        if (serverInstance == null) return;

        try {
            int currentDay = (int) (serverInstance.overworld().getDayTime() / 24000);

            if (currentDay > lastResetDay) {
                checkAndRefreshPurchases(currentDay);
                updateAllMultipliers();
                lastResetDay = currentDay;

                if (purchasesPath != null) {
                    try {
                        savePurchaseConfig(purchasesPath.toFile());
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void checkAndRefreshPurchases(int currentDay) {
        for (UUID playerId : playerItemPurchases.keySet()) {
            PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
            if (cache == null) continue;

            Map<String, Integer> newPurchases = new ConcurrentHashMap<>();
            Map<String, Long> newTimestamps = new ConcurrentHashMap<>();

            for (Map.Entry<String, Integer> entry : cache.purchases.entrySet()) {
                String itemId = entry.getKey();
                int purchased = entry.getValue();

                int[] rule = cacheManager.getRule(itemId);
                if (rule == null) {
                    newPurchases.put(itemId, purchased);
                    Long timestamp = cache.timestamps.get(itemId);
                    if (timestamp != null) {
                        newTimestamps.put(itemId, timestamp);
                    }
                    continue;
                }

                int refreshType = rule[1];
                boolean shouldReset = false;

                switch (refreshType) {
                    case REFRESH_DAILY:
                        shouldReset = true;
                        break;
                    case REFRESH_WEEKLY:
                        shouldReset = (currentDay % 7 == 0);
                        break;
                    case REFRESH_BIWEEKLY:
                        shouldReset = (currentDay % 2 == 0);
                        break;
                    case REFRESH_THREE_DAYS:
                        shouldReset = (currentDay % 3 == 0);
                        break;
                    case REFRESH_ONCE:
                        shouldReset = false;
                        break;
                }

                if (!shouldReset) {
                    newPurchases.put(itemId, purchased);
                    Long timestamp = cache.timestamps.get(itemId);
                    if (timestamp != null) {
                        newTimestamps.put(itemId, timestamp);
                    }
                }
            }

            cache.purchases = newPurchases;
            cache.timestamps = newTimestamps;
            cache.markDirty();
        }
    }

    private static void initializeConfig(MinecraftServer server) {
        try {
            Path worldPath = server.getWorldPath(LevelResource.ROOT);
            Path dataFolderPath = worldPath.resolve(DATA_SUBFOLDER);
            pricesPath = dataFolderPath.resolve(PRICES_FILE_NAME);
            purchasesPath = dataFolderPath.resolve(PURCHASES_FILE_NAME);

            Files.createDirectories(dataFolderPath);

            File pricesFile = pricesPath.toFile();
            if (!pricesFile.exists()) {
                createDefaultPriceConfig(pricesFile);
            } else {
                loadPriceConfig(pricesFile);
            }

            File purchasesFile = purchasesPath.toFile();
            if (!purchasesFile.exists()) {
                createDefaultPurchaseConfig(purchasesFile);
            } else {
                loadPurchaseConfig(purchasesFile);
            }

            checkDayChange();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void createDefaultPurchaseConfig(File configFile) throws IOException {
        playerItemPurchases.clear();
        playerPurchaseTimestamps.clear();
        playerFlexibleLimits.clear();
        playerItemMultipliers.clear();
        playerItemStocks.clear();
        playerItemMaxStocks.clear();

        initializeDefaultStocks();
        isStockShared = false;
        lastResetDay = 0;

        cacheManager.clearAllCache();

        savePurchaseConfig(configFile);
    }

    private static void initializeDefaultStocks() {
        defaultItemStocks.clear();

        defaultItemStocks.put("gjztq", 16000000);
        defaultItemStocks.put("sjpj", 16000000);
        defaultItemStocks.put("wlsdshgdgtzhtp", 50000);
        defaultItemStocks.put("mzxj", 10);
        defaultItemStocks.put("xms", 10);
        defaultItemStocks.put("cldsmp", 10);
        defaultItemStocks.put("yrswf", 10);
        defaultItemStocks.put("lchs", 10);
        defaultItemStocks.put("smkwj", 10);
        defaultItemStocks.put("qylw", 10);
        defaultItemStocks.put("xrgdlp", 30);
        defaultItemStocks.put("xrgdtwq", 20);
        defaultItemStocks.put("ygbdyc", 50);
        defaultItemStocks.put("szcr", 50);
        defaultItemStocks.put("whzh", 45);
        defaultItemStocks.put("lzxhxk", 73);
        defaultItemStocks.put("gjrzzt", 15);
        defaultItemStocks.put("gjpyzxx", 1399);
        defaultItemStocks.put("wqjctz", 25);
        defaultItemStocks.put("xyyp", 6);
        defaultItemStocks.put("qgmz", 6);
        defaultItemStocks.put("pstp", 50);
        defaultItemStocks.put("rgbg", 45);
        defaultItemStocks.put("xrgd", 50);
    }

    public static Map<String, Integer> getPlayerStocks(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);

        if (cache.stocks.isEmpty()) {
            for (Map.Entry<String, Integer> entry : defaultItemStocks.entrySet()) {
                cache.stocks.put(entry.getKey(), entry.getValue());
                cache.maxStocks.put(entry.getKey(), entry.getValue());
            }
            cache.markDirty();
        }

        return cache.stocks;
    }

    private static void savePurchaseConfig(File configFile) throws IOException {
        cacheManager.flushAll();

        CompoundTag root = new CompoundTag();

        root.putBoolean("stock_shared", isStockShared);
        root.putString("stock_mode_name", isStockShared ? "共享" : "独立");

        ListTag defaultStocksList = new ListTag();
        for (Map.Entry<String, Integer> entry : defaultItemStocks.entrySet()) {
            CompoundTag itemTag = new CompoundTag();
            itemTag.putString("id", entry.getKey());
            itemTag.putInt("default_stock", entry.getValue());
            defaultStocksList.add(itemTag);
        }
        root.put("default_item_stocks", defaultStocksList);

        CompoundTag playerItemsTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Integer>> playerEntry : playerItemPurchases.entrySet()) {
            CompoundTag playerPurchasesTag = new CompoundTag();
            for (Map.Entry<String, Integer> itemEntry : playerEntry.getValue().entrySet()) {
                playerPurchasesTag.putInt(itemEntry.getKey(), itemEntry.getValue());
            }
            playerItemsTag.put(playerEntry.getKey().toString(), playerPurchasesTag);
        }
        root.put("player_item_purchases", playerItemsTag);

        CompoundTag playerTimestampsTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Long>> playerEntry : playerPurchaseTimestamps.entrySet()) {
            CompoundTag playerTimestamps = new CompoundTag();
            for (Map.Entry<String, Long> itemEntry : playerEntry.getValue().entrySet()) {
                playerTimestamps.putLong(itemEntry.getKey(), itemEntry.getValue());
            }
            playerTimestampsTag.put(playerEntry.getKey().toString(), playerTimestamps);
        }
        root.put("player_purchase_timestamps", playerTimestampsTag);

        CompoundTag playerStocksTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Integer>> playerEntry : playerItemStocks.entrySet()) {
            CompoundTag playerStockTag = new CompoundTag();
            for (Map.Entry<String, Integer> itemEntry : playerEntry.getValue().entrySet()) {
                playerStockTag.putInt(itemEntry.getKey(), itemEntry.getValue());
            }
            playerStocksTag.put(playerEntry.getKey().toString(), playerStockTag);
        }
        root.put("player_item_stocks", playerStocksTag);

        CompoundTag playerMaxStocksTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Integer>> playerEntry : playerItemMaxStocks.entrySet()) {
            CompoundTag playerMaxTag = new CompoundTag();
            for (Map.Entry<String, Integer> itemEntry : playerEntry.getValue().entrySet()) {
                playerMaxTag.putInt(itemEntry.getKey(), itemEntry.getValue());
            }
            playerMaxStocksTag.put(playerEntry.getKey().toString(), playerMaxTag);
        }
        root.put("player_item_max_stocks", playerMaxStocksTag);

        CompoundTag limitsTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : playerFlexibleLimits.entrySet()) {
            limitsTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        root.put("player_flexible_limits", limitsTag);

        CompoundTag multipliersTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Double>> playerEntry : playerItemMultipliers.entrySet()) {
            CompoundTag playerMultipliersTag = new CompoundTag();
            for (Map.Entry<String, Double> itemEntry : playerEntry.getValue().entrySet()) {
                playerMultipliersTag.putDouble(itemEntry.getKey(), itemEntry.getValue());
            }
            multipliersTag.put(playerEntry.getKey().toString(), playerMultipliersTag);
        }
        root.put("player_multipliers", multipliersTag);

        root.putInt("last_reset_day", lastResetDay);
        root.putInt("default_flexible_limit", DEFAULT_FLEXIBLE_LIMIT);
        root.putInt("player_count", playerItemPurchases.size());
        root.putInt("stock_player_count", playerItemStocks.size());

        Files.createDirectories(configFile.toPath().getParent());
        NbtIo.writeCompressed(root, configFile.toPath());
    }

    private static void loadPurchaseConfig(File configFile) throws IOException {
        playerItemPurchases.clear();
        playerPurchaseTimestamps.clear();
        playerFlexibleLimits.clear();
        playerItemMultipliers.clear();
        playerItemStocks.clear();
        playerItemMaxStocks.clear();
        defaultItemStocks.clear();

        CompoundTag root = NbtIo.readCompressed(configFile.toPath(), NbtAccounter.unlimitedHeap());

        if (root.contains("stock_shared")) {
            isStockShared = root.getBoolean("stock_shared");
        } else {
            isStockShared = false;
        }

        if (root.contains("default_item_stocks")) {
            ListTag defaultStocksList = root.getList("default_item_stocks", 10);
            for (int i = 0; i < defaultStocksList.size(); i++) {
                CompoundTag itemTag = defaultStocksList.getCompound(i);
                String itemId = itemTag.getString("id");
                int defaultStock = itemTag.getInt("default_stock");
                defaultItemStocks.put(itemId, defaultStock);
            }
        } else {
            initializeDefaultStocks();
        }

        if (root.contains("player_item_purchases")) {
            CompoundTag playerItemsTag = root.getCompound("player_item_purchases");
            for (String playerKey : playerItemsTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(playerKey);
                    CompoundTag playerPurchasesTag = playerItemsTag.getCompound(playerKey);

                    Map<String, Integer> playerPurchases = new ConcurrentHashMap<>();
                    for (String itemId : playerPurchasesTag.getAllKeys()) {
                        int count = playerPurchasesTag.getInt(itemId);
                        playerPurchases.put(itemId, count);
                    }

                    playerItemPurchases.put(playerId, playerPurchases);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        if (root.contains("player_purchase_timestamps")) {
            CompoundTag playerTimestampsTag = root.getCompound("player_purchase_timestamps");
            for (String playerKey : playerTimestampsTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(playerKey);
                    CompoundTag playerTimestamps = playerTimestampsTag.getCompound(playerKey);

                    Map<String, Long> timestamps = new ConcurrentHashMap<>();
                    for (String itemId : playerTimestamps.getAllKeys()) {
                        long timestamp = playerTimestamps.getLong(itemId);
                        timestamps.put(itemId, timestamp);
                    }

                    playerPurchaseTimestamps.put(playerId, timestamps);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        if (root.contains("player_item_stocks")) {
            CompoundTag playerStocksTag = root.getCompound("player_item_stocks");
            for (String playerKey : playerStocksTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(playerKey);
                    CompoundTag playerStockTag = playerStocksTag.getCompound(playerKey);

                    Map<String, Integer> playerStocks = new ConcurrentHashMap<>();
                    for (String itemId : playerStockTag.getAllKeys()) {
                        int stock = playerStockTag.getInt(itemId);
                        playerStocks.put(itemId, stock);
                    }

                    playerItemStocks.put(playerId, playerStocks);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        if (root.contains("player_item_max_stocks")) {
            CompoundTag playerMaxStocksTag = root.getCompound("player_item_max_stocks");
            for (String playerKey : playerMaxStocksTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(playerKey);
                    CompoundTag playerMaxTag = playerMaxStocksTag.getCompound(playerKey);

                    Map<String, Integer> playerMaxStocks = new ConcurrentHashMap<>();
                    for (String itemId : playerMaxTag.getAllKeys()) {
                        int maxStock = playerMaxTag.getInt(itemId);
                        playerMaxStocks.put(itemId, maxStock);
                    }

                    playerItemMaxStocks.put(playerId, playerMaxStocks);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        if (root.contains("player_flexible_limits")) {
            CompoundTag limitsTag = root.getCompound("player_flexible_limits");
            for (String key : limitsTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(key);
                    int limit = limitsTag.getInt(key);
                    playerFlexibleLimits.put(playerId, limit);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        if (root.contains("player_multipliers")) {
            CompoundTag multipliersTag = root.getCompound("player_multipliers");
            for (String playerKey : multipliersTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(playerKey);
                    CompoundTag playerMultipliersTag = multipliersTag.getCompound(playerKey);

                    Map<String, Double> playerMultipliers = new ConcurrentHashMap<>();
                    for (String itemId : playerMultipliersTag.getAllKeys()) {
                        double multiplier = playerMultipliersTag.getDouble(itemId);
                        playerMultipliers.put(itemId, multiplier);
                    }

                    playerItemMultipliers.put(playerId, playerMultipliers);
                } catch (IllegalArgumentException e) {
                }
            }
        }

        lastResetDay = root.getInt("last_reset_day");

        cacheManager.clearAllCache();
    }

    private static void createDefaultPriceConfig(File configFile) throws IOException {
        itemPrices.put("lms", 10000000);
        itemPrices.put("hx2000", 16000000);
        itemPrices.put("gjztq", 16000000);
        itemPrices.put("sjpj", 16000000);
        itemPrices.put("wlsdshgdgtzhtp", 25000000);
        itemPrices.put("mzxj", 300000);
        itemPrices.put("xms", 300000);
        itemPrices.put("cldsmp", 300000);
        itemPrices.put("yrswf", 300000);
        itemPrices.put("lchs", 300000);
        itemPrices.put("smkwj", 3000000);
        itemPrices.put("qylw", 300000);
        itemPrices.put("xrgdlp", 1000000);
        itemPrices.put("xrgdtwq", 1000000);
        itemPrices.put("ygbdyc", 2000000);
        itemPrices.put("szcr", 2000000);
        itemPrices.put("whzh", 200000);
        itemPrices.put("lzxhxk", 6000000);
        itemPrices.put("gjrzzt", 5000000);
        itemPrices.put("gjpyzxx", 4000000);
        itemPrices.put("zjp", 4000000);
        itemPrices.put("wqjctz", 2000000);
        itemPrices.put("xyyp", 1000000);
        itemPrices.put("qgmz", 1000000);
        itemPrices.put("gjzzjl", 2000000);
        itemPrices.put("gdkxq_80", 800000);
        itemPrices.put("gdkxq_160", 1600000);
        itemPrices.put("pstp", 2000000);
        itemPrices.put("rgbg", 1200000);
        itemPrices.put("xrgd", 1200000);

        itemPrices.put("xxzy", 1200);
        itemPrices.put("zpzs", 1200);
        itemPrices.put("zdzs", 1200);
        itemPrices.put("yz", 1200);
        itemPrices.put("yshymhz", 1200);
        itemPrices.put("yhktkhz", 1200);
        itemPrices.put("xylzz", 1200);
        itemPrices.put("xylz", 1200);
        itemPrices.put("xtjkhz", 1200);
        itemPrices.put("xksdhz", 1200);
        itemPrices.put("wqjczz", 1200);
        itemPrices.put("tssxthz", 1200);
        itemPrices.put("tjpkfyz", 1200);
        itemPrices.put("tj", 1200);
        itemPrices.put("sskpzhz", 1200);
        itemPrices.put("srw", 1200);
        itemPrices.put("mdcjhz", 1200);
        itemPrices.put("jjzkghz", 1200);
        itemPrices.put("jcxfpz", 1200);
        itemPrices.put("hskzhz", 1200);
        itemPrices.put("gdsprhz", 1200);
        itemPrices.put("bjljmhz", 1200);
        itemPrices.put("bdzy", 1200);
        itemPrices.put("motuoche", 1200);

        initItemLimitRules();
        savePriceConfig(configFile);
    }

    private static void initItemLimitRules() {
        itemLimitRules.clear();

        itemLimitRules.put("bdzy", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("mnh", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("srw", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("tj", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("xxzy", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("xrgdlp", new int[]{30, REFRESH_WEEKLY});
        itemLimitRules.put("xrgdtwq", new int[]{30, REFRESH_WEEKLY});
        itemLimitRules.put("yz", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("zdzs", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("zpzs", new int[]{1, REFRESH_WEEKLY});
        itemLimitRules.put("cldsmp", new int[]{26, REFRESH_WEEKLY});
        itemLimitRules.put("gjztq", new int[]{1, REFRESH_ONCE});
        itemLimitRules.put("motuoche", new int[]{1, REFRESH_ONCE});
        itemLimitRules.put("sjpj", new int[]{1, REFRESH_ONCE});
        itemLimitRules.put("jcxfpz", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("lchs", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("mzxj", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("qylw", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("xms", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("yrswf", new int[]{20, REFRESH_WEEKLY});
        itemLimitRules.put("pstp", new int[]{50, REFRESH_DAILY});
        itemLimitRules.put("gjrzzt", new int[]{3, REFRESH_WEEKLY});
        itemLimitRules.put("gjpyzxx", new int[]{240, REFRESH_WEEKLY});
        itemLimitRules.put("rgbg", new int[]{50, REFRESH_DAILY});
        itemLimitRules.put("xrgd", new int[]{12, REFRESH_DAILY});
        itemLimitRules.put("szcr", new int[]{25, REFRESH_THREE_DAYS});
        itemLimitRules.put("whzh", new int[]{3, REFRESH_BIWEEKLY});
        itemLimitRules.put("lzxhxk", new int[]{60, REFRESH_WEEKLY});
        itemLimitRules.put("qgmz", new int[]{12, REFRESH_WEEKLY});
        itemLimitRules.put("wqjctz", new int[]{10, REFRESH_WEEKLY});
        itemLimitRules.put("wqjczz", new int[]{8, REFRESH_WEEKLY});
        itemLimitRules.put("xylz", new int[]{2, REFRESH_WEEKLY});
        itemLimitRules.put("xylzz", new int[]{4, REFRESH_WEEKLY});
        itemLimitRules.put("xyyp", new int[]{30, REFRESH_WEEKLY});
        itemLimitRules.put("ygbdyc", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("smkwj", new int[]{5, REFRESH_WEEKLY});
        itemLimitRules.put("wlsdshgdgtzhtp", new int[]{1, REFRESH_ONCE});
    }

    private static void savePriceConfig(File configFile) throws IOException {
        CompoundTag root = new CompoundTag();

        ListTag pricesList = new ListTag();
        for (Map.Entry<String, Integer> entry : itemPrices.entrySet()) {
            CompoundTag itemTag = new CompoundTag();
            itemTag.putString("id", entry.getKey());
            itemTag.putInt("price", entry.getValue());
            pricesList.add(itemTag);
        }
        root.put("prices", pricesList);

        ListTag rulesList = new ListTag();
        for (Map.Entry<String, int[]> entry : itemLimitRules.entrySet()) {
            CompoundTag ruleTag = new CompoundTag();
            ruleTag.putString("id", entry.getKey());
            int[] rule = entry.getValue();
            ruleTag.putInt("limit", rule[0]);
            ruleTag.putInt("refresh_type", rule[1]);
            rulesList.add(ruleTag);
        }
        root.put("item_limit_rules", rulesList);

        root.putInt("size", itemPrices.size());
        root.putInt("rule_size", itemLimitRules.size());
        root.putString("version", "2.0");

        Files.createDirectories(configFile.toPath().getParent());
        NbtIo.writeCompressed(root, configFile.toPath());
    }

    private static void loadPriceConfig(File configFile) throws IOException {
        itemPrices.clear();
        itemLimitRules.clear();

        CompoundTag root = NbtIo.readCompressed(configFile.toPath(), NbtAccounter.unlimitedHeap());

        if (root.contains("prices")) {
            ListTag pricesList = root.getList("prices", 10);
            for (int i = 0; i < pricesList.size(); i++) {
                CompoundTag itemTag = pricesList.getCompound(i);
                String itemId = itemTag.getString("id");
                int price = itemTag.getInt("price");
                itemPrices.put(itemId, price);
            }
        }

        if (root.contains("item_limit_rules")) {
            ListTag rulesList = root.getList("item_limit_rules", 10);
            for (int i = 0; i < rulesList.size(); i++) {
                CompoundTag ruleTag = rulesList.getCompound(i);
                String itemId = ruleTag.getString("id");
                int limit = ruleTag.getInt("limit");
                int refreshType = ruleTag.getInt("refresh_type");
                itemLimitRules.put(itemId, new int[]{limit, refreshType});
            }
        } else {
            initItemLimitRules();
        }

        cacheManager.clearAllCache();
    }

    private static boolean shouldHaveMultiplier(String itemId) {
        return ITEMS_WITH_MULTIPLIER.contains(itemId);
    }

    private static double generateRandomMultiplier() {
        return -1.0 + (RANDOM.nextDouble() * 11.0);
    }

    private static void initializePlayerMultipliers(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.initializeMultipliers();
    }

    private static void updateAllMultipliers() {
        for (UUID playerId : playerItemMultipliers.keySet()) {
            PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
            if (cache != null) {
                for (String itemId : ITEMS_WITH_MULTIPLIER) {
                    double newMultiplier = generateRandomMultiplier();
                    cache.multipliers.put(itemId, newMultiplier);
                }
                cache.markDirty();
            }
        }
    }

    public static boolean isStockShared() {
        return isStockShared;
    }

    public static String getStockModeName() {
        return isStockShared ? "共享" : "独立";
    }

    public static void setStockShared(boolean shared) {
        if (isStockShared == shared) return;

        if (shared) {
            switchToSharedMode();
        } else {
            isStockShared = false;
            saveAllData();
        }
    }

    private static void switchToSharedMode() {
        if (isStockShared) return;

        Map<String, Long> totalStocks = new HashMap<>();
        Map<String, Integer> playerCount = new HashMap<>();

        for (Map.Entry<UUID, Map<String, Integer>> playerEntry : playerItemStocks.entrySet()) {
            for (Map.Entry<String, Integer> itemEntry : playerEntry.getValue().entrySet()) {
                String itemId = itemEntry.getKey();
                int stock = itemEntry.getValue();

                if (stock >= 0) {
                    totalStocks.put(itemId, totalStocks.getOrDefault(itemId, 0L) + stock);
                    playerCount.put(itemId, playerCount.getOrDefault(itemId, 0) + 1);
                }
            }
        }

        for (Map.Entry<String, Long> entry : totalStocks.entrySet()) {
            String itemId = entry.getKey();
            long total = entry.getValue();
            int count = playerCount.get(itemId);
            int average = (int)(total / count);

            for (Map.Entry<UUID, Map<String, Integer>> playerEntry : playerItemStocks.entrySet()) {
                playerEntry.getValue().put(itemId, average);
                PlayerDataCache cache = cacheManager.getPlayerCache(playerEntry.getKey());
                if (cache != null) {
                    cache.stocks.put(itemId, average);
                    cache.markDirty();
                }
            }
        }

        isStockShared = true;
        saveAllData();
    }

    public static int getPlayerItemStock(UUID playerId, String itemId) {
        if (playerId == null) return -1;

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return cache.stocks.getOrDefault(itemId, -1);
    }

    public static boolean hasEnoughStock(UUID playerId, String itemId, int amount) {
        int currentStock = getPlayerItemStock(playerId, itemId);
        return currentStock == -1 || currentStock >= amount;
    }

    public static boolean consumeStock(UUID playerId, String itemId, int amount) {
        if (playerId == null) return false;

        if (!hasEnoughStock(playerId, itemId, amount)) {
            return false;
        }

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        Integer currentStock = cache.stocks.get(itemId);

        if (currentStock == null || currentStock == -1) {
            return true;
        }

        if (isStockShared) {
            for (Map.Entry<UUID, Map<String, Integer>> entry : playerItemStocks.entrySet()) {
                UUID otherPlayerId = entry.getKey();
                PlayerDataCache otherCache = cacheManager.getPlayerCache(otherPlayerId);
                Integer otherStock = otherCache.stocks.get(itemId);
                if (otherStock != null && otherStock >= 0) {
                    otherCache.stocks.put(itemId, otherStock - amount);
                    otherCache.markDirty();
                }
            }
        } else {
            cache.stocks.put(itemId, currentStock - amount);
            cache.markDirty();
        }

        return true;
    }

    public static void setPlayerItemStock(UUID playerId, String itemId, int newStock) {
        if (playerId == null) return;
        if (newStock < -1) newStock = -1;

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.stocks.put(itemId, newStock);

        Integer currentMax = cache.maxStocks.get(itemId);
        if (currentMax == null || newStock > currentMax) {
            cache.maxStocks.put(itemId, newStock);
        }

        cache.markDirty();
    }

    public static void addPlayerItemStock(UUID playerId, String itemId, int amount) {
        if (playerId == null || amount <= 0) return;

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        Integer currentStock = cache.stocks.get(itemId);

        if (currentStock == null || currentStock == -1) {
            return;
        }

        int maxStock = cache.maxStocks.getOrDefault(itemId, Integer.MAX_VALUE);
        int newStock = Math.min(currentStock + amount, maxStock);
        cache.stocks.put(itemId, newStock);
        cache.markDirty();
    }

    public static Map<String, Integer> getAllPlayerStocks(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return new HashMap<>(cache.stocks);
    }

    public static int getDefaultItemStock(String itemId) {
        return cacheManager.getDefaultStock(itemId);
    }

    public static void setDefaultItemStock(String itemId, int stock) {
        if (stock < -1) stock = -1;
        cacheManager.updateDefaultStock(itemId, stock);
        saveAllData();
    }

    public static void resetAllDefaultStocks() {
        defaultItemStocks.clear();
        initializeDefaultStocks();
        cacheManager.clearAllCache();
        saveAllData();
    }

    public static void resetDefaultStock(String itemId) {
        Map<String, Integer> tempStocks = new HashMap<>(defaultItemStocks);

        defaultItemStocks.clear();
        initializeDefaultStocks();

        if (defaultItemStocks.containsKey(itemId)) {
            tempStocks.put(itemId, defaultItemStocks.get(itemId));
        } else {
            tempStocks.put(itemId, -1);
        }

        for (Map.Entry<String, Integer> entry : tempStocks.entrySet()) {
            if (!entry.getKey().equals(itemId)) {
                defaultItemStocks.put(entry.getKey(), entry.getValue());
            }
        }

        cacheManager.clearAllCache();
        saveAllData();
    }

    public static void resetPlayerStocks(UUID playerId) {
        if (playerId == null) return;

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.stocks.clear();
        for (Map.Entry<String, Integer> entry : defaultItemStocks.entrySet()) {
            cache.stocks.put(entry.getKey(), entry.getValue());
        }
        cache.markDirty();
    }

    public static void resetPlayerItemStock(UUID playerId, String itemId) {
        if (playerId == null) return;

        int defaultStock = cacheManager.getDefaultStock(itemId);
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.stocks.put(itemId, defaultStock);
        cache.markDirty();
    }

    public static double getPlayerItemMultiplier(UUID playerId, String itemId) {
        if (!shouldHaveMultiplier(itemId)) {
            return 0.0;
        }

        checkDayChange();

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        Double multiplier = cache.multipliers.get(itemId);

        if (multiplier == null) {
            multiplier = generateRandomMultiplier();
            cache.multipliers.put(itemId, multiplier);
            cache.markDirty();
        }

        return multiplier;
    }

    public static Map<String, Double> getAllPlayerMultipliers(UUID playerId) {
        checkDayChange();
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return new HashMap<>(cache.multipliers);
    }

    public static String formatMultiplier(double multiplier) {
        if (multiplier >= 0) {
            return String.format("+%.1f%%", multiplier * 100);
        } else {
            return String.format("%.1f%%", multiplier * 100);
        }
    }

    public static int getActualItemPrice(UUID playerId, String itemId) {
        int basePrice = getItemPrice(itemId);
        double multiplier = getPlayerItemMultiplier(playerId, itemId);
        double actualPrice = basePrice * (1.0 + multiplier);
        return (int) Math.max(0, Math.round(actualPrice));
    }

    public static int[] getItemLimitRule(String itemId) {
        return cacheManager.getRule(itemId);
    }

    public static int getItemLimit(String itemId) {
        int[] rule = cacheManager.getRule(itemId);
        return rule != null ? rule[0] : -1;
    }

    public static int getItemRefreshType(String itemId) {
        int[] rule = cacheManager.getRule(itemId);
        return rule != null ? rule[1] : -1;
    }

    public static String getRefreshTypeDisplayName(int refreshType) {
        switch (refreshType) {
            case REFRESH_DAILY: return "每日刷新";
            case REFRESH_WEEKLY: return "每周刷新";
            case REFRESH_BIWEEKLY: return "每两天刷新";
            case REFRESH_THREE_DAYS: return "每三天刷新";
            case REFRESH_ONCE: return "不可再次购买";
            default: return "未知";
        }
    }

    public static long getRefreshTicks(int refreshType) {
        switch (refreshType) {
            case REFRESH_DAILY: return TICKS_PER_DAY;
            case REFRESH_WEEKLY: return TICKS_PER_WEEK;
            case REFRESH_BIWEEKLY: return TICKS_PER_TWO_DAYS;
            case REFRESH_THREE_DAYS: return TICKS_PER_THREE_DAYS;
            case REFRESH_ONCE: return -1;
            default: return 0;
        }
    }

    public static int getPlayerItemPurchased(UUID playerId, String itemId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return cache.purchases.getOrDefault(itemId, 0);
    }

    public static long getPlayerItemPurchaseTime(UUID playerId, String itemId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return cache.timestamps.getOrDefault(itemId, 0L);
    }

    public static long getRemainingGameTicks(UUID playerId, String itemId) {
        long purchaseTime = getPlayerItemPurchaseTime(playerId, itemId);
        if (purchaseTime == 0) return 0;

        int[] rule = cacheManager.getRule(itemId);
        if (rule == null) return 0;

        int refreshType = rule[1];
        long refreshTicks = getRefreshTicks(refreshType);
        if (refreshTicks <= 0) return 0;

        long currentGameTime = serverInstance.overworld().getDayTime();
        long elapsedTicks = currentGameTime - purchaseTime;

        if (elapsedTicks < 0) {
            elapsedTicks += Long.MAX_VALUE;
        }

        long remainingTicks = refreshTicks - (elapsedTicks % refreshTicks);
        if (remainingTicks == refreshTicks) remainingTicks = 0;

        return remainingTicks;
    }

    public static boolean canPurchaseItem(UUID playerId, String itemId, int amount) {
        int[] rule = cacheManager.getRule(itemId);
        if (rule != null) {
            int limit = rule[0];
            int purchased = getPlayerItemPurchased(playerId, itemId);
            if (purchased + amount > limit) {
                return false;
            }
            if (rule[1] == REFRESH_ONCE && purchased >= limit) {
                return false;
            }
        }

        if (!hasEnoughStock(playerId, itemId, amount)) {
            return false;
        }

        return true;
    }

    public static boolean recordItemPurchase(UUID playerId, String itemId, int amount) {
        if (!canPurchaseItem(playerId, itemId, amount)) {
            return false;
        }

        if (!consumeStock(playerId, itemId, amount)) {
            return false;
        }

        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);

        int current = cache.purchases.getOrDefault(itemId, 0);
        cache.purchases.put(itemId, current + amount);
        cache.timestamps.put(itemId, serverInstance.overworld().getDayTime());
        cache.markDirty();

        return true;
    }

    public static int getItemRemainingQuota(UUID playerId, String itemId) {
        int[] rule = cacheManager.getRule(itemId);
        if (rule == null) {
            return -1;
        }

        int limit = rule[0];
        int purchased = getPlayerItemPurchased(playerId, itemId);
        return Math.max(0, limit - purchased);
    }

    public static Map<String, Integer> getAllPlayerItemPurchases(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return new HashMap<>(cache.purchases);
    }

    public static Map<String, Long> getAllPlayerItemTimestamps(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return new HashMap<>(cache.timestamps);
    }

    public static int getPlayerFlexibleLimit(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        return cache.flexibleLimit != null ? cache.flexibleLimit : DEFAULT_FLEXIBLE_LIMIT;
    }

    public static void setPlayerFlexibleLimit(UUID playerId, int limit) {
        if (limit < 0) limit = 0;
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.flexibleLimit = limit;
        cache.markDirty();
    }

    public static void resetPlayerFlexibleLimit(UUID playerId) {
        PlayerDataCache cache = cacheManager.getPlayerCache(playerId);
        cache.flexibleLimit = null;
        cache.markDirty();
    }

    public static int getDefaultFlexibleLimit() {
        return DEFAULT_FLEXIBLE_LIMIT;
    }

    public static int getPlayerCount() {
        return playerItemPurchases.size();
    }

    public static int getItemPrice(String itemId) {
        if (itemId == null) return 1200;
        return cacheManager.getPrice(itemId.toLowerCase());
    }

    public static void reloadConfig() {
        if (pricesPath != null) {
            try {
                loadPriceConfig(pricesPath.toFile());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (purchasesPath != null) {
            try {
                loadPurchaseConfig(purchasesPath.toFile());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void updateItemPrice(String itemId, int price) {
        if (itemId == null) return;
        String lowerCaseId = itemId.toLowerCase();
        cacheManager.updatePrice(lowerCaseId, price);
        if (pricesPath != null) {
            try {
                savePriceConfig(pricesPath.toFile());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static Map<String, Integer> getAllItemPrices() {
        return new HashMap<>(itemPrices);
    }

    public static Map<String, int[]> getAllItemLimitRules() {
        return new HashMap<>(itemLimitRules);
    }

    public static Set<String> getItemsWithMultiplier() {
        return new HashSet<>(ITEMS_WITH_MULTIPLIER);
    }

    public static void saveAllData() {
        cacheManager.flushAll();
        try {
            if (pricesPath != null) {
                savePriceConfig(pricesPath.toFile());
            }
            if (purchasesPath != null) {
                savePurchaseConfig(purchasesPath.toFile());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void forceUpdateMultipliers() {
        updateAllMultipliers();
        saveAllData();
    }
}