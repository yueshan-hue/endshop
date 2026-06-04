package com.example.examplemod.gui;

import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.data.DispatchScrollSystem;
import com.example.examplemod.data.WorldDataInitializer;
import com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket;
import com.example.examplemod.network.Diaoduquan.DispatchDataUpdatePacket;
import com.example.examplemod.network.Diaoduquan.DispatchScrollOperationPacket;
import com.example.examplemod.network.ResourceGUI.ResourceDataRequestPacket;
import com.example.examplemod.network.ResourceGUI.ResourceDataUpdatePacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@OnlyIn(Dist.CLIENT)
public class ResourceGUI extends Screen {

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int SQUARE_BUTTON_SIZE = 20;
    private static final int SPACING = 2;
    private static final int TEXT_SPACING = 3;
    private static final int LINE_HEIGHT = 1;
    private static final int LINE_OFFSET = 5;

    private static final int SCROLLBAR_WIDTH = 1;
    private static final int SCROLLBAR_KNOB_WIDTH = 3;
    private static final int SCROLLBAR_KNOB_HEIGHT = 8;
    private static final int SCROLLBAR_HORIZONTAL_OFFSET = 0;
    private static final int SCROLLBAR_VERTICAL_OFFSET = 5;
    private static final int SCROLLBAR_BOTTOM_MARGIN = 10;

    private static final int ITEMS_PER_ROW = 7;
    private static final int ITEM_SPACING = 2;
    private static final int ITEM_START_OFFSET = 5;
    private static final int ITEM_TOP_OFFSET = 5;
    private static final int ITEM_RIGHT_OFFSET = 5;
    private static final int TEXT_BACKGROUND_HEIGHT = 9;
    private static final int TEXT_OFFSET = 1;
    private static final int FONT_HEIGHT = 9;
    private static final int BOTTOM_MARGIN = 10;
    private static final int SCROLLBAR_AREA_TOP_OFFSET = 5;

    private static final int PRICE_TOP_OFFSET = 2;
    private static final int MULTIPLIER_TOP_OFFSET = 12;
    private static final int RIGHT_MARGIN = 2;

    private static final int QUANTITY_CONTROL_Y_OFFSET = 2;
    private static final int TEXT_PADDING = 2;
    private static final int CLICK_AREA_HEIGHT = 9;
    private static final int LIMIT_TEXT_OFFSET = 1;

    private static final int NOTIFICATION_DURATION = 5000;
    private static final int NOTIFICATION_FADE_DURATION = 1000;
    private static final int NOTIFICATION_WIDTH = 300;
    private static final int NOTIFICATION_HEIGHT = 16;
    private static final int NOTIFICATION_Y_OFFSET = 10;

    private static final int RESTORE_TIME_Y_OFFSET = 2;
    private static final int RESTORE_TEXT_COLOR = 0xAAAAAA;

    private static final int INPUT_BOX_WIDTH = 100;
    private static final int BUTTON_SPACING = 5;

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/resource_bg.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    private static final ResourceLocation ITEM_BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/beijing.png");

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int regionType;
    private ResourceLocation currentIcon;
    private String regionDisplayName;
    private String selectedTab;

    private String selectedTabWuling = "稳定需求物资";
    private String selectedTabSihao = "稳定需求物资";

    private int selectedButtonIndex = 0;

    private final String[] stablePageTitles = {"日用消耗", "工业货品", "人文物产", "已售罄"};

    private float[][] scrollPositions = new float[2][4];
    private boolean[][] isDragging = new boolean[2][4];

    private long cachedValue = 0;
    private boolean hasRequestedDispatch = false;

    private Map<String, Integer> localPriceMap = new ConcurrentHashMap<>();
    private Map<String, Double> localMultiplierMap = new ConcurrentHashMap<>();

    public void updateDispatchData(long wulingAmount, long sihaoAmount) {
        if (regionType == REGION_WULING) {
            this.cachedValue = wulingAmount;
        } else {
            this.cachedValue = sihaoAmount;
        }
        updateButtonEnabledState();
        clampInputValueToMax();
    }

    public void updateResourceData(
            Map<String, Integer> priceMap,
            Map<String, Integer> limitRules,
            Map<String, Integer> purchasedMap,
            Map<String, Integer> stockMap,
            Map<String, Double> multiplierMap,
            Map<String, Long> timestampMap) {

        this.localPriceMap.clear();
        this.localPriceMap.putAll(priceMap);

        this.localLimitRules.clear();
        this.localLimitRules.putAll(limitRules);

        this.localPurchasedCount.clear();
        this.localPurchasedCount.putAll(purchasedMap);

        this.localStockCount.clear();
        this.localStockCount.putAll(stockMap);

        this.localMultiplierMap.clear();
        this.localMultiplierMap.putAll(multiplierMap);
    }

    private int cachedRemainingQuota = 320;
    private long lastQuotaUpdateTime = 0;

    private List<ItemStack> dailyConsumptionItems = new ArrayList<>();
    private List<ItemStack> industrialGoodsItems = new ArrayList<>();
    private List<ItemStack> culturalHeritageItems = new ArrayList<>();
    private List<ItemStack> soldOutItems = new ArrayList<>();
    private List<ItemStack> flexibleMarketItems = new ArrayList<>();

    private Map<String, Integer> localPurchasedCount = new ConcurrentHashMap<>();
    private Map<String, Integer> localStockCount = new ConcurrentHashMap<>();
    private Map<String, Integer> localLimitRules = new ConcurrentHashMap<>();

    private Map<String, Integer> itemQuantities = new HashMap<>();
    private Map<String, Boolean> leftButtonHovered = new HashMap<>();
    private Map<String, Boolean> rightButtonHovered = new HashMap<>();

    private String notificationMessage = "";
    private long notificationStartTime = 0;
    private boolean notificationActive = false;

    private int itemSize = 0;

    private float dailyScrollPosition = 0.0f;
    private float industrialScrollPosition = 0.0f;
    private float culturalScrollPosition = 0.0f;
    private float soldOutScrollPosition = 0.0f;
    private float flexibleScrollPosition = 0.0f;

    private float currentScrollPosition = 0.0f;

    private boolean isItemDragging = false;
    private int itemScrollAreaTop;
    private int itemScrollAreaBottom;
    private int itemScrollAreaHeight;
    private int itemTotalContentHeight;
    private int itemScrollBarX;
    private int itemsStartX = 0;
    private int itemsStartY = 0;
    private int lineEndX = 0;
    private int lineY = 0;

    private int totalRows = 0;

    private double dragStartY = 0;
    private float dragStartPosition = 0;

    private long lastSoldOutUpdateTime = 0;
    private static final long SOLD_OUT_UPDATE_INTERVAL = 1000;

    private UUID playerId;

    private boolean hasRequestedResourceData = false;

    private boolean isSinglePlayer = false;

    private String inputBoxText = "0";
    private boolean isInputBoxFocused = false;
    private int inputBoxX;
    private int inputBoxY;
    private int inputBoxWidth = INPUT_BOX_WIDTH;
    private int inputBoxHeight = 16;
    private Button withdrawButton;
    private Button depositButton;

