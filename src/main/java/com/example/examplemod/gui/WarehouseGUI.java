package com.example.examplemod.gui;

import com.example.examplemod.data.PlayerTaskDataManager;
import com.example.examplemod.data.PlayerTaskDataManager.PlayerTaskData;
import com.example.examplemod.data.PlayerTaskDataManager.Task;
import com.example.examplemod.data.PlayerTaskDataManager.TaskCategory;
import com.example.examplemod.data.PlayerTaskDataManager.TransferredRecord;
import com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket;
import com.example.examplemod.network.WarehouseGUI.TaskRequestPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

@OnlyIn(Dist.CLIENT)
public class WarehouseGUI extends Screen {

    private static final int GUI_WIDTH = 400;
    private static final int GUI_HEIGHT = 225;
    private static final int CLOSE_BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 12;
    private static final int SPACING = 2;

    private static final int HORIZONTAL_SCROLLBAR_HEIGHT = 5;
    private static final float KNOB_WIDTH_RATIO = 0.2f;
    private static final int HORIZONTAL_SCROLLBAR_COLOR = 0xFFC0C0C0;
    private static final int HORIZONTAL_SCROLLBAR_BG_COLOR = 0xFF808080;

    private static final int CARGO_BOX_WIDTH = 120;
    private static final int CARGO_BOX_SPACING = 10;
    private static final int CARGO_BOX_TOP_OFFSET = 10;
    private static final int TITLE_HEIGHT = 12;
    private static final int ITEM_ICON_SIZE = 16;
    private static final int ITEM_LINE_SPACING = 18;
    private static final int REWARD_HEIGHT = 10;
    private static final int INFO_LINE_HEIGHT = 9;
    private static final int COUNTDOWN_HEIGHT = 10;
    private static final int TRANSFER_PERSON_HEIGHT = 18;

    private static final int CONFIRM_TIMEOUT = 400;
    private static final long TICKS_PER_DAY = 24000L;

    private static final int DEBOUNCE_DELAY_MS = 200;
    private static final int DATA_LOAD_DELAY_TICKS = 20;

    private static final ResourceLocation BACKGROUND_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/yuanjiao_bg.png");

    private static final ResourceLocation ICON_WLDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/wlddq.png");
    private static final ResourceLocation ICON_SHGDDQ =
            ResourceLocation.fromNamespaceAndPath("endfieldstore", "textures/gui/shgdddq.png");

    public static final int REGION_WULING = 0;
    public static final int REGION_SIHAO = 1;

    private final int guiType;
    private ResourceLocation currentIcon;
    private String mapName;
    private String selectedTab = "本地仓储节点";

    private long cachedValue = 0;
    private boolean hasRequestedDispatch = false;
    private UUID playerId;

    private float horizontalScrollPosition = 0.0f;
    private boolean isDraggingHorizontalScroll = false;
    private int horizontalScrollbarX, horizontalScrollbarY;
    private int horizontalScrollbarWidth;
    private int horizontalContentWidth = 800;
    private int horizontalViewportWidth;

    private long lastDataHash = 0;
    private int tickCounter = 0;
    private static final int REFRESH_INTERVAL_TICKS = 10;
    private boolean dataRequested = false;

    private long lastServerTickTime = 0;
    private long lastRealTimeUpdate = 0;

    private boolean isPacketSending = false;
    private boolean isDataLoadingScheduled = false;

    // ==================== 内部类 CargoBox ====================
    private static class CargoBox {
        String title;
        int x;
        int y;
        int width;
        int height;
        boolean isHovered;
        Task taskData;
        int taskIndex;
        WarehouseGUI parentGUI;
        boolean isTransferredBox;
        TransferredRecord transferredRecord;
        boolean isAccepted;
        boolean isCompleted;
        boolean isFailed;

        CargoBox(String title, int taskIndex, int x, int y, int width, int height, WarehouseGUI parent) {
            this.title = title;
            this.taskIndex = taskIndex;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.isHovered = false;
            this.taskData = null;
            this.parentGUI = parent;
            this.isTransferredBox = false;
            this.transferredRecord = null;
            this.isAccepted = false;
            this.isCompleted = false;
            this.isFailed = false;
        }

        CargoBox(String title, TransferredRecord record, int x, int y, int width, int height, WarehouseGUI parent) {
            this.title = title;
            this.taskIndex = -1;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.isHovered = false;
            this.taskData = null;
            this.parentGUI = parent;
            this.isTransferredBox = true;
            this.transferredRecord = record;
            this.isAccepted = record.isAccepted();
            this.isCompleted = record.isCompleted();
            this.isFailed = record.isFailed();
        }