    public ResourceGUI(int regionType) {
        super(Component.literal("物资调研"));
        this.regionType = regionType;

        if (Minecraft.getInstance().player != null) {
            this.playerId = Minecraft.getInstance().player.getUUID();
        }

        Minecraft mc = Minecraft.getInstance();
        this.isSinglePlayer = mc.isSingleplayer();

        if (regionType == REGION_WULING) {
            currentIcon = ICON_WLDQ;
            regionDisplayName = "武陵";
            selectedTab = selectedTabWuling;
        } else {
            currentIcon = ICON_SHGDDQ;
            regionDisplayName = "四号谷地";
            selectedTab = selectedTabSihao;
        }

        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 4; j++) {
                scrollPositions[i][j] = 0.0f;
                isDragging[i][j] = false;
            }
        }

        initDailyConsumptionItems();
        initIndustrialGoodsItems();
        initCulturalHeritageItems();
        initFlexibleMarketItems();

        updateSoldOutItems();

        currentScrollPosition = dailyScrollPosition;
        lastSoldOutUpdateTime = System.currentTimeMillis();
    }

    private Map<String, Integer> buildDefaultPriceMap() {
        Map<String, Integer> map = new HashMap<>();

        map.put("lms", 10000000);
        map.put("hx2000", 16000000);
        map.put("gjztq", 16000000);
        map.put("sjpj", 16000000);
        map.put("wlsdshgdgtzhtp", 25000000);
        map.put("mzxj", 300000);
        map.put("xms", 300000);
        map.put("cldsmp", 300000);
        map.put("yrswf", 300000);
        map.put("lchs", 300000);
        map.put("smkwj", 3000000);
        map.put("qylw", 300000);
        map.put("xrgdlp", 1000000);
        map.put("xrgdtwq", 1000000);
        map.put("ygbdyc", 2000000);
        map.put("szcr", 2000000);
        map.put("whzh", 200000);
        map.put("lzxhxk", 6000000);
        map.put("gjrzzt", 5000000);
        map.put("gjpyzxx", 4000000);
        map.put("zjp", 4000000);
        map.put("wqjctz", 2000000);
        map.put("xyyp", 1000000);
        map.put("qgmz", 1000000);
        map.put("gjzzjl", 2000000);
        map.put("gdkxq_80", 800000);
        map.put("gdkxq_160", 1600000);
        map.put("pstp", 2000000);
        map.put("rgbg", 1200000);
        map.put("xrgd", 1200000);

        map.put("xxzy", 1200);
        map.put("zpzs", 1200);
        map.put("zdzs", 1200);
        map.put("yz", 1200);
        map.put("yshymhz", 1200);
        map.put("yhktkhz", 1200);
        map.put("xylzz", 1200);
        map.put("xylz", 1200);
        map.put("xtjkhz", 1200);
        map.put("xksdhz", 1200);
        map.put("wqjczz", 1200);
        map.put("tssxthz", 1200);
        map.put("tjpkfyz", 1200);
        map.put("tj", 1200);
        map.put("sskpzhz", 1200);
        map.put("srw", 1200);
        map.put("mdcjhz", 1200);
        map.put("jjzkghz", 1200);
        map.put("jcxfpz", 1200);
        map.put("hskzhz", 1200);
        map.put("gdsprhz", 1200);
        map.put("bjljmhz", 1200);
        map.put("bdzy", 1200);
        map.put("motuoche", 1200);

        return map;
    }

    private void refreshLocalData() {
        if (playerId == null) return;

        localPurchasedCount.clear();
        localStockCount.clear();
        localLimitRules.clear();
        localPriceMap.clear();
        localMultiplierMap.clear();

        Map<String, int[]> allRules = WorldDataInitializer.getAllItemLimitRules();
        for (Map.Entry<String, int[]> entry : allRules.entrySet()) {
            String itemId = entry.getKey();
            int limit = entry.getValue()[0];
            int purchased = WorldDataInitializer.getPlayerItemPurchased(playerId, itemId);
            int stock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);

            localLimitRules.put(itemId, limit);
            localPurchasedCount.put(itemId, purchased);
            localStockCount.put(itemId, stock);
        }

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (allPrices != null && !allPrices.isEmpty()) {
            localPriceMap.putAll(allPrices);
        } else {
            localPriceMap.putAll(buildDefaultPriceMap());
        }

        Set<String> itemsWithMultiplier = WorldDataInitializer.getItemsWithMultiplier();
        for (String itemId : itemsWithMultiplier) {
            double multiplier = WorldDataInitializer.getPlayerItemMultiplier(playerId, itemId);
            localMultiplierMap.put(itemId, multiplier);
        }

        for (ItemStack item : flexibleMarketItems) {
            String itemId = getItemIdFromStack(item);
            if (!localLimitRules.containsKey(itemId)) {
                int stock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
                localStockCount.put(itemId, stock);
                localLimitRules.put(itemId, 320);
                localPurchasedCount.putIfAbsent(itemId, 0);
            }
        }
    }

    private int getItemPrice(String itemId) {
        return localPriceMap.getOrDefault(itemId, 1200);
    }

    private double getMultiplier(String itemId) {
        return localMultiplierMap.getOrDefault(itemId, 0.0);
    }

    private int getActualPrice(String itemId) {
        int basePrice = getItemPrice(itemId);
        double multiplier = getMultiplier(itemId);
        return (int)(basePrice * (1.0 + multiplier));
    }

    private void requestResourceData() {
        if (playerId != null && !hasRequestedResourceData && !isSinglePlayer) {
            hasRequestedResourceData = true;
            ResourceDataRequestPacket packet = new ResourceDataRequestPacket(playerId);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
        }
    }

    private void requestDispatchData() {
        if (playerId != null && !hasRequestedDispatch && !isSinglePlayer) {
            hasRequestedDispatch = true;
            DispatchDataRequestPacket packet = new DispatchDataRequestPacket(playerId);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
        }
    }

    private int getRemainingQuotaFromLocal(String itemId) {
        int limit = localLimitRules.getOrDefault(itemId, -1);
        if (limit == -1) return -1;
        int purchased = localPurchasedCount.getOrDefault(itemId, 0);
        return Math.max(0, limit - purchased);
    }

    private int getStockFromLocal(String itemId) {
        return localStockCount.getOrDefault(itemId, -1);
    }

    private void updateLocalPurchased(String itemId, int amount) {
        int current = localPurchasedCount.getOrDefault(itemId, 0);
        localPurchasedCount.put(itemId, current + amount);

        int stock = localStockCount.getOrDefault(itemId, -1);
        if (stock != -1) {
            localStockCount.put(itemId, stock - amount);
        }
    }

    private void initDailyConsumptionItems() {
        dailyConsumptionItems.add(new ItemStack(ModItems.PSTP.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.YGBDYC.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.SZCR.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.WHZH.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.RGBG.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.XRGD.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.XYLZ.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.QGMZ.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.XYYP.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.WQJCZZ.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.WQJCTZ.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.XYLZZ.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.GJPYZXX.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.GJRZZT.get()));
        dailyConsumptionItems.add(new ItemStack(ModItems.LZXHXK.get()));

        for (ItemStack item : dailyConsumptionItems) {
            String itemId = getItemIdFromStack(item);
            itemQuantities.put(itemId, 1);
            leftButtonHovered.put(itemId + "_left", false);
            rightButtonHovered.put(itemId + "_right", false);
        }
    }

    private void initIndustrialGoodsItems() {
        industrialGoodsItems.add(new ItemStack(ModItems.YZ.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.TJ.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.ZPZS.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.BDZY.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.SRW.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.MNH.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.XXZY.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.ZDZS.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.XRGDLP.get()));
        industrialGoodsItems.add(new ItemStack(ModItems.XRGDTWQ.get()));

        for (ItemStack item : industrialGoodsItems) {
            String itemId = getItemIdFromStack(item);
            itemQuantities.put(itemId, 1);
            leftButtonHovered.put(itemId + "_left", false);
            rightButtonHovered.put(itemId + "_right", false);
        }
    }

    private void initCulturalHeritageItems() {
        culturalHeritageItems.add(new ItemStack(ModItems.JCXFPZ.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.QYLW.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.SMKWJ.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.LCHS.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.YRSWF.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.CLDSMP.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.XMS.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.MZXJ.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.WLSDSHGDGTZHT.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.SJPJ.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.MOTUOCHE.get()));
        culturalHeritageItems.add(new ItemStack(ModItems.GJZTQ.get()));

        for (ItemStack item : culturalHeritageItems) {
            String itemId = getItemIdFromStack(item);
            itemQuantities.put(itemId, 1);
            leftButtonHovered.put(itemId + "_left", false);
            rightButtonHovered.put(itemId + "_right", false);
        }
    }

    private void initFlexibleMarketItems() {
        flexibleMarketItems.add(new ItemStack(ModItems.BJLJMHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.YHKTKHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.JJZKGHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.SSKPZHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.YSHYMHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.TJPKFYZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.GDSPRHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.TSSXTHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.HSKZHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.XKSDHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.MDCJHZ.get()));
        flexibleMarketItems.add(new ItemStack(ModItems.XTJKHZ.get()));

        for (ItemStack item : flexibleMarketItems) {
            String itemId = getItemIdFromStack(item);
            itemQuantities.put(itemId, 1);
            leftButtonHovered.put(itemId + "_left", false);
            rightButtonHovered.put(itemId + "_right", false);
        }
    }

    private void updateSoldOutItems() {
        if (minecraft == null || minecraft.player == null) return;

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastSoldOutUpdateTime < SOLD_OUT_UPDATE_INTERVAL) {
            return;
        }
        lastSoldOutUpdateTime = currentTime;

        soldOutItems.clear();
        UUID playerId = minecraft.player.getUUID();

        for (ItemStack item : dailyConsumptionItems) {
            String itemId = getItemIdFromStack(item);

            int remainingQuota = getRemainingQuotaFromLocal(itemId);
            if (remainingQuota == 0) {
                soldOutItems.add(item);
                continue;
            }

            int stock = getStockFromLocal(itemId);
            if (stock == 0) {
                soldOutItems.add(item);
            }
        }

        for (ItemStack item : industrialGoodsItems) {
            String itemId = getItemIdFromStack(item);

            int remainingQuota = getRemainingQuotaFromLocal(itemId);
            if (remainingQuota == 0) {
                soldOutItems.add(item);
                continue;
            }

            int stock = getStockFromLocal(itemId);
            if (stock == 0) {
                soldOutItems.add(item);
            }
        }

        for (ItemStack item : culturalHeritageItems) {
            String itemId = getItemIdFromStack(item);

            int remainingQuota = getRemainingQuotaFromLocal(itemId);
            if (remainingQuota == 0) {
                soldOutItems.add(item);
                continue;
            }

            int stock = getStockFromLocal(itemId);
            if (stock == 0) {
                soldOutItems.add(item);
            }
        }

        for (ItemStack item : flexibleMarketItems) {
            String itemId = getItemIdFromStack(item);

            int stock = getStockFromLocal(itemId);
            if (stock == 0) {
                soldOutItems.add(item);
            }
        }
    }

    private boolean shouldShowInOriginalList(ItemStack item) {
        if (minecraft == null || minecraft.player == null) return true;

        String itemId = getItemIdFromStack(item);

        int stock = getStockFromLocal(itemId);
        if (stock == 0) {
            return false;
        }

        int remainingQuota = getRemainingQuotaFromLocal(itemId);
        if (remainingQuota == 0) {
            return false;
        }

        return true;
    }

    private String getRestoreTimeString(String itemId) {
        if (minecraft == null || minecraft.player == null) return "未知";

        UUID playerId = minecraft.player.getUUID();
        int[] limitRule = WorldDataInitializer.getItemLimitRule(itemId);
        if (limitRule == null) return "未知";

        int refreshType = limitRule[1];

        if (refreshType == WorldDataInitializer.REFRESH_ONCE) {
            return "不可恢复";
        }

        long remainingTicks = WorldDataInitializer.getRemainingGameTicks(playerId, itemId);

        if (remainingTicks <= 0) {
            return getRefreshTypeName(refreshType);
        }

        long gameDays = remainingTicks / 24000;
        long remainingAfterDays = remainingTicks % 24000;
        long gameHours = remainingAfterDays / 1000;
        long gameMinutes = (remainingAfterDays % 1000) * 60 / 1000;

        StringBuilder result = new StringBuilder();

        if (gameDays > 0) {
            result.append(gameDays).append("天");
        }
        if (gameHours > 0) {
            result.append(gameHours).append("小时");
        }
        if (gameMinutes > 0 || (gameDays == 0 && gameHours == 0)) {
            result.append(gameMinutes == 0 ? 1 : gameMinutes).append("分钟");
        }

        return result.toString();
    }

    private String getRefreshTypeName(int refreshType) {
        switch (refreshType) {
            case WorldDataInitializer.REFRESH_DAILY: return "每日刷新";
            case WorldDataInitializer.REFRESH_WEEKLY: return "每周刷新";
            case WorldDataInitializer.REFRESH_BIWEEKLY: return "每两天刷新";
            case WorldDataInitializer.REFRESH_THREE_DAYS: return "每三天刷新";
            case WorldDataInitializer.REFRESH_ONCE: return "不可恢复";
            default: return "未知";
        }
    }

    private String getItemChineseName(ItemStack itemStack) {
        if (itemStack.isEmpty()) return "";
        return itemStack.getHoverName().getString();
    }

    private String getItemIdFromStack(ItemStack itemStack) {
        if (itemStack.isEmpty()) return "";
        ResourceLocation registryName = itemStack.getItem().builtInRegistryHolder().key().location();
        String path = registryName.getPath();
        if (registryName.getNamespace().equals("examplemod") || registryName.getNamespace().equals("endfieldstore")) {
            return path;
        }
        return "";
    }

    private void updateRemainingQuota() {
        if (minecraft != null && minecraft.player != null) {
            cachedRemainingQuota = WorldDataInitializer.getDefaultFlexibleLimit();
            lastQuotaUpdateTime = System.currentTimeMillis();
        }
    }

    private String formatValue(long value) {
        if (value >= 10000) {
            double val = value / 10000.0;
            if (val == (long)val) {
                return (long)val + "万/" + "3000万";
            } else {
                return String.format("%.1f万/3000万", val);
            }
        } else {
            return value + "/3000万";
        }
    }

    private int getCurrentInputValue() {
        try {
            return Integer.parseInt(inputBoxText);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int getMaxInputValue() {
        int maxWithdraw = (int) Math.min(cachedValue, Integer.MAX_VALUE);
        int maxDeposit = getDispatchScrollCountInInventory();
        return Math.max(maxWithdraw, maxDeposit);
    }

    private int getDispatchScrollCountInInventory() {
        if (minecraft == null || minecraft.player == null) return 0;
        Player player = minecraft.player;
        ItemStack targetItem;
        if (regionType == REGION_WULING) {
            targetItem = new ItemStack(ModItems.WULING_DISPATCH_SCROLL.get());
        } else {
            targetItem = new ItemStack(ModItems.SIHAO_GUANDI_DISPATCH_SCROLL.get());
        }
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, targetItem)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void clampInputValueToMax() {
        int maxValue = getMaxInputValue();
        int currentValue = getCurrentInputValue();
        if (currentValue > maxValue && maxValue > 0) {
            inputBoxText = String.valueOf(maxValue);
        } else if (currentValue < 0) {
            inputBoxText = "0";
        }
    }

    private void setInputValue(int value) {
        int maxValue = getMaxInputValue();
        if (value > maxValue) {
            value = maxValue;
        }
        if (value < 0) {
            value = 0;
        }
        inputBoxText = String.valueOf(value);
        updateButtonEnabledState();
    }

    private void updateButtonEnabledState() {
        if (withdrawButton != null && depositButton != null) {
            int amount = getCurrentInputValue();
            boolean hasValidAmount = amount > 0;
            withdrawButton.active = hasValidAmount && cachedValue >= amount;
            depositButton.active = hasValidAmount && getDispatchScrollCountInInventory() >= amount;
        }
    }

    private void performWithdraw() {
        int amount = getCurrentInputValue();
        if (amount <= 0) {
            showNotification("请输入大于0的数量");
            return;
        }
        if (cachedValue < amount) {
            showNotification("调度券不足！当前只有 " + cachedValue + " 张");
            return;
        }
        if (isSinglePlayer) {
            Player player = minecraft.player;
            if (player == null) return;
            DispatchScrollSystem system = DispatchScrollSystem.getInstance();
            ItemStack scrollStack;
            if (regionType == REGION_WULING) {
                if (system.removeWuling(player, amount)) {
                    scrollStack = new ItemStack(ModItems.WULING_DISPATCH_SCROLL.get(), amount);
                    player.getInventory().add(scrollStack);
                    cachedValue = system.getWuling(player);
                    showNotification("成功取出 " + amount + " 张武陵调度券");
                } else {
                    showNotification("取出失败");
                }
            } else {
                if (system.removeSihao(player, amount)) {
                    scrollStack = new ItemStack(ModItems.SIHAO_GUANDI_DISPATCH_SCROLL.get(), amount);
                    player.getInventory().add(scrollStack);
                    cachedValue = system.getSihao(player);
                    showNotification("成功取出 " + amount + " 张四号谷地调度券");
                } else {
                    showNotification("取出失败");
                }
            }
        } else {
            int operationType = (regionType == REGION_WULING) ? 2 : 4;
            DispatchScrollOperationPacket packet = new DispatchScrollOperationPacket(playerId, operationType, amount);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
            cachedValue -= amount;
            showNotification("正在取出 " + amount + " 张调度券...");
        }
        updateButtonEnabledState();
        clampInputValueToMax();
    }

    private void performDeposit() {
        int amount = getCurrentInputValue();
        if (amount <= 0) {
            showNotification("请输入大于0的数量");
            return;
        }
        int inventoryCount = getDispatchScrollCountInInventory();
        if (inventoryCount < amount) {
            showNotification("背包中没有足够的调度券！当前背包有 " + inventoryCount + " 张");
            return;
        }
        if (isSinglePlayer) {
            Player player = minecraft.player;
            if (player == null) return;
            DispatchScrollSystem system = DispatchScrollSystem.getInstance();
            ItemStack scrollStack;
            int toRemove = amount;
            if (regionType == REGION_WULING) {
                scrollStack = new ItemStack(ModItems.WULING_DISPATCH_SCROLL.get());
                for (int i = 0; i < player.getInventory().getContainerSize() && toRemove > 0; i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (ItemStack.isSameItemSameComponents(stack, scrollStack)) {
                        int removeCount = Math.min(toRemove, stack.getCount());
                        stack.shrink(removeCount);
                        toRemove -= removeCount;
                    }
                }
                system.addWuling(player, amount);
                cachedValue = system.getWuling(player);
                showNotification("成功存入 " + amount + " 张武陵调度券");
            } else {
                scrollStack = new ItemStack(ModItems.SIHAO_GUANDI_DISPATCH_SCROLL.get());
                for (int i = 0; i < player.getInventory().getContainerSize() && toRemove > 0; i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (ItemStack.isSameItemSameComponents(stack, scrollStack)) {
                        int removeCount = Math.min(toRemove, stack.getCount());
                        stack.shrink(removeCount);
                        toRemove -= removeCount;
                    }
                }
                system.addSihao(player, amount);
                cachedValue = system.getSihao(player);
                showNotification("成功存入 " + amount + " 张四号谷地调度券");
            }
        } else {
            int operationType = (regionType == REGION_WULING) ? 1 : 3;
            DispatchScrollOperationPacket packet = new DispatchScrollOperationPacket(playerId, operationType, amount);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(packet);
            cachedValue += amount;
            showNotification("正在存入 " + amount + " 张调度券...");
        }
        updateButtonEnabledState();
        clampInputValueToMax();
    }

    @Override
    protected void init() {
        super.init();

        refreshLocalData();

        if (!isSinglePlayer) {
            requestDispatchData();
            requestResourceData();
        } else {
            if (minecraft != null && minecraft.player != null) {
                DispatchScrollSystem system = DispatchScrollSystem.getInstance();
                if (regionType == REGION_WULING) {
                    cachedValue = system.getWuling(minecraft.player);
                } else {
                    cachedValue = system.getSihao(minecraft.player);
                }
            }
        }

        updateRemainingQuota();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        Button closeButton = new Button(closeButtonX, closeButtonY, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.literal(""),
                button -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.setScreen(new ShopGUI(regionType));
                },
                (component) -> Component.literal("返回商店")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int backgroundColor = this.isHovered() ? 0xA0FFFFFF : 0x80FFFFFF;
                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = this.isHovered() ? 0xFFC0C0C0 : 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                String backspaceIcon = "←";
                int textWidth = minecraft.font.width(backspaceIcon);
                int textX = this.getX() + (this.width - textWidth) / 2;
                int textY = this.getY() + (this.height - 9) / 2;

                guiGraphics.drawString(minecraft.font, backspaceIcon, textX, textY, 0xFFFFFF, true);
            }
        };
        this.addRenderableWidget(closeButton);

        String[] tabNames = {"稳定需求物资", "弹性需求物资"};
        int tabY = guiY + 5 + 9 + 5;
        int tabX = guiX + 10;

        int[] tabWidths = new int[2];
        for (int i = 0; i < 2; i++) {
            tabWidths[i] = this.font.width(tabNames[i]) + 20;
        }

        for (int i = 0; i < 2; i++) {
            final int tabIndex = i;
            final String currentTabName = tabNames[i];
            int buttonX = tabX;
            if (i > 0) {
                for (int j = 0; j < i; j++) {
                    buttonX += tabWidths[j];
                }
            }

            Button tabButton = new Button(buttonX, tabY, tabWidths[i], 16,
                    Component.literal(currentTabName),
                    button -> {
                        selectedTab = currentTabName;
                        if (regionType == REGION_WULING) {
                            selectedTabWuling = currentTabName;
                        } else {
                            selectedTabSihao = currentTabName;
                        }
                        this.rebuildWidgets();
                        updateCurrentScrollPosition();
                        updateSoldOutItems();
                    },
                    (component) -> Component.literal("切换到" + currentTabName)) {

                @Override
                public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                    boolean isSelected = selectedTab.equals(currentTabName);
                    boolean isHovered = this.isHovered();

                    int backgroundColor;
                    if (isSelected) {
                        backgroundColor = 0xFF4A90E2;
                    } else if (isHovered) {
                        backgroundColor = 0xFFA0A0A0;
                    } else {
                        backgroundColor = 0xFFD0D0D0;
                    }

                    guiGraphics.fill(this.getX(), this.getY(),
                            this.getX() + this.width, this.getY() + this.height,
                            backgroundColor);

                    int borderColor = isSelected ? 0xFF2A70C0 : 0xFF808080;
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                    int textColor = isSelected ? 0xFFFFFF : 0x333333;
                    int textX = this.getX() + 5;
                    int textY = this.getY() + (this.height - 9) / 2;
                    guiGraphics.drawString(minecraft.font, currentTabName, textX, textY, textColor, false);
                }
            };
            this.addRenderableWidget(tabButton);
        }

        int elasticTabX = tabX + tabWidths[0];
        int elasticTabWidth = tabWidths[1];

        int controlPanelX = elasticTabX + elasticTabWidth + 10;
        int controlPanelY = tabY;
        int controlHeight = 16;

        inputBoxX = controlPanelX;
        inputBoxY = controlPanelY;
        inputBoxWidth = INPUT_BOX_WIDTH;
        inputBoxHeight = controlHeight;

        String withdrawText = "取出";
        int withdrawWidth = this.font.width(withdrawText) + 8;

        withdrawButton = new Button(0, 0, withdrawWidth, controlHeight,
                Component.literal(withdrawText),
                button -> performWithdraw(),
                (component) -> Component.literal("取出调度券")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                boolean isHovered = this.isHovered();
                boolean isEnabled = this.active;

                int backgroundColor;
                if (!isEnabled) {
                    backgroundColor = 0xFF666666;
                } else if (isHovered) {
                    backgroundColor = 0xFF4A90E2;
                } else {
                    backgroundColor = 0xFFD0D0D0;
                }

                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = isHovered && isEnabled ? 0xFF2A70C0 : 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textColor = !isEnabled ? 0x888888 : (isHovered ? 0xFFFFFF : 0x333333);
                int textX = this.getX() + (this.width - minecraft.font.width(withdrawText)) / 2;
                int textY = this.getY() + (this.height - 9) / 2;
                guiGraphics.drawString(minecraft.font, withdrawText, textX, textY, textColor, false);
            }
        };
        this.addRenderableWidget(withdrawButton);

        String depositText = "存入";
        int depositWidth = this.font.width(depositText) + 8;

        depositButton = new Button(0, 0, depositWidth, controlHeight,
                Component.literal(depositText),
                button -> performDeposit(),
                (component) -> Component.literal("存入调度券")) {

            @Override
            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                boolean isHovered = this.isHovered();
                boolean isEnabled = this.active;

                int backgroundColor;
                if (!isEnabled) {
                    backgroundColor = 0xFF666666;
                } else if (isHovered) {
                    backgroundColor = 0xFF4A90E2;
                } else {
                    backgroundColor = 0xFFD0D0D0;
                }

                guiGraphics.fill(this.getX(), this.getY(),
                        this.getX() + this.width, this.getY() + this.height,
                        backgroundColor);

                int borderColor = isHovered && isEnabled ? 0xFF2A70C0 : 0xFF808080;
                guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                int textColor = !isEnabled ? 0x888888 : (isHovered ? 0xFFFFFF : 0x333333);
                int textX = this.getX() + (this.width - minecraft.font.width(depositText)) / 2;
                int textY = this.getY() + (this.height - 9) / 2;
                guiGraphics.drawString(minecraft.font, depositText, textX, textY, textColor, false);
            }
        };
        this.addRenderableWidget(depositButton);

        updateButtonPositions();
        clampInputValueToMax();
        updateButtonEnabledState();
    }

    private void updateButtonPositions() {
        if (withdrawButton != null) {
            withdrawButton.setX(inputBoxX + inputBoxWidth + BUTTON_SPACING);
            withdrawButton.setY(inputBoxY);
        }
        if (depositButton != null) {
            depositButton.setX(inputBoxX + inputBoxWidth + BUTTON_SPACING + withdrawButton.getWidth() + BUTTON_SPACING);
            depositButton.setY(inputBoxY);
        }
    }

    @Override
    public void onClose() {
        super.onClose();
    }

    private void updateCurrentScrollPosition() {
        if (isStableDemand()) {
            if (selectedButtonIndex == 0) {
                currentScrollPosition = dailyScrollPosition;
            } else if (selectedButtonIndex == 1) {
                currentScrollPosition = industrialScrollPosition;
            } else if (selectedButtonIndex == 2) {
                currentScrollPosition = culturalScrollPosition;
            } else if (selectedButtonIndex == 3) {
                currentScrollPosition = soldOutScrollPosition;
            }
        } else if (isFlexibleDemand()) {
            currentScrollPosition = flexibleScrollPosition;
        }
    }

    private void saveCurrentScrollPosition() {
        if (isStableDemand()) {
            if (selectedButtonIndex == 0) {
                dailyScrollPosition = currentScrollPosition;
            } else if (selectedButtonIndex == 1) {
                industrialScrollPosition = currentScrollPosition;
            } else if (selectedButtonIndex == 2) {
                culturalScrollPosition = currentScrollPosition;
            } else if (selectedButtonIndex == 3) {
                soldOutScrollPosition = currentScrollPosition;
            }
        } else if (isFlexibleDemand()) {
            flexibleScrollPosition = currentScrollPosition;
        }
    }

    private boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        String displayText;
        if (isSinglePlayer) {
            displayText = formatValue(cachedValue);
        } else {
            if (cachedValue == 0 && !hasRequestedDispatch) {
                displayText = "加载中.../3000万";
            } else {
                displayText = formatValue(cachedValue);
            }
        }

        if (System.currentTimeMillis() - lastQuotaUpdateTime > 2000) {
            updateRemainingQuota();
        }

        updateSoldOutItems();

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.fill(0, 0, this.width, this.height, 0x88000000);
        RenderSystem.disableBlend();

        RenderSystem.enableBlend();
        guiGraphics.blit(BACKGROUND_TEXTURE, guiX, guiY,
                GUI_WIDTH, GUI_HEIGHT,
                0, 0, GUI_WIDTH, GUI_HEIGHT,
                GUI_WIDTH, GUI_HEIGHT);
        RenderSystem.disableBlend();

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        String topLeftText = "//地区建设 /" + regionDisplayName + "物资调研";
        int topLeftTextX = guiX + 5;
        int topLeftTextY = guiY + 5;
        guiGraphics.drawString(this.font, topLeftText, topLeftTextX, topLeftTextY, 0xFFFFFF, true);

        int textWidth = this.font.width(displayText);
        int textY = closeButtonY + (CLOSE_BUTTON_SIZE - 9) / 2;
        int textX = closeButtonX - textWidth - SPACING;

        int iconX = textX - ICON_SIZE - SPACING;
        int iconY = closeButtonY + (CLOSE_BUTTON_SIZE - ICON_SIZE) / 2;

        RenderSystem.enableBlend();
        guiGraphics.blit(currentIcon, iconX, iconY,
                ICON_SIZE, ICON_SIZE,
                0, 0, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE);

        guiGraphics.drawString(this.font, displayText, textX, textY, 0xFFFFFF, true);
        RenderSystem.disableBlend();

        int tabY = guiY + 5 + 9 + 5;
        int tabHeight = 16;

        int squareStartY = tabY + tabHeight + 5;
        int squareX = guiX + 5;
        int squareSpacing = 10;

        String[] squareTexts = {"💧", "🔩", "💎", "⬛"};
        String arrowSymbol = "↙";

        boolean isStableDemand = "稳定需求物资".equals(selectedTab);
        boolean isFlexibleDemand = "弹性需求物资".equals(selectedTab);

        guiGraphics.fill(inputBoxX, inputBoxY, inputBoxX + inputBoxWidth, inputBoxY + inputBoxHeight, 0xFF333333);
        guiGraphics.renderOutline(inputBoxX, inputBoxY, inputBoxWidth, inputBoxHeight, 0xFFFFFFFF);

        String displayInputText = inputBoxText;
        int inputTextX = inputBoxX + 2;
        int inputTextY = inputBoxY + (inputBoxHeight - 9) / 2;
        guiGraphics.drawString(this.font, displayInputText, inputTextX, inputTextY, 0xFFFFFF, true);

        if (isInputBoxFocused && (System.currentTimeMillis() / 500 % 2 == 0)) {
            int cursorX = inputTextX + this.font.width(displayInputText);
            guiGraphics.fill(cursorX, inputTextY, cursorX + 1, inputTextY + 9, 0xFFFFFF);
        }

        updateButtonPositions();
        updateButtonEnabledState();

        if (isStableDemand) {
            for (int i = 0; i < 4; i++) {
                final int buttonIndex = i;
                final String buttonSymbol = squareTexts[i];
                final String buttonTitle = stablePageTitles[i];
                int squareY = squareStartY + i * (SQUARE_BUTTON_SIZE + squareSpacing);

                Button squareButton = new Button(squareX, squareY, SQUARE_BUTTON_SIZE, SQUARE_BUTTON_SIZE,
                        Component.literal(buttonSymbol),
                        button -> {
                            saveCurrentScrollPosition();
                            selectedButtonIndex = buttonIndex;
                            updateCurrentScrollPosition();
                        },
                        (component) -> Component.literal("点击" + buttonTitle)) {

                    @Override
                    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                        boolean isHovered = this.isHovered();
                        boolean isSelected = (selectedButtonIndex == buttonIndex);

                        int backgroundColor;
                        if (isSelected) {
                            backgroundColor = 0xFF4A90E2;
                        } else if (isHovered) {
                            backgroundColor = 0xFFE0E0E0;
                        } else {
                            backgroundColor = 0xFFFFFFFF;
                        }

                        guiGraphics.fill(this.getX(), this.getY(),
                                this.getX() + this.width, this.getY() + this.height,
                                backgroundColor);

                        int borderColor;
                        if (isSelected) {
                            borderColor = 0xFF2A70C0;
                        } else if (isHovered) {
                            borderColor = 0xFFC0C0C0;
                        } else {
                            borderColor = 0xFF808080;
                        }
                        guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                        int textColor = isSelected ? 0xFFFFFF : 0x333333;
                        int textWidth = minecraft.font.width(buttonSymbol);
                        int textX = this.getX() + (this.width - textWidth) / 2;
                        int textY = this.getY() + (this.height - 9) / 2;
                        guiGraphics.drawString(minecraft.font, buttonSymbol, textX, textY, textColor, false);
                    }
                };
                this.addRenderableWidget(squareButton);
            }

            String pageTitle = stablePageTitles[selectedButtonIndex];

            int titleX = squareX + SQUARE_BUTTON_SIZE + TEXT_SPACING;
            int titleY = tabY + tabHeight + TEXT_SPACING + 9 + 2;

            guiGraphics.drawString(this.font, pageTitle, titleX, titleY, 0xFFFFFF, true);

            int titleWidth = this.font.width(pageTitle);
            lineEndX = guiX + GUI_WIDTH - 10;
            int lineStartX = titleX + titleWidth + LINE_OFFSET;
            int lineCenterY = titleY + 4;
            lineY = lineCenterY - LINE_HEIGHT / 2;

            guiGraphics.fill(lineStartX, lineY, lineEndX, lineY + LINE_HEIGHT, 0xFF808080);

            itemsStartX = squareX + SQUARE_BUTTON_SIZE + ITEM_START_OFFSET;
            itemsStartY = titleY + ITEM_TOP_OFFSET + 9;

            int endX = lineEndX - ITEM_RIGHT_OFFSET;
            int availableWidth = endX - itemsStartX;
            itemSize = (availableWidth - (ITEMS_PER_ROW - 1) * ITEM_SPACING) / ITEMS_PER_ROW;
            if (itemSize < 16) itemSize = 16;

            itemScrollAreaTop = lineY + SCROLLBAR_AREA_TOP_OFFSET;
            itemScrollAreaBottom = guiY + GUI_HEIGHT - 15;
            itemScrollAreaHeight = itemScrollAreaBottom - itemScrollAreaTop;
            itemScrollBarX = lineEndX + SCROLLBAR_HORIZONTAL_OFFSET;

            if (selectedButtonIndex == 0) {
                List<ItemStack> displayItems = new ArrayList<>();
                for (ItemStack item : dailyConsumptionItems) {
                    if (shouldShowInOriginalList(item)) {
                        displayItems.add(item);
                    }
                }
                totalRows = (displayItems.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
                int itemTotalHeight = totalRows * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET);
                itemTotalContentHeight = itemTotalHeight + BOTTOM_MARGIN;
                renderItemsWithScroll(guiGraphics, displayItems, false, mouseX, mouseY);
            } else if (selectedButtonIndex == 1) {
                List<ItemStack> displayItems = new ArrayList<>();
                for (ItemStack item : industrialGoodsItems) {
                    if (shouldShowInOriginalList(item)) {
                        displayItems.add(item);
                    }
                }
                totalRows = (displayItems.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
                int itemTotalHeight = totalRows * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET);
                itemTotalContentHeight = itemTotalHeight + BOTTOM_MARGIN;
                renderItemsWithScroll(guiGraphics, displayItems, false, mouseX, mouseY);
            } else if (selectedButtonIndex == 2) {
                List<ItemStack> displayItems = new ArrayList<>();
                for (ItemStack item : culturalHeritageItems) {
                    if (shouldShowInOriginalList(item)) {
                        displayItems.add(item);
                    }
                }
                totalRows = (displayItems.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
                int itemTotalHeight = totalRows * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET);
                itemTotalContentHeight = itemTotalHeight + BOTTOM_MARGIN;
                renderItemsWithScroll(guiGraphics, displayItems, false, mouseX, mouseY);
            } else if (selectedButtonIndex == 3) {
                if (soldOutItems.isEmpty()) {
                    String soldOutText = "暂无已售罄物品";
                    int soldOutTextX = itemsStartX;
                    int soldOutTextY = itemsStartY;
                    guiGraphics.drawString(this.font, soldOutText, soldOutTextX, soldOutTextY, 0xFFFFFF, true);
                    itemTotalContentHeight = 0;
                } else {
                    totalRows = (soldOutItems.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
                    int itemTotalHeight = totalRows * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET);
                    itemTotalContentHeight = itemTotalHeight + BOTTOM_MARGIN;
                    renderSoldOutItemsWithScroll(guiGraphics, soldOutItems, mouseX, mouseY);
                }
            }

            if (itemTotalContentHeight > 0) {
                drawItemScrollbar(guiGraphics, mouseX, mouseY);
            }

        } else if (isFlexibleDemand) {
            int arrowY = squareStartY;

            Button arrowButton = new Button(squareX, arrowY, SQUARE_BUTTON_SIZE, SQUARE_BUTTON_SIZE,
                    Component.literal(arrowSymbol),
                    button -> {
                    },
                    (component) -> Component.literal("箭头按钮")) {

                @Override
                public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                    boolean isHovered = this.isHovered();

                    int backgroundColor = 0xFF4A90E2;
                    guiGraphics.fill(this.getX(), this.getY(),
                            this.getX() + this.width, this.getY() + this.height,
                            backgroundColor);

                    int borderColor = 0xFF2A70C0;
                    guiGraphics.renderOutline(this.getX(), this.getY(), this.width, this.height, borderColor);

                    int textColor = 0xFFFFFF;
                    String btnText = this.getMessage().getString();
                    int textWidth = minecraft.font.width(btnText);
                    int textX = this.getX() + (this.width - textWidth) / 2;
                    int textY = this.getY() + (this.height - 9) / 2;
                    guiGraphics.drawString(minecraft.font, btnText, textX, textY, textColor, false);
                }
            };
            this.addRenderableWidget(arrowButton);

            int quotaTextX = squareX + SQUARE_BUTTON_SIZE + TEXT_SPACING;
            int quotaTextY = tabY + tabHeight + TEXT_SPACING;

            String quotaText = "剩余可购买数量: " + cachedRemainingQuota + "/" + WorldDataInitializer.getDefaultFlexibleLimit();
            guiGraphics.drawString(this.font, quotaText, quotaTextX, quotaTextY, 0xFFFFFF, true);

            String marketText = "市场";
            int marketTextX = quotaTextX;
            int marketTextY = quotaTextY + 9 + 2;

            guiGraphics.drawString(this.font, marketText, marketTextX, marketTextY, 0xFFFFFF, true);

            int marketTextWidth = this.font.width(marketText);
            lineEndX = guiX + GUI_WIDTH - 10;
            int lineStartX = marketTextX + marketTextWidth + LINE_OFFSET;
            int lineCenterY = marketTextY + 4;
            lineY = lineCenterY - LINE_HEIGHT / 2;

            guiGraphics.fill(lineStartX, lineY, lineEndX, lineY + LINE_HEIGHT, 0xFF808080);

            itemsStartX = squareX + SQUARE_BUTTON_SIZE + ITEM_START_OFFSET;
            itemsStartY = marketTextY + 9 + 5;

            int endX = lineEndX - ITEM_RIGHT_OFFSET;
            int availableWidth = endX - itemsStartX;
            itemSize = (availableWidth - (ITEMS_PER_ROW - 1) * ITEM_SPACING) / ITEMS_PER_ROW;
            if (itemSize < 16) itemSize = 16;

            itemScrollAreaTop = lineY + SCROLLBAR_AREA_TOP_OFFSET;
            itemScrollAreaBottom = guiY + GUI_HEIGHT - 15;
            itemScrollAreaHeight = itemScrollAreaBottom - itemScrollAreaTop;
            itemScrollBarX = lineEndX + SCROLLBAR_HORIZONTAL_OFFSET;

            List<ItemStack> displayItems = new ArrayList<>();
            for (ItemStack item : flexibleMarketItems) {
                if (shouldShowInOriginalList(item)) {
                    displayItems.add(item);
                }
            }

            totalRows = (displayItems.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
            int itemTotalHeight = totalRows * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET);
            itemTotalContentHeight = itemTotalHeight + BOTTOM_MARGIN;

            renderItemsWithScroll(guiGraphics, displayItems, true, mouseX, mouseY);

            if (itemTotalContentHeight > 0) {
                drawItemScrollbar(guiGraphics, mouseX, mouseY);
            }
        }

        renderNotification(guiGraphics);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderItemsWithScroll(GuiGraphics guiGraphics, List<ItemStack> items, boolean showMultiplier, int mouseX, int mouseY) {
        if (items.isEmpty()) return;

        int contentScrollRange = itemTotalContentHeight - itemScrollAreaHeight;
        int scrollOffset = (int)(currentScrollPosition * contentScrollRange);

        guiGraphics.enableScissor(itemsStartX, itemScrollAreaTop,
                itemScrollBarX - ITEM_RIGHT_OFFSET, itemScrollAreaBottom);

        for (int i = 0; i < items.size(); i++) {
            int row = i / ITEMS_PER_ROW;
            int col = i % ITEMS_PER_ROW;

            int itemX = itemsStartX + col * (itemSize + ITEM_SPACING);
            int itemY = itemsStartY + row * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET) - scrollOffset;

            if (itemY + itemSize + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET > itemScrollAreaTop &&
                    itemY < itemScrollAreaBottom) {
                renderItemSlot(guiGraphics, itemX, itemY, items.get(i), showMultiplier, mouseX, mouseY);
            }
        }

        guiGraphics.disableScissor();
    }

    private void renderSoldOutItemsWithScroll(GuiGraphics guiGraphics, List<ItemStack> items, int mouseX, int mouseY) {
        if (items.isEmpty()) return;

        int contentScrollRange = itemTotalContentHeight - itemScrollAreaHeight;
        int scrollOffset = (int)(currentScrollPosition * contentScrollRange);

        guiGraphics.enableScissor(itemsStartX, itemScrollAreaTop,
                itemScrollBarX - ITEM_RIGHT_OFFSET, itemScrollAreaBottom);

        for (int i = 0; i < items.size(); i++) {
            int row = i / ITEMS_PER_ROW;
            int col = i % ITEMS_PER_ROW;

            int itemX = itemsStartX + col * (itemSize + ITEM_SPACING);
            int itemY = itemsStartY + row * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET) - scrollOffset;

            if (itemY + itemSize + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET > itemScrollAreaTop &&
                    itemY < itemScrollAreaBottom) {
                renderSoldOutItemSlot(guiGraphics, itemX, itemY, items.get(i));
            }
        }

        guiGraphics.disableScissor();
    }

    private void drawItemScrollbar(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (itemTotalContentHeight <= itemScrollAreaHeight) return;

        guiGraphics.fill(itemScrollBarX, itemScrollAreaTop,
                itemScrollBarX + SCROLLBAR_WIDTH, itemScrollAreaBottom,
                0xFF808080);

        int sliderHeight = SCROLLBAR_KNOB_HEIGHT;
        int sliderMoveRange = itemScrollAreaHeight - sliderHeight;
        int sliderY = itemScrollAreaTop + (int)(currentScrollPosition * sliderMoveRange);

        if (sliderY < itemScrollAreaTop) sliderY = itemScrollAreaTop;
        if (sliderY > itemScrollAreaBottom - sliderHeight) sliderY = itemScrollAreaBottom - sliderHeight;

        int knobX = itemScrollBarX - (SCROLLBAR_KNOB_WIDTH - SCROLLBAR_WIDTH) / 2;
        guiGraphics.fill(knobX, sliderY,
                knobX + SCROLLBAR_KNOB_WIDTH, sliderY + sliderHeight,
                0xFFC0C0C0);

        if (isItemDragging) {
            double mouseRelativeY = mouseY - itemScrollAreaTop - sliderHeight / 2;

            if (mouseRelativeY < 0) mouseRelativeY = 0;
            if (mouseRelativeY > sliderMoveRange) mouseRelativeY = sliderMoveRange;

            currentScrollPosition = (float)(mouseRelativeY / sliderMoveRange);

            if (currentScrollPosition < 0) currentScrollPosition = 0;
            if (currentScrollPosition > 1) currentScrollPosition = 1;

            saveCurrentScrollPosition();

            sliderY = itemScrollAreaTop + (int)(currentScrollPosition * sliderMoveRange);

            guiGraphics.fill(knobX, sliderY,
                    knobX + SCROLLBAR_KNOB_WIDTH, sliderY + sliderHeight,
                    0xFFC0C0C0);
        }
    }

    private void renderItemSlot(GuiGraphics guiGraphics, int slotX, int slotY, ItemStack itemStack, boolean showMultiplier, int mouseX, int mouseY) {
        RenderSystem.enableBlend();

        guiGraphics.blit(ITEM_BACKGROUND_TEXTURE, slotX, slotY,
                itemSize, itemSize,
                0, 0,
                60, 60,
                60, 60);

        guiGraphics.renderOutline(slotX, slotY, itemSize, itemSize, 0xFFFFFFFF);

        String itemId = getItemIdFromStack(itemStack);

        int price;
        if (showMultiplier && minecraft.player != null) {
            price = getActualPrice(itemId);
        } else {
            price = getItemPrice(itemId);
        }

        String priceText;
        if (price >= 10000) {
            int wan = price / 10000;
            int remainder = price % 10000;

            if (remainder == 0) {
                priceText = wan + "万";
            } else {
                int decimal = (remainder * 100) / 10000;
                if (decimal == 0) {
                    priceText = wan + "万";
                } else {
                    String decimalStr = String.valueOf(decimal);
                    if (decimalStr.endsWith("0")) {
                        decimalStr = decimalStr.substring(0, decimalStr.length() - 1);
                    }
                    priceText = wan + "." + decimalStr + "万";
                }
            }
        } else {
            priceText = String.valueOf(price);
        }

        int priceX = slotX + (itemSize - minecraft.font.width(priceText)) / 2;
        int priceY = slotY + PRICE_TOP_OFFSET;

        int darkGray = 0x555555;
        guiGraphics.drawString(minecraft.font, priceText, priceX, priceY, darkGray, false);

        if (showMultiplier && minecraft.player != null) {
            double multiplier = getMultiplier(itemId);

            if (multiplier != 0) {
                String arrowSymbol;
                int color;
                if (multiplier > 0) {
                    arrowSymbol = "↑";
                    color = 0xFF5555;
                } else {
                    arrowSymbol = "↓";
                    color = 0x55FF55;
                }

                String percentText;
                if (multiplier >= 0) {
                    percentText = String.format("+%.1f%%", multiplier * 100);
                } else {
                    percentText = String.format("%.1f%%", multiplier * 100);
                }

                int multiplierY = slotY + MULTIPLIER_TOP_OFFSET;

                guiGraphics.pose().pushPose();

                float scale = 0.5f;
                guiGraphics.pose().scale(scale, scale, 1.0f);

                int scaledX = (int)(slotX / scale);
                int scaledItemSize = (int)(itemSize / scale);
                int scaledMultiplierY = (int)(multiplierY / scale);

                String multiplierText = arrowSymbol + percentText;
                int totalWidth = minecraft.font.width(multiplierText);

                int scaledRightX = scaledX + scaledItemSize - (int)(RIGHT_MARGIN / scale);
                int scaledTextX = scaledRightX - totalWidth;

                guiGraphics.drawString(minecraft.font, multiplierText, scaledTextX, scaledMultiplierY, color, false);

                guiGraphics.pose().popPose();
            }
        }

        if (!itemStack.isEmpty()) {
            int iconX = slotX + (itemSize - 16) / 2;
            int iconY = slotY + (itemSize - 16) / 2;
            guiGraphics.renderItem(itemStack, iconX, iconY);
            guiGraphics.renderItemDecorations(minecraft.font, itemStack, iconX, iconY);
        }

        RenderSystem.disableBlend();

        String itemName = itemStack.getHoverName().getString();

        int textSlotX = slotX;
        int textSlotY = slotY + itemSize + TEXT_OFFSET;
        int textWidth = itemSize;

        guiGraphics.fill(textSlotX, textSlotY, textSlotX + textWidth, textSlotY + TEXT_BACKGROUND_HEIGHT, 0xFF4A4A4A);

        RenderSystem.enableBlend();
        guiGraphics.pose().pushPose();

        float nameScale = 0.5f;
        guiGraphics.pose().scale(nameScale, nameScale, 1.0f);

        int scaledX = (int)((textSlotX) / nameScale);
        int scaledY = (int)((textSlotY) / nameScale);
        int scaledTextWidth = (int)(textWidth / nameScale);
        int scaledBgHeight = (int)(TEXT_BACKGROUND_HEIGHT / nameScale);

        int nameWidth = minecraft.font.width(itemName);
        int scaledNameX = scaledX + (scaledTextWidth - nameWidth) / 2;
        int scaledNameY = scaledY + (scaledBgHeight - 9) / 2;

        if (nameWidth > scaledTextWidth) {
            String truncatedName = minecraft.font.plainSubstrByWidth(itemName, scaledTextWidth - 4) + "...";
            guiGraphics.drawString(minecraft.font, truncatedName, scaledNameX, scaledNameY, 0xFFFFFF, false);
        } else {
            guiGraphics.drawString(minecraft.font, itemName, scaledNameX, scaledNameY, 0xFFFFFF, false);
        }

        guiGraphics.pose().popPose();
        RenderSystem.disableBlend();

        int controlY = slotY + itemSize - 9 - QUANTITY_CONTROL_Y_OFFSET;

        int quantity = itemQuantities.getOrDefault(itemId, 1);
        String quantityText = String.valueOf(quantity);

        int leftBracketX = slotX + TEXT_PADDING;
        int rightBracketX = slotX + itemSize - TEXT_PADDING - minecraft.font.width(">");
        int numberX = slotX + (itemSize - minecraft.font.width(quantityText)) / 2;

        if (!showMultiplier && selectedButtonIndex != 3) {
            int limitAmount = localLimitRules.getOrDefault(itemId, 99);
            String limitText = String.valueOf(limitAmount);

            int limitTextX = slotX + itemSize - TEXT_PADDING - minecraft.font.width(limitText);
            int limitTextY = controlY - 9 - LIMIT_TEXT_OFFSET;

            guiGraphics.drawString(minecraft.font, limitText, limitTextX, limitTextY, darkGray, false);
        }

        boolean leftHovered = mouseX >= leftBracketX && mouseX < leftBracketX + minecraft.font.width("<") &&
                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT;
        boolean rightHovered = mouseX >= rightBracketX && mouseX < rightBracketX + minecraft.font.width(">") &&
                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT;
        boolean numberHovered = mouseX >= numberX && mouseX < numberX + minecraft.font.width(quantityText) &&
                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT;

        leftButtonHovered.put(itemId + "_left", leftHovered);
        rightButtonHovered.put(itemId + "_right", rightHovered);

        int leftColor = leftHovered ? 0xFFFFAA00 : 0xFFFFFFFF;
        int rightColor = rightHovered ? 0xFFFFAA00 : 0xFFFFFFFF;
        int numberColor = numberHovered ? 0xFFFFAA00 : 0xFFFFFFFF;

        guiGraphics.drawString(minecraft.font, "<", leftBracketX, controlY, leftColor, false);
        guiGraphics.drawString(minecraft.font, quantityText, numberX, controlY, numberColor, false);
        guiGraphics.drawString(minecraft.font, ">", rightBracketX, controlY, rightColor, false);
    }

    private void renderSoldOutItemSlot(GuiGraphics guiGraphics, int slotX, int slotY, ItemStack itemStack) {
        RenderSystem.enableBlend();

        guiGraphics.blit(ITEM_BACKGROUND_TEXTURE, slotX, slotY,
                itemSize, itemSize,
                0, 0,
                60, 60,
                60, 60);

        guiGraphics.renderOutline(slotX, slotY, itemSize, itemSize, 0xFFFFFFFF);

        String itemId = getItemIdFromStack(itemStack);

        if (!itemStack.isEmpty()) {
            int iconX = slotX + (itemSize - 16) / 2;
            int iconY = slotY + (itemSize - 16) / 2;
            guiGraphics.renderItem(itemStack, iconX, iconY);
            guiGraphics.renderItemDecorations(minecraft.font, itemStack, iconX, iconY);
        }

        RenderSystem.disableBlend();

        String itemName = itemStack.getHoverName().getString();

        int textSlotX = slotX;
        int textSlotY = slotY + itemSize + TEXT_OFFSET;
        int textWidth = itemSize;

        guiGraphics.fill(textSlotX, textSlotY, textSlotX + textWidth, textSlotY + TEXT_BACKGROUND_HEIGHT, 0xFF4A4A4A);

        RenderSystem.enableBlend();
        guiGraphics.pose().pushPose();

        float nameScale = 0.5f;
        guiGraphics.pose().scale(nameScale, nameScale, 1.0f);

        int scaledX = (int)((textSlotX) / nameScale);
        int scaledY = (int)((textSlotY) / nameScale);
        int scaledTextWidth = (int)(textWidth / nameScale);
        int scaledBgHeight = (int)(TEXT_BACKGROUND_HEIGHT / nameScale);

        int nameWidth = minecraft.font.width(itemName);
        int scaledNameX = scaledX + (scaledTextWidth - nameWidth) / 2;
        int scaledNameY = scaledY + (scaledBgHeight - 9) / 2;

        if (nameWidth > scaledTextWidth) {
            String truncatedName = minecraft.font.plainSubstrByWidth(itemName, scaledTextWidth - 4) + "...";
            guiGraphics.drawString(minecraft.font, truncatedName, scaledNameX, scaledNameY, 0xFFFFFF, false);
        } else {
            guiGraphics.drawString(minecraft.font, itemName, scaledNameX, scaledNameY, 0xFFFFFF, false);
        }

        guiGraphics.pose().popPose();
        RenderSystem.disableBlend();

        int restoreY = slotY + itemSize - 9 - RESTORE_TIME_Y_OFFSET;
        String restoreTime = getRestoreTimeString(itemId);

        RenderSystem.enableBlend();
        guiGraphics.pose().pushPose();

        float restoreScale = 0.5f;
        guiGraphics.pose().scale(restoreScale, restoreScale, 1.0f);

        int scaledRestoreX = (int)(slotX / restoreScale);
        int scaledRestoreY = (int)(restoreY / restoreScale);
        int scaledItemSize = (int)(itemSize / restoreScale);

        int restoreWidth = minecraft.font.width(restoreTime);
        int scaledRestoreCenterX = scaledRestoreX + (scaledItemSize - restoreWidth) / 2;

        int darkGray = 0x555555;
        guiGraphics.drawString(minecraft.font, restoreTime, scaledRestoreCenterX, scaledRestoreY, darkGray, false);

        guiGraphics.pose().popPose();
        RenderSystem.disableBlend();
    }

    private void renderNotification(GuiGraphics guiGraphics) {
        if (!notificationActive) return;

        long currentTime = System.currentTimeMillis();
        long elapsedTime = currentTime - notificationStartTime;

        if (elapsedTime > NOTIFICATION_DURATION) {
            notificationActive = false;
            return;
        }

        int alpha = 255;
        if (elapsedTime > NOTIFICATION_DURATION - NOTIFICATION_FADE_DURATION) {
            float fadeProgress = (float)(elapsedTime - (NOTIFICATION_DURATION - NOTIFICATION_FADE_DURATION)) / NOTIFICATION_FADE_DURATION;
            alpha = (int)(255 * (1 - fadeProgress));
        }

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int notifX = guiX + (GUI_WIDTH - NOTIFICATION_WIDTH) / 2;
        int notifY = guiY - NOTIFICATION_HEIGHT - NOTIFICATION_Y_OFFSET;

        int bgColor = (alpha << 24) | 0x333333;
        int borderColor = (alpha << 24) | 0xFFFFFF;

        guiGraphics.fill(notifX, notifY, notifX + NOTIFICATION_WIDTH, notifY + NOTIFICATION_HEIGHT, bgColor);
        guiGraphics.renderOutline(notifX, notifY, NOTIFICATION_WIDTH, NOTIFICATION_HEIGHT, borderColor);

        int textColor = (alpha << 24) | 0xFFFFFF;
        int textX = notifX + (NOTIFICATION_WIDTH - minecraft.font.width(notificationMessage)) / 2;
        int textY = notifY + (NOTIFICATION_HEIGHT - 9) / 2;
        guiGraphics.drawString(minecraft.font, notificationMessage, textX, textY, textColor, false);
    }

    private boolean performPurchase(String itemId, int quantity, int price, boolean isWuling) {
        if (minecraft == null || minecraft.player == null) return false;

        Player player = minecraft.player;

        long currentScrolls;
        String scrollName;
        int updateType;

        if (regionType == REGION_WULING) {
            scrollName = "武陵调度卷";
            updateType = 1;
            if (isSinglePlayer) {
                DispatchScrollSystem system = DispatchScrollSystem.getInstance();
                currentScrolls = system.getWuling(player);
            } else {
                currentScrolls = cachedValue;
            }
        } else {
            scrollName = "四号谷地调度卷";
            updateType = 3;
            if (isSinglePlayer) {
                DispatchScrollSystem system = DispatchScrollSystem.getInstance();
                currentScrolls = system.getSihao(player);
            } else {
                currentScrolls = cachedValue;
            }
        }

        int totalCost = price * quantity;

        if (currentScrolls < totalCost) {
            showNotification(scrollName + "不足！需要 " + totalCost + " " + scrollName + "，当前只有 " + currentScrolls + " " + scrollName);
            return false;
        }

        UUID playerId = player.getUUID();

        int stock = getStockFromLocal(itemId);
        if (stock != -1 && stock < quantity) {
            showNotification("库存不足！当前库存: " + stock + "，需要: " + quantity);
            return false;
        }

        int remainingQuota = getRemainingQuotaFromLocal(itemId);
        if (remainingQuota < quantity) {
            showNotification("超过限购数量！最多还能购买 " + remainingQuota + " 个");
            return false;
        }

        if (isSinglePlayer) {
            DispatchScrollSystem system = DispatchScrollSystem.getInstance();
            boolean success;
            if (regionType == REGION_WULING) {
                success = system.removeWuling(player, totalCost);
            } else {
                success = system.removeSihao(player, totalCost);
            }
            if (!success) {
                showNotification("购买失败！");
                return false;
            }

            WorldDataInitializer.recordItemPurchase(playerId, itemId, quantity);

            updateLocalPurchased(itemId, quantity);

            if (regionType == REGION_WULING) {
                cachedValue = system.getWuling(player);
            } else {
                cachedValue = system.getSihao(player);
            }
        } else {
            DispatchDataUpdatePacket dispatchPacket = new DispatchDataUpdatePacket(playerId, updateType, totalCost);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(dispatchPacket);

            cachedValue = currentScrolls - totalCost;

            WorldDataInitializer.recordItemPurchase(playerId, itemId, quantity);

            ResourceDataUpdatePacket updatePacket = new ResourceDataUpdatePacket(playerId, itemId, quantity, 0);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(updatePacket);

            updateLocalPurchased(itemId, quantity);
        }

        ItemStack itemStack = getItemStackById(itemId);
        if (!itemStack.isEmpty()) {
            ItemStack giveStack = itemStack.copy();
            giveStack.setCount(quantity);

            boolean given = player.getInventory().add(giveStack);
            if (!given) {
                player.drop(giveStack, false);
                showNotification("背包已满，物品已掉落在地上");
            }
        }

        String itemName = itemStack.getHoverName().getString();
        showNotification("成功购买 " + quantity + " 个 " + itemName + "，花费 " + totalCost + " " + scrollName);

        updateSoldOutItems();

        return true;
    }

    private ItemStack getItemStackById(String itemId) {
        for (ItemStack item : dailyConsumptionItems) {
            if (getItemIdFromStack(item).equals(itemId)) {
                return item;
            }
        }
        for (ItemStack item : industrialGoodsItems) {
            if (getItemIdFromStack(item).equals(itemId)) {
                return item;
            }
        }
        for (ItemStack item : culturalHeritageItems) {
            if (getItemIdFromStack(item).equals(itemId)) {
                return item;
            }
        }
        for (ItemStack item : flexibleMarketItems) {
            if (getItemIdFromStack(item).equals(itemId)) {
                return item;
            }
        }
        return ItemStack.EMPTY;
    }

    private void showNotification(String message) {
        notificationMessage = message;
        notificationStartTime = System.currentTimeMillis();
        notificationActive = true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean isMouseOverInputBox = mouseX >= inputBoxX && mouseX < inputBoxX + inputBoxWidth &&
                mouseY >= inputBoxY && mouseY < inputBoxY + inputBoxHeight;

        if (isMouseOverInputBox) {
            isInputBoxFocused = !isInputBoxFocused;
            return true;
        } else {
            isInputBoxFocused = false;
        }

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        boolean shouldHandleItemScroll = false;
        if (isStableDemand() && (selectedButtonIndex == 0 || selectedButtonIndex == 1 || selectedButtonIndex == 2 || selectedButtonIndex == 3)) {
            shouldHandleItemScroll = true;
        } else if (isFlexibleDemand()) {
            shouldHandleItemScroll = true;
        }

        if (shouldHandleItemScroll && button == 0) {
            if (itemTotalContentHeight > itemScrollAreaHeight) {
                int sliderHeight = SCROLLBAR_KNOB_HEIGHT;
                int sliderMoveRange = itemScrollAreaHeight - sliderHeight;
                int sliderY = itemScrollAreaTop + (int)(currentScrollPosition * sliderMoveRange);
                int knobX = itemScrollBarX - (SCROLLBAR_KNOB_WIDTH - SCROLLBAR_WIDTH) / 2;

                if (mouseX >= knobX && mouseX < knobX + SCROLLBAR_KNOB_WIDTH &&
                        mouseY >= sliderY && mouseY < sliderY + sliderHeight) {
                    isItemDragging = true;
                    dragStartY = mouseY;
                    dragStartPosition = currentScrollPosition;
                    return true;
                }
            }
        }

        if (button == 0) {
            int contentScrollRange = itemTotalContentHeight - itemScrollAreaHeight;
            int scrollOffset = (int)(currentScrollPosition * contentScrollRange);

            List<ItemStack> currentItems = null;
            boolean showMultiplier = false;
            if (isStableDemand()) {
                if (selectedButtonIndex == 0) {
                    currentItems = new ArrayList<>();
                    for (ItemStack item : dailyConsumptionItems) {
                        if (shouldShowInOriginalList(item)) {
                            currentItems.add(item);
                        }
                    }
                } else if (selectedButtonIndex == 1) {
                    currentItems = new ArrayList<>();
                    for (ItemStack item : industrialGoodsItems) {
                        if (shouldShowInOriginalList(item)) {
                            currentItems.add(item);
                        }
                    }
                } else if (selectedButtonIndex == 2) {
                    currentItems = new ArrayList<>();
                    for (ItemStack item : culturalHeritageItems) {
                        if (shouldShowInOriginalList(item)) {
                            currentItems.add(item);
                        }
                    }
                } else if (selectedButtonIndex == 3) {
                    currentItems = soldOutItems;
                }
            } else if (isFlexibleDemand()) {
                currentItems = new ArrayList<>();
                for (ItemStack item : flexibleMarketItems) {
                    if (shouldShowInOriginalList(item)) {
                        currentItems.add(item);
                    }
                }
                showMultiplier = true;
            }

            if (currentItems != null && !currentItems.isEmpty() && selectedButtonIndex != 3) {
                for (int i = 0; i < currentItems.size(); i++) {
                    int row = i / ITEMS_PER_ROW;
                    int col = i % ITEMS_PER_ROW;

                    int itemX = itemsStartX + col * (itemSize + ITEM_SPACING);
                    int itemY = itemsStartY + row * (itemSize + ITEM_SPACING + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET) - scrollOffset;

                    if (itemY + itemSize + TEXT_BACKGROUND_HEIGHT + TEXT_OFFSET > itemScrollAreaTop &&
                            itemY < itemScrollAreaBottom) {

                        ItemStack itemStack = currentItems.get(i);
                        String itemId = getItemIdFromStack(itemStack);

                        int controlY = itemY + itemSize - 9 - QUANTITY_CONTROL_Y_OFFSET;
                        int leftBracketX = itemX + TEXT_PADDING;
                        int rightBracketX = itemX + itemSize - TEXT_PADDING - minecraft.font.width(">");
                        String quantityText = String.valueOf(itemQuantities.getOrDefault(itemId, 1));
                        int numberX = itemX + (itemSize - minecraft.font.width(quantityText)) / 2;

                        int price;
                        if (showMultiplier && minecraft.player != null) {
                            price = getActualPrice(itemId);
                        } else {
                            price = getItemPrice(itemId);
                        }

                        int maxLimit;
                        if (showMultiplier) {
                            maxLimit = 320;
                        } else {
                            maxLimit = localLimitRules.getOrDefault(itemId, 99);
                        }

                        int stock = getStockFromLocal(itemId);
                        if (stock != -1 && stock < maxLimit) {
                            maxLimit = stock;
                        }

                        int remainingQuota = getRemainingQuotaFromLocal(itemId);
                        if (remainingQuota < maxLimit) {
                            maxLimit = remainingQuota;
                        }

                        if (mouseX >= leftBracketX && mouseX < leftBracketX + minecraft.font.width("<") &&
                                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT) {

                            int currentQty = itemQuantities.getOrDefault(itemId, 1);
                            if (currentQty > 1) {
                                itemQuantities.put(itemId, currentQty - 1);
                            }
                            return true;
                        }

                        if (mouseX >= rightBracketX && mouseX < rightBracketX + minecraft.font.width(">") &&
                                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT) {

                            int currentQty = itemQuantities.getOrDefault(itemId, 1);
                            if (currentQty < maxLimit) {
                                itemQuantities.put(itemId, currentQty + 1);
                            }
                            return true;
                        }

                        if (mouseX >= numberX && mouseX < numberX + minecraft.font.width(quantityText) &&
                                mouseY >= controlY && mouseY < controlY + CLICK_AREA_HEIGHT) {

                            int currentQty = itemQuantities.getOrDefault(itemId, 1);
                            performPurchase(itemId, currentQty, price, regionType == REGION_WULING);
                            return true;
                        }
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (isItemDragging) {
                isItemDragging = false;
                return true;
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        boolean isMouseOverInputBox = mouseX >= inputBoxX && mouseX < inputBoxX + inputBoxWidth &&
                mouseY >= inputBoxY && mouseY < inputBoxY + inputBoxHeight;

        if (isMouseOverInputBox) {
            int amount = getCurrentInputValue();
            int delta = (int)Math.signum(scrollY);
            int step = 1;
            if (hasShiftDown()) {
                step = 10;
            }
            int newValue = amount + step * delta;
            if (newValue < 0) newValue = 0;
            int maxValue = getMaxInputValue();
            if (newValue > maxValue) newValue = maxValue;
            setInputValue(newValue);
            return true;
        }

        boolean shouldHandleItemScroll = false;
        if (isStableDemand() && (selectedButtonIndex == 0 || selectedButtonIndex == 1 || selectedButtonIndex == 2 || selectedButtonIndex == 3)) {
            shouldHandleItemScroll = true;
        } else if (isFlexibleDemand()) {
            shouldHandleItemScroll = true;
        }

        if (shouldHandleItemScroll) {
            int contentScrollRange = itemTotalContentHeight - itemScrollAreaHeight;
            float scrollDelta = (float)scrollY * (SCROLLBAR_KNOB_HEIGHT * 1.5f / contentScrollRange);
            currentScrollPosition = Math.max(0, Math.min(1, currentScrollPosition - scrollDelta));
            saveCurrentScrollPosition();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (isInputBoxFocused) {
            if (Character.isDigit(codePoint)) {
                String newText = inputBoxText + codePoint;
                if (newText.startsWith("0") && newText.length() > 1) {
                    newText = newText.substring(1);
                }
                int value;
                try {
                    value = Integer.parseInt(newText);
                } catch (NumberFormatException e) {
                    return true;
                }
                int maxValue = getMaxInputValue();
                if (value > maxValue) {
                    value = maxValue;
                    newText = String.valueOf(value);
                }
                inputBoxText = newText;
                updateButtonEnabledState();
                return true;
            } else if (codePoint == '\b') {
                if (inputBoxText.length() > 1) {
                    inputBoxText = inputBoxText.substring(0, inputBoxText.length() - 1);
                } else {
                    inputBoxText = "0";
                }
                clampInputValueToMax();
                updateButtonEnabledState();
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isInputBoxFocused) {
            if (keyCode == 256) {
                isInputBoxFocused = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean isStableDemand() {
        return "稳定需求物资".equals(selectedTab);
    }

    private boolean isFlexibleDemand() {
        return "弹性需求物资".equals(selectedTab);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}