        void setTaskData(Task task) {
            this.taskData = task;
            if (task != null) {
                this.isCompleted = task.isCompleted();
                boolean hasAccepted = false;
                boolean hasFailed = false;
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null) {
                        if (cat.isAccepted() && !cat.isTransferred()) {
                            hasAccepted = true;
                        }
                        if (cat.isFailed()) {
                            hasFailed = true;
                        }
                    }
                }
                this.isAccepted = hasAccepted;
                this.isFailed = hasFailed;
            }
        }

        int getReward() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getReward();
            }
            return (taskData != null) ? taskData.getReward() : 0;
        }

        String getTaskId() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getTaskId();
            }
            return (taskData != null) ? taskData.getTaskId() : "------";
        }

        String getSender() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getSender();
            }
            if (taskData == null) return "未知";
            String sender = taskData.getSender();
            return (sender != null && !sender.isEmpty()) ? sender : "未知";
        }

        String getRecipient() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getRecipient();
            }
            if (taskData == null) return "未知";
            String recipient = taskData.getRecipient();
            return (recipient != null && !recipient.isEmpty()) ? recipient : "未知";
        }

        String getTransferPerson() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getPlayerName();
            }
            return null;
        }

        String getAcceptedBy() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getAcceptedBy();
            }
            if (taskData != null) {
                return taskData.getAcceptedBy();
            }
            return null;
        }

        String getTransferredCategory() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getCategory();
            }
            return null;
        }

        String getTransferredItemId() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getItemId();
            }
            return null;
        }

        int getTransferredCount() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getCount();
            }
            return 0;
        }

        void setCategoryState(String categoryName, boolean accepted, boolean transferred) {
            if (taskData != null) {
                TaskCategory category = taskData.getCategory(categoryName);
                if (category != null) {
                    category.setAccepted(accepted);
                    category.setTransferred(transferred);
                    if (accepted || transferred) {
                        category.setLastUpdateTime(parentGUI.getCurrentServerTickTime());
                    }
                }
                taskData.checkAndUpdateCompletion();
                this.isCompleted = taskData.isCompleted();
                boolean hasAccepted = false;
                boolean hasFailed = false;
                for (TaskCategory cat : taskData.getCategories()) {
                    if (cat != null) {
                        if (cat.isAccepted() && !cat.isTransferred()) {
                            hasAccepted = true;
                        }
                        if (cat.isFailed()) {
                            hasFailed = true;
                        }
                    }
                }
                this.isAccepted = hasAccepted;
                this.isFailed = hasFailed;
            }
        }

        int getBoxStatus() {
            if (isTransferredBox) {
                // 失败和完成同时为 true 时优先显示失败状态（深红色）
                if (isFailed && isCompleted) return 5;  // 新增状态码 5 表示同时为 true
                if (isFailed) return 4;
                if (isCompleted) return 3;
                if (isAccepted) return 1;
                return 2;
            }
            if (taskData == null) return 0;

            if (taskData.isCompleted()) return 3;

            boolean hasFailed = false;
            boolean hasAccepted = false;
            boolean hasTransferred = false;
            for (TaskCategory category : taskData.getCategories()) {
                if (category != null) {
                    if (category.isFailed()) {
                        hasFailed = true;
                    }
                    if (category.isAccepted() && !category.isTransferred()) {
                        hasAccepted = true;
                    }
                    if (category.isTransferred()) {
                        hasTransferred = true;
                    }
                }
            }
            if (hasFailed) return 4;
            if (hasAccepted) return 1;
            if (hasTransferred) return 2;
            return 0;
        }

        long getEffectiveAcceptedTime() {
            if (isTransferredBox && transferredRecord != null) {
                return transferredRecord.getTransferredTime();
            }
            if (taskData == null) return -1;
            long earliestAcceptedTime = -1;
            for (TaskCategory category : taskData.getCategories()) {
                if (category != null && category.isAccepted() && !category.isFailed()) {
                    long time = category.getLastUpdateTime();
                    if (time > 0 && (earliestAcceptedTime == -1 || time < earliestAcceptedTime)) {
                        earliestAcceptedTime = time;
                    }
                }
            }
            return earliestAcceptedTime;
        }

        long getCategoryAcceptedTime(String categoryName) {
            if (taskData == null) return -1;
            TaskCategory category = taskData.getCategory(categoryName);
            if (category != null && category.isAccepted() && !category.isFailed()) {
                return category.getLastUpdateTime();
            }
            return -1;
        }

        boolean hasThisTaskAccepted() {
            if (isTransferredBox) {
                return isAccepted;
            }
            if (taskData == null) return false;
            for (TaskCategory category : taskData.getCategories()) {
                if (category != null && category.isAccepted() && !category.isTransferred() && !category.isFailed()) {
                    return true;
                }
            }
            return false;
        }

        boolean hasThisTaskTransferred() {
            if (isTransferredBox) {
                return isCompleted;
            }
            if (taskData == null) return false;
            for (TaskCategory category : taskData.getCategories()) {
                if (category != null && category.isTransferred() && !category.isFailed()) {
                    return true;
                }
            }
            return false;
        }

        boolean isTaskFullyCompleted() {
            if (isTransferredBox) {
                return isCompleted;
            }
            if (taskData == null) return false;
            return taskData.isCompleted();
        }

        boolean hasAnyFailed() {
            if (isTransferredBox) {
                return isFailed;
            }
            if (taskData == null) return false;
            for (TaskCategory category : taskData.getCategories()) {
                if (category != null && category.isFailed()) {
                    return true;
                }
            }
            return false;
        }

        boolean hasOwnTransferredUnaccepted() {
            if (parentGUI.playerUUID == null) return false;

            String region = (parentGUI.guiType == REGION_WULING) ? "武陵" : "四号谷地";
            List<TransferredRecord> records = PlayerTaskDataManager.getTransferredRecords(region);
            for (TransferredRecord record : records) {
                if (record.getPlayerId().equals(parentGUI.playerUUID) &&
                        !record.isAccepted() &&
                        !record.isCompleted() &&
                        !record.isFailed()) {
                    return true;
                }
            }
            return false;
        }

        boolean hasAnyAcceptedInRegion() {
            if (parentGUI.playerTaskData == null) return false;

            List<Task> tasks = parentGUI.playerTaskData.getTasks();
            if (tasks != null) {
                int startIndex = (parentGUI.guiType == REGION_WULING) ? 0 : 3;
                for (int i = 0; i < 3 && (startIndex + i) < tasks.size(); i++) {
                    Task task = tasks.get(startIndex + i);
                    if (task != null && !task.isCompleted()) {
                        for (TaskCategory category : task.getCategories()) {
                            if (category != null && category.isAccepted() && !category.isTransferred() && !category.isFailed()) {
                                return true;
                            }
                        }
                    }
                }
            }

            String region = (parentGUI.guiType == REGION_WULING) ? "武陵" : "四号谷地";
            List<TransferredRecord> records = PlayerTaskDataManager.getTransferredRecords(region);
            for (TransferredRecord record : records) {
                if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    UUID acceptedByUUID = record.getAcceptedByUUID();
                    if (acceptedByUUID != null && acceptedByUUID.equals(parentGUI.playerUUID)) {
                        return true;
                    }
                }
            }

            return false;
        }

        void syncStateFromTask() {
            if (taskData != null) {
                this.isCompleted = taskData.isCompleted();
                boolean hasAccepted = false;
                boolean hasFailed = false;
                for (TaskCategory cat : taskData.getCategories()) {
                    if (cat != null) {
                        if (cat.isAccepted() && !cat.isTransferred()) {
                            hasAccepted = true;
                        }
                        if (cat.isFailed()) {
                            hasFailed = true;
                        }
                    }
                }
                this.isAccepted = hasAccepted;
                this.isFailed = hasFailed;
            }
        }

        boolean canClickItemLine(String category, boolean isAccepted, boolean isTransferred) {
            if (isTaskFullyCompleted()) {
                return false;
            }

            if (hasAnyFailed()) {
                return false;
            }

            if (isTransferred) {
                return false;
            }

            boolean hasOwnUnacceptedTransferred = hasOwnTransferredUnaccepted();

            if (isTransferredBox) {
                if (isAccepted && !isTransferred) {
                    if (hasOwnUnacceptedTransferred) {
                        return false;
                    }
                    return true;
                }
                if (!isAccepted && !isTransferred) {
                    if (hasOwnUnacceptedTransferred) {
                        return false;
                    }
                    boolean hasAcceptedInRegion = hasAnyAcceptedInRegion();
                    return !hasAcceptedInRegion && !hasThisTaskAccepted();
                }
                return false;
            }

            if (isAccepted && !isTransferred) {
                if (hasOwnUnacceptedTransferred) {
                    return false;
                }
                if (taskData != null && taskData.isCompleted()) {
                    return false;
                }
                return true;
            }

            if (!isAccepted && !isTransferred) {
                if (hasOwnUnacceptedTransferred) {
                    return false;
                }
                boolean hasAcceptedInRegion = hasAnyAcceptedInRegion();
                if (hasAcceptedInRegion) return false;
                if (hasThisTaskAccepted()) return false;
                return true;
            }

            return false;
        }
    }

    // ==================== 内部类 ItemLineHitbox ====================
    private static class ItemLineHitbox {
        CargoBox parentBox;
        String category;
        String itemId;
        int count;
        int x1, y1, x2, y2;
        boolean isAccepted;
        boolean isTransferred;
        boolean isTransferredBox;

        ItemLineHitbox(CargoBox parentBox, String category, String itemId, int count,
                       int x1, int y1, int x2, int y2, boolean isAccepted, boolean isTransferred, boolean isTransferredBox) {
            this.parentBox = parentBox;
            this.category = category;
            this.itemId = itemId;
            this.count = count;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.isAccepted = isAccepted;
            this.isTransferred = isTransferred;
            this.isTransferredBox = isTransferredBox;
        }

        boolean canClick() {
            return parentBox.canClickItemLine(category, isAccepted, isTransferred);
        }

        long getAcceptedTime() {
            if (isTransferredBox && parentBox.transferredRecord != null) {
                return parentBox.transferredRecord.getTransferredTime();
            }
            return parentBox.getCategoryAcceptedTime(category);
        }

        boolean isExpired() {
            long acceptedTime = getAcceptedTime();
            if (acceptedTime <= 0) return false;
            long currentTime = parentBox.parentGUI.getCurrentServerTickTime();
            return (currentTime - acceptedTime) >= TICKS_PER_DAY;
        }
    }

    // ==================== 内部类 TransferredTaskData ====================
    private static class TransferredTaskData {
        String title;
        int reward;
        String taskId;
        TaskCategory resources;
        TaskCategory food;
        TaskCategory tools;
        String sender;
        String recipient;
        long acceptedTime;
        int taskIndex;
        String transferredCategory;
        String acceptedBy;
        boolean isCompleted;

        TransferredTaskData(String title, int reward, String taskId, TaskCategory resources, TaskCategory food, TaskCategory tools,
                            String sender, String recipient, long acceptedTime, int taskIndex, String transferredCategory, String acceptedBy, boolean isCompleted) {
            this.title = title;
            this.reward = reward;
            this.taskId = taskId;
            this.resources = resources;
            this.food = food;
            this.tools = tools;
            this.sender = sender;
            this.recipient = recipient;
            this.acceptedTime = acceptedTime;
            this.taskIndex = taskIndex;
            this.transferredCategory = transferredCategory;
            this.acceptedBy = acceptedBy;
            this.isCompleted = isCompleted;
        }
    }

    // ==================== 成员变量 ====================
    private List<CargoBox> cargoBoxes = new ArrayList<>();
    private List<ItemLineHitbox> itemHitboxes = new ArrayList<>();

    private TransferredTaskData transferredTask = null;

    private PlayerTaskData playerTaskData = null;
    private UUID playerUUID = null;
    private String playerName = null;

    private boolean isConfirming = false;
    private ItemLineHitbox pendingItemLine = null;
    private int confirmTimer = 0;
    private long lastTickTime = 0;
    private boolean isTransferMode = false;
    private boolean hasAnyAcceptedTask = false;

    // ==================== 构造函数 ====================
    public WarehouseGUI(int type) {
        super(Component.literal("仓储节点"));
        this.guiType = type;

        if (type == REGION_WULING) {
            currentIcon = ICON_WLDQ;
            mapName = "武陵";
        } else {
            currentIcon = ICON_SHGDDQ;
            mapName = "四号谷地";
        }

        if (Minecraft.getInstance().player != null) {
            this.playerId = Minecraft.getInstance().player.getUUID();
        }

        initCargoBoxes();
    }

    // ==================== 公共方法 ====================
    public int getGuiType() {
        return guiType;
    }

    private long getCurrentServerTickTime() {
        if (lastServerTickTime == 0) {
            if (Minecraft.getInstance().level != null) {
                return Minecraft.getInstance().level.getGameTime();
            }
            return 0;
        }
        long currentRealTime = System.currentTimeMillis();
        long realTimeElapsed = currentRealTime - lastRealTimeUpdate;
        long tickElapsed = realTimeElapsed / 50;
        return lastServerTickTime + tickElapsed;
    }

    private long getRemainingTicks(long acceptedTime) {
        if (acceptedTime <= 0) return -1;
        long currentTime = getCurrentServerTickTime();
        long elapsed = currentTime - acceptedTime;
        long remaining = TICKS_PER_DAY - elapsed;
        return remaining > 0 ? remaining : 0;
    }

    private int getCountdownColor(long remainingTicks) {
        if (remainingTicks <= 0) {
            return 0xFFFF5555;
        }
        double ratio = (double) remainingTicks / TICKS_PER_DAY;
        if (ratio > 0.75) {
            return 0xFF55FF55;
        } else if (ratio > 0.5) {
            return 0xFF55AAFF;
        } else if (ratio > 0.25) {
            return 0xFFFFFF55;
        } else {
            return 0xFFFF5555;
        }
    }

    public void syncServerTickTime(long serverTickTime) {
        this.lastServerTickTime = serverTickTime;
        this.lastRealTimeUpdate = System.currentTimeMillis();
    }

    private void requestDispatchData() {
        if (playerId != null && !hasRequestedDispatch) {
            hasRequestedDispatch = true;
            DispatchDataRequestPacket packet = new DispatchDataRequestPacket(playerId);
            PacketDistributor.sendToServer(packet);
        }
    }

    public void updateDispatchData(long wulingAmount, long sihaoAmount) {
        if (guiType == REGION_WULING) {
            this.cachedValue = wulingAmount;
        } else {
            this.cachedValue = sihaoAmount;
        }
    }

    public void updateDisplay() {
        if (minecraft != null && minecraft.screen == this) {
            refreshDisplayData();
            syncAllCargoBoxStates();
        }
    }

    // ==================== 数据同步方法 ====================
    private long calculateDataHash() {
        if (playerTaskData == null) return 0;
        List<Task> tasks = playerTaskData.getTasks();
        if (tasks == null) return 0;

        long hash = 0;
        int startIndex = (guiType == REGION_WULING) ? 0 : 3;
        for (int i = 0; i < 3 && (startIndex + i) < tasks.size(); i++) {
            Task task = tasks.get(startIndex + i);
            if (task != null) {
                for (TaskCategory category : task.getCategories()) {
                    if (category != null) {
                        hash += category.getItemId().hashCode();
                        hash += category.isAccepted() ? 1 : 0;
                        hash += category.isTransferred() ? 2 : 0;
                        hash += category.isFailed() ? 4 : 0;
                        hash += category.getLastUpdateTime();
                    }
                }
                hash += task.isCompleted() ? 1000 : 0;
                hash += task.getAcceptedBy() != null ? task.getAcceptedBy().hashCode() : 0;
            }
        }
        return hash;
    }

    private void checkAndRefreshIfNeeded() {
        if (playerTaskData == null) return;

        long currentHash = calculateDataHash();
        if (currentHash != lastDataHash) {
            lastDataHash = currentHash;
            refreshDisplayData();
            syncAllCargoBoxStates();
            loadAndAddTransferredRecords();
        }
    }

    private void refreshDisplayData() {
        if (playerTaskData == null) return;

        List<Task> tasks = playerTaskData.getTasks();
        if (tasks != null) {
            int startIndex = (guiType == REGION_WULING) ? 0 : 3;

            int normalBoxCount = 0;
            for (int i = 0; i < cargoBoxes.size(); i++) {
                CargoBox box = cargoBoxes.get(i);
                if (!box.isTransferredBox && (startIndex + normalBoxCount) < tasks.size()) {
                    box.setTaskData(tasks.get(startIndex + normalBoxCount));
                    normalBoxCount++;
                }
            }

            hasAnyAcceptedTask = false;
            for (int i = 0; i < 3 && (startIndex + i) < tasks.size(); i++) {
                Task task = tasks.get(startIndex + i);
                if (task != null) {
                    for (TaskCategory category : task.getCategories()) {
                        if (category != null && category.isAccepted() && !category.isTransferred() && !category.isFailed()) {
                            hasAnyAcceptedTask = true;
                            break;
                        }
                    }
                }
            }

            transferredTask = null;
            for (int i = 0; i < tasks.size(); i++) {
                Task task = tasks.get(i);
                if (task == null) continue;

                String title = "";
                if (i % 3 == 0) title = "大型货物";
                else if (i % 3 == 1) title = "中型货物";
                else title = "小型货物";

                TaskCategory resources = task.getCategory("resources");
                TaskCategory food = task.getCategory("food");
                TaskCategory tools = task.getCategory("tools");

                boolean hasTransferred = false;
                String transferredCategory = null;

                if (resources != null && resources.isTransferred()) {
                    hasTransferred = true;
                    transferredCategory = "resources";
                } else if (food != null && food.isTransferred()) {
                    hasTransferred = true;
                    transferredCategory = "food";
                } else if (tools != null && tools.isTransferred()) {
                    hasTransferred = true;
                    transferredCategory = "tools";
                }

                if (hasTransferred) {
                    long acceptedTime = -1;

                    if ("resources".equals(transferredCategory) && resources != null) {
                        acceptedTime = resources.getLastUpdateTime();
                    } else if ("food".equals(transferredCategory) && food != null) {
                        acceptedTime = food.getLastUpdateTime();
                    } else if ("tools".equals(transferredCategory) && tools != null) {
                        acceptedTime = tools.getLastUpdateTime();
                    }

                    if (acceptedTime <= 0) {
                        if (resources != null && resources.isAccepted() && resources.getLastUpdateTime() > 0 && !resources.isFailed()) {
                            acceptedTime = resources.getLastUpdateTime();
                        } else if (food != null && food.isAccepted() && food.getLastUpdateTime() > 0 && !food.isFailed()) {
                            acceptedTime = food.getLastUpdateTime();
                        } else if (tools != null && tools.isAccepted() && tools.getLastUpdateTime() > 0 && !tools.isFailed()) {
                            acceptedTime = tools.getLastUpdateTime();
                        }
                    }

                    boolean isTaskCompleted = task.isCompleted();

                    transferredTask = new TransferredTaskData(
                            title, task.getReward(), task.getTaskId(),
                            resources, food, tools,
                            task.getSender(), task.getRecipient(),
                            acceptedTime, i, transferredCategory,
                            task.getAcceptedBy(),
                            isTaskCompleted
                    );
                    break;
                }
            }
        }
    }

    private void syncAllCargoBoxStates() {
        for (CargoBox box : cargoBoxes) {
            if (!box.isTransferredBox && box.taskData != null) {
                box.syncStateFromTask();
            }
        }
    }

    public void loadAndAddTransferredRecords() {
        cargoBoxes.removeIf(box -> box.isTransferredBox);

        String region = (guiType == REGION_WULING) ? "武陵" : "四号谷地";
        List<TransferredRecord> records = PlayerTaskDataManager.getTransferredRecords(region);

        if (selectedTab.equals("运送委托列表")) {
            for (TransferredRecord record : records) {
                if (record.getPlayerId().equals(playerUUID)) {
                    continue;
                }

                if (!record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    addTransferredBox(record);
                } else if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    UUID acceptedByUUID = record.getAcceptedByUUID();
                    if (acceptedByUUID != null && acceptedByUUID.equals(playerUUID)) {
                        addTransferredBox(record);
                    }
                }
            }
        } else if (selectedTab.equals("我转交的委托")) {
            for (TransferredRecord record : records) {
                if (record.getPlayerId().equals(playerUUID)) {
                    addTransferredBox(record);
                }
            }
        }
    }

    private void addTransferredBox(TransferredRecord record) {
        String title = "";
        int count = record.getCount();
        if (count >= 8000) title = "大型货物";
        else if (count >= 4000) title = "中型货物";
        else title = "小型货物";

        CargoBox box = new CargoBox(title, record, 0, 0, CARGO_BOX_WIDTH, 0, this);
        if (record.isCompleted()) {
            box.isCompleted = true;
        }
        if (record.isAccepted()) {
            box.isAccepted = true;
        }
        if (record.isFailed()) {
            box.isFailed = true;
        }
        cargoBoxes.add(box);
    }

    public void updateLocalCategoryState(int taskIndex, String category, boolean accepted, boolean transferred) {
        if (playerTaskData == null) return;

        List<Task> tasks = playerTaskData.getTasks();
        if (tasks == null || taskIndex >= tasks.size()) return;

        Task task = tasks.get(taskIndex);
        if (task == null) return;

        TaskCategory taskCategory = task.getCategory(category);
        if (taskCategory != null) {
            taskCategory.setAccepted(accepted);
            taskCategory.setTransferred(transferred);
            if (accepted || transferred) {
                taskCategory.setLastUpdateTime(getCurrentServerTickTime());
            }
            task.checkAndUpdateCompletion();

            for (CargoBox box : cargoBoxes) {
                if (!box.isTransferredBox && box.taskIndex == taskIndex) {
                    box.syncStateFromTask();
                    break;
                }
            }

            refreshDisplayData();
            lastDataHash = calculateDataHash();
        }
    }

    public void updateTransferredAcceptedState(int taskIndex, String acceptedBy) {
        if (playerTaskData == null) return;

        List<Task> tasks = playerTaskData.getTasks();
        if (tasks == null || taskIndex >= tasks.size()) return;

        Task task = tasks.get(taskIndex);
        if (task == null) return;

        task.setCompleted(true);
        task.setAcceptedBy(acceptedBy);

        for (TaskCategory category : task.getCategories()) {
            if (category != null && category.isTransferred()) {
                category.setTransferred(true);
                category.setAccepted(true);
            }
        }

        refreshDisplayData();
        lastDataHash = calculateDataHash();
        loadAndAddTransferredRecords();
    }

    private boolean isTaskCategoryExpired(TaskCategory category) {
        long lastUpdateTime = category.getLastUpdateTime();
        if (lastUpdateTime <= 0) return false;
        long currentTime = getCurrentServerTickTime();
        return (currentTime - lastUpdateTime) >= TICKS_PER_DAY;
    }

    public void mergeTaskData(PlayerTaskData newData) {
        if (playerTaskData == null) {
            playerTaskData = newData;
            lastDataHash = calculateDataHash();
            refreshDisplayData();
            loadAndAddTransferredRecords();
            syncAllCargoBoxStates();
            return;
        }

        List<Task> oldTasks = playerTaskData.getTasks();
        List<Task> newTasks = newData.getTasks();

        if (oldTasks.size() != newTasks.size()) {
            playerTaskData = newData;
        } else {
            for (int i = 0; i < oldTasks.size(); i++) {
                Task oldTask = oldTasks.get(i);
                Task newTask = newTasks.get(i);

                if (oldTask != null && newTask != null) {
                    if (newTask.isCompleted()) {
                        newTask.setCompleted(true);
                    }

                    for (TaskCategory newCategory : newTask.getCategories()) {
                        TaskCategory oldCategory = oldTask.getCategory(newCategory.getCategory());
                        if (oldCategory != null) {
                            boolean isExpired = isTaskCategoryExpired(oldCategory);

                            if (isExpired) {
                                continue;
                            }

                            if (oldCategory.isFailed()) {
                                newCategory.setFailed(true);
                            } else if (oldCategory.isTransferred()) {
                                newCategory.setTransferred(true);
                                newCategory.setAccepted(true);
                                newCategory.setLastUpdateTime(oldCategory.getLastUpdateTime());
                            } else if (oldCategory.isAccepted() && !newCategory.isAccepted()) {
                                newCategory.setAccepted(true);
                                newCategory.setLastUpdateTime(oldCategory.getLastUpdateTime());
                            }
                        }
                    }
                    if (oldTask.isCompleted()) {
                        newTask.setCompleted(true);
                    }
                    if (oldTask.getAcceptedBy() != null && !oldTask.getAcceptedBy().isEmpty()) {
                        newTask.setAcceptedBy(oldTask.getAcceptedBy());
                    }
                }
            }
            playerTaskData = newData;
        }

        List<Task> tasks = playerTaskData.getTasks();
        if (tasks != null) {
            int startIndex = (guiType == REGION_WULING) ? 0 : 3;
            int normalBoxCount = 0;
            for (CargoBox box : cargoBoxes) {
                if (!box.isTransferredBox && (startIndex + normalBoxCount) < tasks.size()) {
                    box.setTaskData(tasks.get(startIndex + normalBoxCount));
                    normalBoxCount++;
                }
            }
        }

        syncAllCargoBoxStates();
        lastDataHash = calculateDataHash();
        refreshDisplayData();
        loadAndAddTransferredRecords();
    }

    public void refreshTaskDataSmart() {
        if (minecraft != null && minecraft.player != null) {
            playerUUID = minecraft.player.getUUID();
            playerName = minecraft.player.getName().getString();

            try {
                PlayerTaskData newData = PlayerTaskDataManager.getPlayerTaskData(playerUUID, playerName);
                if (newData != null) {
                    mergeTaskData(newData);
                    syncAllCargoBoxStates();
                    dataRequested = true;
                }
            } catch (Exception e) {
                System.err.println("获取玩家任务数据失败: " + e.getMessage());
            }
        }
    }

    private long calculateDataHashForData(PlayerTaskData data) {
        if (data == null) return 0;
        List<Task> tasks = data.getTasks();
        if (tasks == null) return 0;

        long hash = 0;
        int startIndex = (guiType == REGION_WULING) ? 0 : 3;
        for (int i = 0; i < 3 && (startIndex + i) < tasks.size(); i++) {
            Task task = tasks.get(startIndex + i);
            if (task != null) {
                for (TaskCategory category : task.getCategories()) {
                    if (category != null) {
                        hash += category.getItemId().hashCode();
                        hash += category.isAccepted() ? 1 : 0;
                        hash += category.isTransferred() ? 2 : 0;
                        hash += category.isFailed() ? 4 : 0;
                        hash += category.getLastUpdateTime();
                    }
                }
                hash += task.isCompleted() ? 1000 : 0;
                hash += task.getAcceptedBy() != null ? task.getAcceptedBy().hashCode() : 0;
            }
        }
        return hash;
    }

    public void refreshTaskData() {
        if (minecraft != null && minecraft.player != null) {
            playerUUID = minecraft.player.getUUID();
            playerName = minecraft.player.getName().getString();

            try {
                if (playerTaskData == null || !dataRequested) {
                    TaskRequestPacket requestPacket = TaskRequestPacket.requestPlayerData(playerUUID);
                    PacketDistributor.sendToServer(requestPacket);

                    String region = (guiType == REGION_WULING) ? "武陵" : "四号谷地";
                    TaskRequestPacket transferredRequestPacket = TaskRequestPacket.requestTransferredRecords(playerUUID, region);
                    PacketDistributor.sendToServer(transferredRequestPacket);
                }

                PlayerTaskData newData = PlayerTaskDataManager.getPlayerTaskData(playerUUID, playerName);
                if (newData != null) {
                    long newHash = calculateDataHashForData(newData);
                    if (newHash != lastDataHash) {
                        playerTaskData = newData;
                        lastDataHash = newHash;
                        refreshDisplayData();
                        loadAndAddTransferredRecords();
                        syncAllCargoBoxStates();
                    }
                    dataRequested = true;
                }
            } catch (Exception e) {
                System.err.println("获取玩家任务数据失败: " + e.getMessage());
                playerTaskData = null;
            }
        }
    }

    private void loadPlayerTaskData() {
        refreshTaskData();
    }

    // ==================== GUI 初始化 ====================
    private void initCargoBoxes() {
        cargoBoxes.clear();
        int startIndex = (guiType == REGION_WULING) ? 0 : 3;
        addCargoBox("大型货物", startIndex);
        addCargoBox("中型货物", startIndex + 1);
        addCargoBox("小型货物", startIndex + 2);
    }

    private void addCargoBox(String title, int taskIndex) {
        cargoBoxes.add(new CargoBox(title, taskIndex, 0, 0, CARGO_BOX_WIDTH, 0, this));
    }

    // ==================== 辅助渲染方法 ====================
    private String formatValue(long value) {
        if (value >= 10000) {
            double val = value / 10000.0;
            if (val == (long)val) {
                return (long)val + "万/3000万";
            } else {
                return String.format("%.1f万/3000万", val);
            }
        } else {
            return value + "/3000万";
        }
    }

    private String formatCountdown(long remainingTicks) {
        if (remainingTicks <= 0) {
            return "已超时";
        }

        long gameHours = remainingTicks / 1000;
        long gameMinutes = (remainingTicks % 1000) * 60 / 1000;
        long gameSeconds = ((remainingTicks % 1000) * 3600 / 1000) % 60;

        if (gameHours >= 24) {
            long days = gameHours / 24;
            gameHours = gameHours % 24;
            return String.format("%d天 %02d:%02d:%02d", days, gameHours, gameMinutes, gameSeconds);
        } else {
            return String.format("%02d:%02d:%02d", gameHours, gameMinutes, gameSeconds);
        }
    }

    private String formatReward(int reward) {
        return String.format("%,d", reward);
    }

    private String getItemDisplayName(String itemId) {
        if (itemId == null || itemId.isEmpty()) return "未知物品";
        ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
        if (itemResource != null) {
            Item item = BuiltInRegistries.ITEM.get(itemResource);
            if (item != null) {
                return new ItemStack(item).getHoverName().getString();
            }
        }
        String[] parts = itemId.split(":");
        return parts.length > 1 ? parts[1] : itemId;
    }

    // ==================== 定时任务 ====================
    private void scheduleDataLoad() {
        if (isDataLoadingScheduled) return;
        isDataLoadingScheduled = true;

        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                Minecraft.getInstance().execute(() -> {
                    loadPlayerTaskData();
                    isDataLoadingScheduled = false;
                });
            }
        }, DATA_LOAD_DELAY_TICKS * 50);
    }

    private void scheduleDebounceReset() {
        new Timer().schedule(new TimerTask() {
            @Override
            public void run() {
                Minecraft.getInstance().execute(() -> {
                    isPacketSending = false;
                });
            }
        }, DEBOUNCE_DELAY_MS);
    }

    // ==================== 渲染方法 ====================
    @Override
    protected void init() {
        super.init();

        requestDispatchData();

        dataRequested = false;

        if (minecraft != null && minecraft.player != null) {
            playerUUID = minecraft.player.getUUID();
            playerName = minecraft.player.getName().getString();

            if (minecraft.level != null) {
                syncServerTickTime(minecraft.level.getGameTime());
            }

            scheduleDataLoad();
        }

        int guiX = (this.width - GUI_WIDTH) / 2;
        int guiY = (this.height - GUI_HEIGHT) / 2;

        int closeButtonX = guiX + GUI_WIDTH - CLOSE_BUTTON_SIZE - 2;
        int closeButtonY = guiY + 2;

        Button closeButton = new Button(closeButtonX, closeButtonY, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE,
                Component.literal(""),
                button -> {
                    Minecraft mc = Minecraft.getInstance();
                    try {
                        mc.setScreen(new ShopGUI(guiType));
                    } catch (Exception e) {
                        mc.setScreen(null);
                    }
                },
                (component) -> Component.literal("")) {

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

        String[] tabNames = {"本地仓储节点", "运送委托列表", "我转交的委托"};
        int tabY = guiY + 5 + 9 + 5;
        int tabX = guiX + 10;

        int[] tabWidths = new int[3];
        for (int i = 0; i < 3; i++) {
            tabWidths[i] = this.font.width(tabNames[i]) + 20;
        }

        for (int i = 0; i < 3; i++) {
            final int index = i;
            String tabName = tabNames[i];
            int buttonX = tabX;
            if (i > 0) {
                for (int j = 0; j < i; j++) {
                    buttonX += tabWidths[j];
                }
            }

            Button tabButton = new Button(buttonX, tabY, tabWidths[i], 16,
                    Component.literal(tabName),
                    button -> {
                        if (!isConfirming) {
                            selectedTab = tabName;
                            loadAndAddTransferredRecords();
                        }
                    },
                    (component) -> Component.literal("")) {

                @Override
                public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                    boolean isSelected = selectedTab.equals(tabName);
                    boolean isHovered = this.isHovered() && !isConfirming;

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
                    guiGraphics.drawString(minecraft.font, tabName, textX, textY, textColor, false);
                }
            };
            this.addRenderableWidget(tabButton);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        tickCounter++;
        if (tickCounter >= REFRESH_INTERVAL_TICKS) {
            tickCounter = 0;
            checkAndRefreshIfNeeded();
        }

        String displayText;
        if (cachedValue == 0 && !hasRequestedDispatch) {
            displayText = "加载中.../3000万";
        } else {
            displayText = formatValue(cachedValue);
        }

        if (isConfirming) {
            long currentTime = System.currentTimeMillis();
            if (lastTickTime == 0) {
                lastTickTime = currentTime;
            }

            if (currentTime - lastTickTime >= 50) {
                confirmTimer--;
                lastTickTime = currentTime;

                if (confirmTimer <= 0) {
                    isConfirming = false;
                    pendingItemLine = null;
                    isTransferMode = false;
                }
            }
        }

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

        String topLeftText = "//地区建设 /仓储节点";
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

        if (selectedTab.equals("本地仓储节点")) {
            renderLocalStorageNode(guiGraphics, guiX, guiY, mouseX, mouseY);
        } else if (selectedTab.equals("运送委托列表")) {
            renderDeliveryTasks(guiGraphics, guiX, guiY, mouseX, mouseY);
        } else if (selectedTab.equals("我转交的委托")) {
            renderTransferredTasks(guiGraphics, guiX, guiY, mouseX, mouseY);
        }

        if (selectedTab.equals("本地仓储节点")) {
            renderStorageInfoBox(guiGraphics, guiX, guiY);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (isConfirming && pendingItemLine != null) {
            renderConfirmTooltip(guiGraphics, mouseX, mouseY);
        }
    }

    // ==================== 各Tab渲染方法 ====================
    private void renderLocalStorageNode(GuiGraphics guiGraphics, int guiX, int guiY, int mouseX, int mouseY) {
        int tabY = guiY + 5 + 9 + 5;
        int tabHeight = 16;

        String[] texts = {
                "仓储节点", mapName + "城区", "LV2/2", "本地库存上限增加40000",
                "已接入送货网络，可装箱运送", "可装箱运送类型", "自然资源  轻量杂物",
                ">>>装箱设备已就绪<<<", "货物装箱"
        };

        int maxWidth = 0;
        for (String t : texts) {
            int width;
            if (t.equals(mapName + "城区") || t.equals("LV2/2") || t.equals("自然资源  轻量杂物")) {
                width = (int)(this.font.width(t) * 1.2);
            } else {
                width = this.font.width(t);
            }
            if (width > maxWidth) {
                maxWidth = width;
            }
        }

        int panelWidth = maxWidth + 20;
        int panelX = guiX + 10;
        int panelY = tabY + tabHeight + 5;

        int contentHeight = 9 + 2 + 11 + 5 + 2 + 11 + 5 + 9 + 2 + 9 + 2 + 9 + 2 + 11 + 5 + 2 + 9 + 5 + 20 + 5;
        int panelHeight = contentHeight + 15;

        guiGraphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFFF0F0F0);
        guiGraphics.renderOutline(panelX, panelY, panelWidth, panelHeight, 0xFFA0A0A0);

        int currentY = panelY + 8;
        guiGraphics.drawString(this.font, "仓储节点", panelX + 5, currentY, 0x333333, false);
        currentY += 9 + 2;

        String locationText = mapName + "城区";
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(panelX + 5, currentY, 0);
        pose.scale(1.2F, 1.2F, 1.0F);
        guiGraphics.drawString(this.font, locationText, 0, 0, 0x333333, false);
        pose.popPose();
        currentY += 11 + 5;
        currentY += 2;

        String levelText = "LV2/2";
        pose.pushPose();
        pose.translate(panelX + 5, currentY, 0);
        pose.scale(1.2F, 1.2F, 1.0F);
        guiGraphics.drawString(this.font, levelText, 0, 0, 0x333333, false);
        pose.popPose();
        currentY += 11 + 5;

        guiGraphics.drawString(this.font, "本地库存上限增加40000", panelX + 5, currentY, 0x333333, false);
        currentY += 9 + 2;
        guiGraphics.drawString(this.font, "已接入送货网络，可装箱运送", panelX + 5, currentY, 0x333333, false);
        currentY += 9 + 5;
        guiGraphics.drawString(this.font, "可装箱运送类型", panelX + 5, currentY, 0x333333, false);
        currentY += 9 + 2;

        String itemTypes = "自然资源  轻量杂物";
        pose.pushPose();
        pose.translate(panelX + 5, currentY, 0);
        pose.scale(1.2F, 1.2F, 1.0F);
        guiGraphics.drawString(this.font, itemTypes, 0, 0, 0x333333, false);
        pose.popPose();
        currentY += 11 + 5;
        currentY += 2;

        String readyText = ">>>装箱设备已就绪<<<";
        int readyTextWidth = this.font.width(readyText);
        int readyTextX = panelX + (panelWidth - readyTextWidth) / 2;
        guiGraphics.drawString(this.font, readyText, readyTextX, currentY, 0x333333, false);
        currentY += 9 + 5;

        String buttonText = "货物装箱";
        int buttonWidth = 80;
        int buttonHeight = 20;
        int buttonX = panelX + (panelWidth - buttonWidth) / 2;
        int buttonY = currentY;

        boolean buttonHovered = !isConfirming && mouseX >= buttonX && mouseX < buttonX + buttonWidth &&
                mouseY >= buttonY && mouseY < buttonY + buttonHeight;

        int buttonBgColor = buttonHovered ? 0xFFE0E0E0 : 0xFFFFFFFF;
        guiGraphics.fill(buttonX, buttonY, buttonX + buttonWidth, buttonY + buttonHeight, buttonBgColor);
        guiGraphics.renderOutline(buttonX, buttonY, buttonWidth, buttonHeight, 0xFF808080);

        int buttonTextX = buttonX + (buttonWidth - this.font.width(buttonText)) / 2;
        int buttonTextY = buttonY + (buttonHeight - 9) / 2;
        guiGraphics.drawString(this.font, buttonText, buttonTextX, buttonTextY, 0x333333, false);
    }

    private void renderDeliveryTasks(GuiGraphics guiGraphics, int guiX, int guiY, int mouseX, int mouseY) {
        int tabY = guiY + 5 + 9 + 5;
        int tabHeight = 16;

        int contentX = guiX + 10;
        int contentY = tabY + tabHeight + 5;
        int contentWidth = GUI_WIDTH - 20;
        int contentHeight = GUI_HEIGHT - (contentY - guiY) - 5 - HORIZONTAL_SCROLLBAR_HEIGHT - 5;

        horizontalViewportWidth = contentWidth;
        horizontalScrollbarX = guiX + 10;
        horizontalScrollbarWidth = contentWidth;
        horizontalScrollbarY = guiY + GUI_HEIGHT - HORIZONTAL_SCROLLBAR_HEIGHT - 5;

        int boxBottomY = horizontalScrollbarY - 5;
        int boxHeight = boxBottomY - contentY - CARGO_BOX_TOP_OFFSET;

        for (CargoBox box : cargoBoxes) {
            box.height = boxHeight;
        }

        int totalBoxesWidth = cargoBoxes.size() * CARGO_BOX_WIDTH + (cargoBoxes.size() - 1) * CARGO_BOX_SPACING;
        horizontalContentWidth = Math.max(totalBoxesWidth, contentWidth);

        guiGraphics.enableScissor(contentX, contentY, contentX + contentWidth, contentY + contentHeight);

        int scrollOffset = (int)(horizontalScrollPosition * (horizontalContentWidth - horizontalViewportWidth));
        itemHitboxes.clear();

        for (CargoBox box : cargoBoxes) {
            box.isHovered = false;
        }

        for (int i = 0; i < cargoBoxes.size(); i++) {
            CargoBox box = cargoBoxes.get(i);
            box.x = contentX + i * (CARGO_BOX_WIDTH + CARGO_BOX_SPACING) - scrollOffset;
            box.y = contentY + CARGO_BOX_TOP_OFFSET;

            if (box.x + box.width > contentX && box.x < contentX + contentWidth) {
                if (!isConfirming && mouseX >= box.x && mouseX < box.x + box.width &&
                        mouseY >= box.y && mouseY < box.y + box.height) {
                    box.isHovered = true;
                }
                renderCargoBox(guiGraphics, box, mouseX, mouseY);
            }
        }

        guiGraphics.disableScissor();
        drawHorizontalScrollbar(guiGraphics, mouseX, mouseY);
    }

    private void renderCargoBox(GuiGraphics guiGraphics, CargoBox box, int mouseX, int mouseY) {
        int bgColor = 0xFFF0F0F0;

        int boxStatus = box.getBoxStatus();
        boolean isCompleted = (box.taskData != null && box.taskData.isCompleted()) || box.isCompleted;

        int borderColor;
        if (box.isTransferredBox) {
            if (box.isFailed && box.isCompleted) {
                borderColor = 0xFF8B0000;  // 深红色
            } else if (box.isFailed) {
                borderColor = 0xFFAA0000;
            } else if (box.isCompleted) {
                borderColor = 0xFFFF5555;
            } else if (box.isAccepted) {
                borderColor = 0xFFFFAA00;
            } else {
                borderColor = 0xFF66AAFF;
            }
        } else if (box.hasAnyFailed()) {
            borderColor = 0xFFAA0000;
        } else if (isCompleted) {
            borderColor = 0xFFFF5555;
        } else if (boxStatus == 1) {
            borderColor = 0xFFFFAA00;
        } else if (boxStatus == 2) {
            borderColor = 0xFF66AAFF;
        } else {
            borderColor = 0xFFA0A0A0;
        }

        guiGraphics.fill(box.x, box.y, box.x + box.width, box.y + box.height, bgColor);
        guiGraphics.renderOutline(box.x, box.y, box.width, box.height, borderColor);

        int titleWidth = this.font.width(box.title);
        int titleX = box.x + (box.width - titleWidth) / 2;
        int titleY = box.y + 5;
        guiGraphics.drawString(this.font, box.title, titleX, titleY, 0x333333, false);

        String rewardText = "-报酬：" + formatReward(box.getReward());
        int rewardX = box.x + 5;
        int rewardY = titleY + TITLE_HEIGHT;
        guiGraphics.drawString(this.font, rewardText, rewardX, rewardY, 0xFFFFAA00, false);

        // 显示委托ID
        String taskIdText = "-委托ID：" + box.getTaskId();
        int taskIdY = rewardY + REWARD_HEIGHT;
        guiGraphics.drawString(this.font, taskIdText, box.x + 5, taskIdY, 0x88AAFF);

        int startY = taskIdY + REWARD_HEIGHT + 5;

        if (box.isTransferredBox) {
            renderTransferredBoxContent(guiGraphics, box, startY, mouseX, mouseY);
        } else {
            renderNormalBoxContent(guiGraphics, box, startY, mouseX, mouseY);
        }
    }

    private void renderNormalBoxContent(GuiGraphics guiGraphics, CargoBox box, int startY, int mouseX, int mouseY) {
        int itemCount = 0;
        if (box.title.equals("大型货物")) itemCount = 8000;
        else if (box.title.equals("中型货物")) itemCount = 4000;
        else if (box.title.equals("小型货物")) itemCount = 2000;

        if (box.taskData != null) {
            TaskCategory resources = box.taskData.getCategory("resources");
            TaskCategory food = box.taskData.getCategory("food");
            TaskCategory tools = box.taskData.getCategory("tools");

            int resourceY = startY;
            String resourceItemId = (resources != null) ? resources.getItemId() : "";
            int resourceCount = (resources != null) ? resources.getCount() : itemCount;
            boolean resourceAccepted = resources != null && resources.isAccepted();
            boolean resourceTransferred = resources != null && resources.isTransferred();
            boolean resourceFailed = resources != null && resources.isFailed();
            renderItemLineWithIcon(guiGraphics, box, resourceY, "resources", resourceItemId, "资源材料", resourceCount, resourceAccepted, resourceTransferred, resourceFailed, mouseX, mouseY);

            int foodY = startY + ITEM_LINE_SPACING;
            String foodItemId = (food != null) ? food.getItemId() : "";
            int foodCount = (food != null) ? food.getCount() : itemCount;
            boolean foodAccepted = food != null && food.isAccepted();
            boolean foodTransferred = food != null && food.isTransferred();
            boolean foodFailed = food != null && food.isFailed();
            renderItemLineWithIcon(guiGraphics, box, foodY, "food", foodItemId, "食物药剂", foodCount, foodAccepted, foodTransferred, foodFailed, mouseX, mouseY);

            int toolsY = startY + ITEM_LINE_SPACING * 2;
            String toolsItemId = (tools != null) ? tools.getItemId() : "";
            int toolsCount = (tools != null) ? tools.getCount() : itemCount;
            boolean toolsAccepted = tools != null && tools.isAccepted();
            boolean toolsTransferred = tools != null && tools.isTransferred();
            boolean toolsFailed = tools != null && tools.isFailed();
            renderItemLineWithIcon(guiGraphics, box, toolsY, "tools", toolsItemId, "工具装备", toolsCount, toolsAccepted, toolsTransferred, toolsFailed, mouseX, mouseY);
        } else {
            int resourceY = startY;
            renderItemLine(guiGraphics, box, resourceY, "resources", "资源材料", itemCount, mouseX, mouseY);
            int foodY = startY + ITEM_LINE_SPACING;
            renderItemLine(guiGraphics, box, foodY, "food", "食物药剂", itemCount, mouseX, mouseY);
            int toolsY = startY + ITEM_LINE_SPACING * 2;
            renderItemLine(guiGraphics, box, toolsY, "tools", "工具装备", itemCount, mouseX, mouseY);
        }

        int afterItemsY = startY + ITEM_LINE_SPACING * 3;

        long effectiveTime = box.getEffectiveAcceptedTime();
        if (effectiveTime > 0) {
            if (box.taskData != null && box.taskData.isCompleted()) {
                String acceptedBy = box.taskData.getAcceptedBy();
                if (acceptedBy != null && !acceptedBy.isEmpty()) {
                    String acceptedByText = "接取人: " + acceptedBy;
                    int acceptedByX = box.x + (box.width - this.font.width(acceptedByText)) / 2;
                    int acceptedByY = afterItemsY + 2;
                    guiGraphics.drawString(this.font, acceptedByText, acceptedByX, acceptedByY, 0xFFAA55, false);
                    afterItemsY += COUNTDOWN_HEIGHT;
                }
            } else {
                long remaining = getRemainingTicks(effectiveTime);
                String countdownText = "剩余时间: " + formatCountdown(remaining);
                int countdownColor = getCountdownColor(remaining);
                int countdownX = box.x + (box.width - this.font.width(countdownText)) / 2;
                int countdownY = afterItemsY + 2;
                guiGraphics.drawString(this.font, countdownText, countdownX, countdownY, countdownColor, false);
                afterItemsY += COUNTDOWN_HEIGHT;
            }
        }

        String separator = "------------------";
        int separatorWidth = this.font.width(separator);
        int separatorX = box.x + (box.width - separatorWidth) / 2;
        int separatorY = afterItemsY + 2;
        guiGraphics.drawString(this.font, separator, separatorX, separatorY, 0x999999, false);

        String senderText = "-委托人：" + box.getSender();
        int senderY = separatorY + INFO_LINE_HEIGHT + 2;
        guiGraphics.drawString(this.font, senderText, box.x + 5, senderY, 0x666666, false);

        String recipientText = "-收件人：" + box.getRecipient();
        int recipientY = senderY + INFO_LINE_HEIGHT;
        guiGraphics.drawString(this.font, recipientText, box.x + 5, recipientY, 0x666666, false);
    }

    private void renderTransferredBoxContent(GuiGraphics guiGraphics, CargoBox box, int startY, int mouseX, int mouseY) {
        String transferPersonLabel = "-转交人：";
        int labelY = startY;
        guiGraphics.drawString(this.font, transferPersonLabel, box.x + 5, labelY, 0x666666, false);

        int nameY = labelY + INFO_LINE_HEIGHT;
        String transferPersonName = box.getTransferPerson();
        String displayName = (transferPersonName != null && !transferPersonName.isEmpty()) ? transferPersonName : "未知";
        guiGraphics.drawString(this.font, displayName, box.x + 10, nameY, 0x666666, false);

        int itemY = nameY + INFO_LINE_HEIGHT;
        String categoryName = PlayerTaskDataManager.getCategoryDisplayName(box.getTransferredCategory());

        if (box.isAccepted || box.isCompleted) {
            renderTransferredItemLineAccepted(guiGraphics, box, itemY, categoryName, box.getTransferredCount(), box.getTransferredItemId());
        } else {
            renderTransferredItemLineNormal(guiGraphics, box, itemY, categoryName, box.getTransferredCount(), box.getTransferredItemId(), mouseX, mouseY);
        }

        int afterItemsY = itemY + ITEM_LINE_SPACING;

        long transferredTime = box.getEffectiveAcceptedTime();
        if (transferredTime > 0) {
            if (box.isCompleted) {
                String acceptedBy = box.getAcceptedBy();
                if (acceptedBy != null && !acceptedBy.isEmpty()) {
                    String acceptedByText = "接取人: " + acceptedBy;
                    int acceptedByX = box.x + (box.width - this.font.width(acceptedByText)) / 2;
                    int acceptedByY = afterItemsY + 2;
                    guiGraphics.drawString(this.font, acceptedByText, acceptedByX, acceptedByY, 0xFFAA55, false);
                    afterItemsY += COUNTDOWN_HEIGHT;
                }
            } else {
                long remaining = getRemainingTicks(transferredTime);
                String countdownText = "剩余时间: " + formatCountdown(remaining);
                int countdownColor = getCountdownColor(remaining);
                int countdownX = box.x + (box.width - this.font.width(countdownText)) / 2;
                int countdownY = afterItemsY + 2;
                guiGraphics.drawString(this.font, countdownText, countdownX, countdownY, countdownColor, false);
                afterItemsY += COUNTDOWN_HEIGHT;
            }
        }

        String separator = "------------------";
        int separatorWidth = this.font.width(separator);
        int separatorX = box.x + (box.width - separatorWidth) / 2;
        int separatorY = afterItemsY + 2;
        guiGraphics.drawString(this.font, separator, separatorX, separatorY, 0x999999, false);

        String senderText = "-委托人：" + box.getSender();
        int senderY = separatorY + INFO_LINE_HEIGHT + 2;
        guiGraphics.drawString(this.font, senderText, box.x + 5, senderY, 0x666666, false);

        String recipientText = "-收件人：" + box.getRecipient();
        int recipientY = senderY + INFO_LINE_HEIGHT;
        guiGraphics.drawString(this.font, recipientText, box.x + 5, recipientY, 0x666666, false);
    }

    private void renderItemLineWithIcon(GuiGraphics guiGraphics, CargoBox box, int y, String category,
                                        String itemId, String categoryName, int count,
                                        boolean isAccepted, boolean isTransferred, boolean isFailed, int mouseX, int mouseY) {
        int lineX1 = box.x + 5;
        int lineY1 = y;
        int lineX2 = box.x + box.width - 5;
        int lineY2 = y + ITEM_ICON_SIZE;

        boolean canActuallyClick = box.canClickItemLine(category, isAccepted, isTransferred);

        boolean isAcceptable = false;
        boolean isTransferable = false;

        if (canActuallyClick && !isFailed) {
            if (isAccepted && !isTransferred) {
                isTransferable = true;
            } else if (!isAccepted && !isTransferred) {
                isAcceptable = true;
            }
        }

        boolean isHovered = !isConfirming && canActuallyClick && !isFailed &&
                mouseX >= lineX1 && mouseX < lineX2 && mouseY >= lineY1 && mouseY < lineY2;

        boolean isPending = (pendingItemLine != null &&
                pendingItemLine.parentBox == box &&
                pendingItemLine.category.equals(category));

        int highlightColor = 0;
        if (isPending) {
            if (isTransferMode) {
                highlightColor = 0x4466AAFF;
            } else {
                highlightColor = 0x44FFAA00;
            }
        } else if (isHovered) {
            if (isTransferable) {
                highlightColor = 0x4466AAFF;
            } else if (isAcceptable) {
                highlightColor = 0x44FFAA00;
            }
        }

        if (highlightColor != 0) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, highlightColor);
        } else if (isFailed) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44AA0000);
        } else if (isAccepted && !isTransferred) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44FFAA00);
        } else if (isTransferred) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x4466AAFF);
        }

        itemHitboxes.add(new ItemLineHitbox(box, category, itemId, count, lineX1, lineY1, lineX2, lineY2, isAccepted, isTransferred, false));

        ItemStack itemStack = ItemStack.EMPTY;
        if (itemId != null && !itemId.isEmpty()) {
            ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
            if (itemResource != null) {
                Item item = BuiltInRegistries.ITEM.get(itemResource);
                if (item != null) {
                    itemStack = new ItemStack(item);
                }
            }
        }

        if (!itemStack.isEmpty()) {
            guiGraphics.renderItem(itemStack, box.x + 5, y);
        } else {
            guiGraphics.fill(box.x + 5, y, box.x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        }

        String displayText = categoryName + ": " + count;
        int textColor;
        if (isFailed) {
            textColor = 0xFFAA5555;
        } else if (isAccepted && !isTransferred) {
            textColor = 0xFFAA5500;
        } else if (isTransferred) {
            textColor = 0xFF66AAFF;
        } else {
            textColor = 0x666666;
        }
        guiGraphics.drawString(this.font, displayText, box.x + 5 + ITEM_ICON_SIZE + 5, y + 4, textColor, false);
    }

    private void renderItemLine(GuiGraphics guiGraphics, CargoBox box, int y, String category,
                                String categoryName, int count, int mouseX, int mouseY) {
        int lineX1 = box.x + 5;
        int lineY1 = y;
        int lineX2 = box.x + box.width - 5;
        int lineY2 = y + ITEM_ICON_SIZE;

        boolean hasAcceptedInRegion = box.hasAnyAcceptedInRegion();
        boolean canActuallyClick = !hasAcceptedInRegion && !box.hasThisTaskAccepted() && !box.isTaskFullyCompleted() && !box.hasAnyFailed();

        boolean hasOwnUnacceptedTransferred = box.hasOwnTransferredUnaccepted();
        if (hasOwnUnacceptedTransferred) {
            canActuallyClick = false;
        }

        boolean isHovered = !isConfirming && canActuallyClick &&
                mouseX >= lineX1 && mouseX < lineX2 && mouseY >= lineY1 && mouseY < lineY2;

        if (isHovered) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44FFAA00);
        }

        itemHitboxes.add(new ItemLineHitbox(box, category, "", count, lineX1, lineY1, lineX2, lineY2, false, false, false));
        guiGraphics.fill(box.x + 5, y, box.x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        String displayText = categoryName + ": " + count;
        guiGraphics.drawString(this.font, displayText, box.x + 5 + ITEM_ICON_SIZE + 5, y + 4, 0x666666, false);
    }

    private void renderTransferredItemLineNormal(GuiGraphics guiGraphics, CargoBox box, int y,
                                                 String categoryName, int count, String itemId, int mouseX, int mouseY) {
        int lineX1 = box.x + 5;
        int lineY1 = y;
        int lineX2 = box.x + box.width - 5;
        int lineY2 = y + ITEM_ICON_SIZE;

        boolean canAccept = !box.isAccepted && !box.isCompleted && !box.isFailed;

        boolean hasAcceptedInRegion = box.hasAnyAcceptedInRegion();
        if (hasAcceptedInRegion) {
            canAccept = false;
        }

        boolean hasOwnUnacceptedTransferred = box.hasOwnTransferredUnaccepted();
        if (hasOwnUnacceptedTransferred) {
            canAccept = false;
        }

        boolean isHovered = !isConfirming && canAccept &&
                mouseX >= lineX1 && mouseX < lineX2 && mouseY >= lineY1 && mouseY < lineY2;

        if (isHovered) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44FFAA00);
        }

        itemHitboxes.add(new ItemLineHitbox(box, box.getTransferredCategory(), itemId, count,
                lineX1, lineY1, lineX2, lineY2, false, false, true));

        ItemStack itemStack = ItemStack.EMPTY;
        if (itemId != null && !itemId.isEmpty()) {
            ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
            if (itemResource != null) {
                Item item = BuiltInRegistries.ITEM.get(itemResource);
                if (item != null) {
                    itemStack = new ItemStack(item);
                }
            }
        }

        if (!itemStack.isEmpty()) {
            guiGraphics.renderItem(itemStack, box.x + 5, y);
        } else {
            guiGraphics.fill(box.x + 5, y, box.x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        }

        String displayText = categoryName + ": " + count;
        guiGraphics.drawString(this.font, displayText, box.x + 5 + ITEM_ICON_SIZE + 5, y + 4, 0x666666, false);
    }

    private void renderTransferredItemLineAccepted(GuiGraphics guiGraphics, CargoBox box, int y,
                                                   String categoryName, int count, String itemId) {
        int lineX1 = box.x + 5;
        int lineY1 = y;
        int lineX2 = box.x + box.width - 5;
        int lineY2 = y + ITEM_ICON_SIZE;

        guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44FFAA00);

        ItemStack itemStack = ItemStack.EMPTY;
        if (itemId != null && !itemId.isEmpty()) {
            ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
            if (itemResource != null) {
                Item item = BuiltInRegistries.ITEM.get(itemResource);
                if (item != null) {
                    itemStack = new ItemStack(item);
                }
            }
        }

        if (!itemStack.isEmpty()) {
            guiGraphics.renderItem(itemStack, box.x + 5, y);
        } else {
            guiGraphics.fill(box.x + 5, y, box.x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        }

        String displayText = categoryName + ": " + count;
        guiGraphics.drawString(this.font, displayText, box.x + 5 + ITEM_ICON_SIZE + 5, y + 4, 0xFFAA5500, false);
    }

    private void renderTransferredTasks(GuiGraphics guiGraphics, int guiX, int guiY, int mouseX, int mouseY) {
        int tabY = guiY + 5 + 9 + 5;
        int tabHeight = 16;

        int contentX = guiX + 10;
        int contentY = tabY + tabHeight + 5;
        int contentWidth = GUI_WIDTH - 20;
        int contentHeight = GUI_HEIGHT - (contentY - guiY) - 5 - HORIZONTAL_SCROLLBAR_HEIGHT - 5;

        if (transferredTask == null) {
            String infoText = "暂无转交的委托";
            int infoTextX = contentX + (contentWidth - this.font.width(infoText)) / 2;
            int infoTextY = contentY + (contentHeight - 9) / 2;
            guiGraphics.drawString(this.font, infoText, infoTextX, infoTextY, 0x666666, false);
            return;
        }

        int boxX = contentX;
        int boxY = contentY + CARGO_BOX_TOP_OFFSET;

        int boxHeight;
        if (!cargoBoxes.isEmpty() && cargoBoxes.get(0).height > 0) {
            boxHeight = cargoBoxes.get(0).height;
        } else {
            boxHeight = TITLE_HEIGHT + REWARD_HEIGHT + ITEM_LINE_SPACING * 3 + INFO_LINE_HEIGHT * 2 + 20;
        }

        renderTransferredCargoBox(guiGraphics, transferredTask, boxX, boxY, CARGO_BOX_WIDTH, boxHeight);
    }

    private void renderTransferredCargoBox(GuiGraphics guiGraphics, TransferredTaskData task, int x, int y, int width, int height) {
        int bgColor = 0xFFF0F0F0;

        int borderColor = task.isCompleted ? 0xFFFF5555 : 0xFF66AAFF;

        guiGraphics.fill(x, y, x + width, y + height, bgColor);
        guiGraphics.renderOutline(x, y, width, height, borderColor);

        int titleWidth = this.font.width(task.title);
        int titleX = x + (width - titleWidth) / 2;
        int titleY = y + 5;
        guiGraphics.drawString(this.font, task.title, titleX, titleY, 0x333333, false);

        String rewardText = "-报酬：" + formatReward(task.reward);
        int rewardY = titleY + TITLE_HEIGHT;
        guiGraphics.drawString(this.font, rewardText, x + 5, rewardY, 0xFFFFAA00, false);

        // 显示委托ID
        String taskIdText = "-委托ID：" + task.taskId;
        int taskIdY = rewardY + REWARD_HEIGHT;
        guiGraphics.drawString(this.font, taskIdText, x + 5, taskIdY, 0x88AAFF, false);

        int startY = taskIdY + REWARD_HEIGHT + 5;

        int resourceY = startY;
        if (task.resources != null) {
            boolean isTransferredItem = task.transferredCategory != null && task.transferredCategory.equals("resources");
            boolean isFailed = task.resources.isFailed();
            renderTransferredItemLine(guiGraphics, task.resources, x, resourceY, width, "资源材料", isTransferredItem, isFailed);
        } else {
            renderEmptyItemLine(guiGraphics, x, resourceY, width, "资源材料");
        }

        int foodY = startY + ITEM_LINE_SPACING;
        if (task.food != null) {
            boolean isTransferredItem = task.transferredCategory != null && task.transferredCategory.equals("food");
            boolean isFailed = task.food.isFailed();
            renderTransferredItemLine(guiGraphics, task.food, x, foodY, width, "食物药剂", isTransferredItem, isFailed);
        } else {
            renderEmptyItemLine(guiGraphics, x, foodY, width, "食物药剂");
        }

        int toolsY = startY + ITEM_LINE_SPACING * 2;
        if (task.tools != null) {
            boolean isTransferredItem = task.transferredCategory != null && task.transferredCategory.equals("tools");
            boolean isFailed = task.tools.isFailed();
            renderTransferredItemLine(guiGraphics, task.tools, x, toolsY, width, "工具装备", isTransferredItem, isFailed);
        } else {
            renderEmptyItemLine(guiGraphics, x, toolsY, width, "工具装备");
        }

        int afterItemsY = startY + ITEM_LINE_SPACING * 3;

        if (task.acceptedTime > 0) {
            if (task.isCompleted) {
                if (task.acceptedBy != null && !task.acceptedBy.isEmpty()) {
                    String acceptedByText = "接取人: " + task.acceptedBy;
                    int acceptedByX = x + (width - this.font.width(acceptedByText)) / 2;
                    int acceptedByY = afterItemsY + 2;
                    guiGraphics.drawString(this.font, acceptedByText, acceptedByX, acceptedByY, 0xFFAA55, false);
                    afterItemsY += COUNTDOWN_HEIGHT;
                }
            } else {
                long remaining = getRemainingTicks(task.acceptedTime);
                String countdownText = "剩余时间: " + formatCountdown(remaining);
                int countdownColor = getCountdownColor(remaining);
                int countdownX = x + (width - this.font.width(countdownText)) / 2;
                int countdownY = afterItemsY + 2;
                guiGraphics.drawString(this.font, countdownText, countdownX, countdownY, countdownColor, false);
                afterItemsY += COUNTDOWN_HEIGHT;
            }
        }

        String separator = "------------------";
        int separatorWidth = this.font.width(separator);
        int separatorX = x + (width - separatorWidth) / 2;
        int separatorY = afterItemsY + 2;
        guiGraphics.drawString(this.font, separator, separatorX, separatorY, 0x999999, false);

        String senderText = "-委托人：" + (task.sender != null ? task.sender : "未知");
        int senderY = separatorY + INFO_LINE_HEIGHT + 2;
        guiGraphics.drawString(this.font, senderText, x + 5, senderY, 0x666666, false);

        String recipientText = "-收件人：" + (task.recipient != null ? task.recipient : "未知");
        int recipientY = senderY + INFO_LINE_HEIGHT;
        guiGraphics.drawString(this.font, recipientText, x + 5, recipientY, 0x666666, false);
    }

    private void renderTransferredItemLine(GuiGraphics guiGraphics, TaskCategory category, int x, int y, int width, String categoryName, boolean isTransferredItem, boolean isFailed) {
        int lineX1 = x + 5;
        int lineY1 = y;
        int lineX2 = x + width - 5;
        int lineY2 = y + ITEM_ICON_SIZE;

        if (isFailed) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x44AA0000);
        } else if (isTransferredItem) {
            guiGraphics.fill(lineX1, lineY1, lineX2, lineY2, 0x4466AAFF);
        }

        ItemStack itemStack = ItemStack.EMPTY;
        String itemId = category.getItemId();
        if (itemId != null && !itemId.isEmpty()) {
            ResourceLocation itemResource = ResourceLocation.tryParse(itemId);
            if (itemResource != null) {
                Item item = BuiltInRegistries.ITEM.get(itemResource);
                if (item != null) {
                    itemStack = new ItemStack(item);
                }
            }
        }

        if (!itemStack.isEmpty()) {
            guiGraphics.renderItem(itemStack, x + 5, y);
        } else {
            guiGraphics.fill(x + 5, y, x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        }

        String displayText = categoryName + ": " + category.getCount();
        int textColor;
        if (isFailed) {
            textColor = 0xFFAA5555;
        } else if (isTransferredItem) {
            textColor = 0xFF66AAFF;
        } else {
            textColor = 0x666666;
        }
        guiGraphics.drawString(this.font, displayText, x + 5 + ITEM_ICON_SIZE + 5, y + 4, textColor, false);
    }

    private void renderEmptyItemLine(GuiGraphics guiGraphics, int x, int y, int width, String categoryName) {
        guiGraphics.fill(x + 5, y, x + 5 + ITEM_ICON_SIZE, y + ITEM_ICON_SIZE, 0xFF808080);
        String displayText = categoryName + ": ---";
        guiGraphics.drawString(this.font, displayText, x + 5 + ITEM_ICON_SIZE + 5, y + 4, 0x888888, false);
    }

    private void renderConfirmTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (pendingItemLine == null) return;

        List<Component> tooltipLines = new ArrayList<>();
        String regionName = (guiType == REGION_WULING) ? "武陵" : "四号谷地";
        String categoryDisplay = PlayerTaskDataManager.getCategoryDisplayName(pendingItemLine.category);
        String itemDisplay = getItemDisplayName(pendingItemLine.itemId);

        tooltipLines.add(Component.literal("§6" + regionName + " - " + pendingItemLine.parentBox.title));
        tooltipLines.add(Component.literal("§f" + categoryDisplay + "：§a" + itemDisplay));
        tooltipLines.add(Component.literal("§7需要数量：§e" + pendingItemLine.count));
        tooltipLines.add(Component.literal("§7报酬：§6" + formatReward(pendingItemLine.parentBox.getReward())));
        tooltipLines.add(Component.literal("§7委托人：§b" + pendingItemLine.parentBox.getSender()));
        tooltipLines.add(Component.literal("§7收件人：§b" + pendingItemLine.parentBox.getRecipient()));

        long acceptedTime = pendingItemLine.getAcceptedTime();
        if (acceptedTime > 0) {
            long remaining = getRemainingTicks(acceptedTime);
            if (remaining > 0) {
                tooltipLines.add(Component.literal("§e剩余时间：§f" + formatCountdown(remaining)));
            } else {
                tooltipLines.add(Component.literal("§c已超时！"));
            }
        }

        int secondsLeft = confirmTimer / 20;
        if (isTransferMode) {
            tooltipLines.add(Component.literal("§e点击确认转交委托 (" + secondsLeft + "秒)"));
        } else {
            tooltipLines.add(Component.literal("§a点击确认接取委托 (" + secondsLeft + "秒)"));
        }
        tooltipLines.add(Component.literal("§7按ESC取消"));

        guiGraphics.renderTooltip(this.font, tooltipLines, java.util.Optional.empty(), mouseX, mouseY);
    }

    private void drawHorizontalScrollbar(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.fill(horizontalScrollbarX, horizontalScrollbarY,
                horizontalScrollbarX + horizontalScrollbarWidth, horizontalScrollbarY + HORIZONTAL_SCROLLBAR_HEIGHT,
                HORIZONTAL_SCROLLBAR_COLOR);

        int knobWidth = (int)(horizontalScrollbarWidth * KNOB_WIDTH_RATIO);
        int maxKnobX = horizontalScrollbarX + horizontalScrollbarWidth - knobWidth;
        int knobX = horizontalScrollbarX + (int)(horizontalScrollPosition * (horizontalScrollbarWidth - knobWidth));
        if (knobX < horizontalScrollbarX) knobX = horizontalScrollbarX;
        if (knobX > maxKnobX) knobX = maxKnobX;

        boolean knobHovered = !isConfirming &&
                mouseX >= knobX && mouseX < knobX + knobWidth &&
                mouseY >= horizontalScrollbarY && mouseY < horizontalScrollbarY + HORIZONTAL_SCROLLBAR_HEIGHT;

        int knobColor = knobHovered ? HORIZONTAL_SCROLLBAR_BG_COLOR : 0xFF606060;
        guiGraphics.fill(knobX, horizontalScrollbarY, knobX + knobWidth, horizontalScrollbarY + HORIZONTAL_SCROLLBAR_HEIGHT, knobColor);
    }

    private void renderStorageInfoBox(GuiGraphics guiGraphics, int guiX, int guiY) {
        String infoText = "当前本地存储上限 48000";
        int infoTextWidth = this.font.width(infoText);
        int infoBoxWidth = infoTextWidth + 20;
        int infoBoxHeight = 25;
        int infoBoxX = guiX + 5;
        int infoBoxY = guiY + GUI_HEIGHT - infoBoxHeight - 5;

        guiGraphics.fill(infoBoxX, infoBoxY, infoBoxX + infoBoxWidth, infoBoxY + infoBoxHeight, 0xFF404040);
        guiGraphics.renderOutline(infoBoxX, infoBoxY, infoBoxWidth, infoBoxHeight, 0xFF808080);

        int infoTextX = infoBoxX + 10;
        int infoTextY = infoBoxY + (infoBoxHeight - 9) / 2;
        guiGraphics.drawString(this.font, infoText, infoTextX, infoTextY, 0xFFFFFF, false);
    }

    // ==================== 鼠标和键盘事件 ====================
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isConfirming) {
            if (button == 0) {
                if (minecraft != null && minecraft.player != null && pendingItemLine != null) {
                    if (isPacketSending) {
                        return true;
                    }

                    try {
                        if (pendingItemLine.parentBox.isTransferredBox) {
                            String region = (guiType == REGION_WULING) ? "武陵" : "四号谷地";
                            TransferredRecord record = pendingItemLine.parentBox.transferredRecord;

                            pendingItemLine.parentBox.isAccepted = true;
                            pendingItemLine.parentBox.isCompleted = true;
                            pendingItemLine.isAccepted = true;
                            refreshDisplayData();

                            isPacketSending = true;
                            TaskRequestPacket packet = TaskRequestPacket.acceptTransferred(
                                    playerUUID,
                                    playerName,
                                    region,
                                    record.getPlayerId(),
                                    record.getPlayerName(),
                                    record.getTaskId(),
                                    pendingItemLine.category
                            );
                            PacketDistributor.sendToServer(packet);

                            scheduleDebounceReset();

                        } else {
                            if (!isTransferMode) {
                                pendingItemLine.isAccepted = true;
                                pendingItemLine.parentBox.setCategoryState(pendingItemLine.category, true, false);
                            } else {
                                pendingItemLine.isTransferred = true;
                                pendingItemLine.parentBox.setCategoryState(pendingItemLine.category, true, true);
                            }
                            refreshDisplayData();

                            isPacketSending = true;
                            TaskRequestPacket packet = TaskRequestPacket.operation(
                                    playerUUID, playerName,
                                    pendingItemLine.parentBox.taskIndex,
                                    pendingItemLine.category,
                                    !isTransferMode,
                                    true
                            );
                            PacketDistributor.sendToServer(packet);

                            scheduleDebounceReset();
                        }

                    } catch (Exception e) {
                        System.err.println("发送操作请求失败: " + e.getMessage());
                        isPacketSending = false;
                    }
                }
                isConfirming = false;
                pendingItemLine = null;
                isTransferMode = false;
                return true;
            }
            isConfirming = false;
            pendingItemLine = null;
            isTransferMode = false;
            return true;
        }

        if (selectedTab.equals("运送委托列表") && button == 0) {
            for (ItemLineHitbox hitbox : itemHitboxes) {
                if (mouseX >= hitbox.x1 && mouseX < hitbox.x2 &&
                        mouseY >= hitbox.y1 && mouseY < hitbox.y2) {

                    if (hitbox.canClick()) {
                        pendingItemLine = hitbox;
                        isConfirming = true;
                        isTransferMode = hitbox.isAccepted && !hitbox.isTransferred;
                        confirmTimer = CONFIRM_TIMEOUT;
                        lastTickTime = 0;
                        return true;
                    }
                }
            }

            int knobWidth = (int)(horizontalScrollbarWidth * KNOB_WIDTH_RATIO);
            int knobX = horizontalScrollbarX + (int)(horizontalScrollPosition * (horizontalScrollbarWidth - knobWidth));
            if (mouseX >= knobX && mouseX < knobX + knobWidth &&
                    mouseY >= horizontalScrollbarY && mouseY < horizontalScrollbarY + HORIZONTAL_SCROLLBAR_HEIGHT) {
                isDraggingHorizontalScroll = true;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!isConfirming && isDraggingHorizontalScroll && selectedTab.equals("运送委托列表")) {
            int knobWidth = (int)(horizontalScrollbarWidth * KNOB_WIDTH_RATIO);
            double relativeX = mouseX - horizontalScrollbarX;
            double maxRelativeX = horizontalScrollbarWidth - knobWidth;
            if (maxRelativeX > 0) {
                double newPosition = relativeX / maxRelativeX;
                horizontalScrollPosition = (float) Math.max(0, Math.min(1, newPosition));
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isDraggingHorizontalScroll = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isConfirming && selectedTab.equals("运送委托列表") && horizontalContentWidth > horizontalViewportWidth) {
            float scrollDelta = (float)scrollY * 0.05f;
            horizontalScrollPosition = Math.max(0, Math.min(1, horizontalScrollPosition + scrollDelta));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isConfirming) {
            isConfirming = false;
            pendingItemLine = null;
            isTransferMode = false;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        PlayerTaskDataManager.clearClientCache();
        PlayerTaskDataManager.clearClientTransferredCache();
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}