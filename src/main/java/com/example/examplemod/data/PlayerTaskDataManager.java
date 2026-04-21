package com.example.examplemod.data;

import com.example.examplemod.EndfieldStoreMod;
import com.example.examplemod.common.block.ModBlocks;
import com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity;
import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.network.Diaoduquan.DispatchDataSyncPacket;
import com.example.examplemod.network.WarehouseGUI.TaskSyncPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

@EventBusSubscriber(modid = EndfieldStoreMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class PlayerTaskDataManager {

    static {
        System.out.println("!!! PlayerTaskDataManager 类被加载了 !!!");
    }

    private static final String TASK_SUBFOLDER = "data/tasks";
    private static final String TRANSFERRED_SUBFOLDER = "data/transferred_tasks";
    private static final String TRANSFERRED_WULING_FILE = "wuling.dat";
    private static final String TRANSFERRED_SIHAO_FILE = "sihao.dat";
    private static final int TASK_COUNT = 6;
    private static final int TASK_ID_LENGTH = 6;
    public static final long TICKS_PER_DAY = 24000L;

    private static final int[] TASK_AMOUNTS = {8000, 4000, 2000, 8000, 4000, 2000};
    private static final int[] TASK_REWARDS = {312000, 150787, 104860, 312000, 150787, 104860};
    private static final String[] TASK_REGIONS = {"武陵", "武陵", "武陵", "四号谷地", "四号谷地", "四号谷地"};

    private static final String CATEGORY_RESOURCES = "resources";
    private static final String CATEGORY_FOOD = "food";
    private static final String CATEGORY_TOOLS = "tools";

    private static final List<String> WULING_SENDERS = Arrays.asList("不是废品佬", "莫莉", "陆言");
    private static final List<String> WULING_RECIPIENTS = Arrays.asList("1", "2", "3", "4", "5");
    private static final List<String> SIHAO_SENDERS = Arrays.asList("不是废品佬", "莫莉", "陆言");
    private static final List<String> SIHAO_RECIPIENTS = Arrays.asList("英格", "法比安·柯林斯", "基特", "越医生", "莫莉","陆言","戈里昂","库济米尼奇娜","里斯卡");

    private static final String ROBOT_SENDER = "robot";
    private static final double ROBOT_PROBABILITY = 0.5739;
    private static final int MAX_ROBOT_PER_REGION_PER_DAY = 2;

    private static final long TRANSFERRED_RECORD_EXPIRY_TICKS = TICKS_PER_DAY;

    private static int wulingRobotCountToday = 0;
    private static int sihaoRobotCountToday = 0;
    private static long trackedGameDayForRobot = -1;

    private static MinecraftServer serverInstance;
    private static Path tasksFolderPath;
    private static Path transferredFolderPath;

    private static Map<UUID, PlayerTaskData> serverCache = new ConcurrentHashMap<>();
    private static Map<UUID, PlayerTaskData> clientCache = new ConcurrentHashMap<>();
    private static Map<String, List<TransferredRecord>> clientTransferredCache = new ConcurrentHashMap<>();

    private static List<TransferredRecord> wulingTransferredRecords = new ArrayList<>();
    private static List<TransferredRecord> sihaoTransferredRecords = new ArrayList<>();
    private static boolean transferredRecordsLoaded = false;

    private static long currentGameDay = 0;
    private static int tickCounter = 0;
    private static final int CHECK_INTERVAL = 20;

    private static volatile ExecutorService saveExecutor = null;
    private static final ReentrantLock transferredRecordsLock = new ReentrantLock();

    private static Map<UUID, Map<String, BlockPos>> playerTaskBoxPositions = new ConcurrentHashMap<>();

    private static final List<String> RESOURCES_ITEMS = Arrays.asList(
            "arknights_endfield:aggagrit", "arknights_endfield:aggagrit_block", "arknights_endfield:aggagrit_cluster",
            "arknights_endfield:aketine", "arknights_endfield:aketine_powder", "arknights_endfield:aketine_seed",
            "arknights_endfield:amber_rice", "arknights_endfield:amber_rice_seed", "arknights_endfield:amethyst_bottle",
            "arknights_endfield:amethyst_component", "arknights_endfield:amethyst_fiber", "arknights_endfield:amethyst_ore",
            "arknights_endfield:amethyst_part", "arknights_endfield:amethyst_powder", "arknights_endfield:arts_tube",
            "arknights_endfield:arts_vial", "arknights_endfield:carbon", "arknights_endfield:carbon_powder",
            "arknights_endfield:chitin_bit", "arknights_endfield:citrome", "arknights_endfield:citrome_powder",
            "arknights_endfield:citrome_seed", "arknights_endfield:citromix", "arknights_endfield:cuprium",
            "arknights_endfield:cuprium_component", "arknights_endfield:cuprium_jar", "arknights_endfield:cuprium_ore",
            "arknights_endfield:cuprium_part", "arknights_endfield:cuprium_powder", "arknights_endfield:dense_carbon_powder",
            "arknights_endfield:dense_ferrium_powder", "arknights_endfield:dense_originium_powder", "arknights_endfield:dense_origocrust_powder",
            "arknights_endfield:ferrium", "arknights_endfield:ferrium_bottle", "arknights_endfield:ferrium_component",
            "arknights_endfield:ferrium_ore", "arknights_endfield:ferrium_part", "arknights_endfield:ferrium_powder",
            "arknights_endfield:fillet", "arknights_endfield:firebuckle", "arknights_endfield:firebuckle_powder",
            "arknights_endfield:fluffed_jincao", "arknights_endfield:fluffed_jincao_powder", "arknights_endfield:garden_fried_rice",
            "arknights_endfield:garden_stir_fry", "arknights_endfield:glowbug", "arknights_endfield:grass_chaff",
            "arknights_endfield:ground_buckflower_powder", "arknights_endfield:ground_citrome_powder", "arknights_endfield:hc_battery",
            "arknights_endfield:hollow_bone", "arknights_endfield:hollow_bonechip", "arknights_endfield:industrial_explosive",
            "arknights_endfield:jincao", "arknights_endfield:jincao_drink", "arknights_endfield:jincao_powder",
            "arknights_endfield:jincao_seed", "arknights_endfield:jincao_tea", "arknights_endfield:lc_battery",
            "arknights_endfield:originium_ore", "arknights_endfield:originium_powder", "arknights_endfield:origocrust",
            "arknights_endfield:origocrust_powder", "arknights_endfield:packed_origocrust", "arknights_endfield:redjade_ginseng",
            "arknights_endfield:redjade_ginseng_seed", "arknights_endfield:reed_rye", "arknights_endfield:reed_rye_seed",
            "arknights_endfield:sandleaf", "arknights_endfield:sandleaf_powder", "arknights_endfield:sandleaf_seed",
            "arknights_endfield:savory_fillet", "arknights_endfield:savory_tangbao", "arknights_endfield:savory_tangmian",
            "arknights_endfield:scorchbug", "arknights_endfield:sc_battery", "arknights_endfield:soaked_wood",
            "arknights_endfield:soaked_woodchip", "arknights_endfield:stabilized_carbon", "arknights_endfield:steel",
            "arknights_endfield:steel_bottle", "arknights_endfield:steel_jar", "arknights_endfield:steel_part",
            "arknights_endfield:tartpepper", "arknights_endfield:tartpepper_pickle", "arknights_endfield:tartpepper_salad",
            "arknights_endfield:tartpepper_seed", "arknights_endfield:thorny_yazhen", "arknights_endfield:thorny_yazhen_powder",
            "arknights_endfield:umbraline", "arknights_endfield:wood", "arknights_endfield:yazhen",
            "arknights_endfield:yazhen_powder", "arknights_endfield:yazhen_seed", "arknights_endfield:yazhen_spray_l",
            "arknights_endfield:yazhen_spray_s", "arknights_endfield:yazhen_syringe_a", "arknights_endfield:yazhen_syringe_c"
    );

    private static final List<String> FOOD_ITEMS = Arrays.asList(
            "arknights_endfield:ashpin_remedy", "arknights_endfield:bizarrotack", "arknights_endfield:bizarro_chili",
            "arknights_endfield:blanched_remedy", "arknights_endfield:buckflower", "arknights_endfield:buckflower_powder",
            "arknights_endfield:buckflower_seed", "arknights_endfield:buckpill_l", "arknights_endfield:buckpill_rf",
            "arknights_endfield:buckpill_s", "arknights_endfield:buck_capsule_a", "arknights_endfield:buck_capsule_b",
            "arknights_endfield:buck_capsule_c", "arknights_endfield:bugtack", "arknights_endfield:canned_citrome_a",
            "arknights_endfield:canned_citrome_b", "arknights_endfield:canned_citrome_c", "arknights_endfield:cartilage_bit",
            "arknights_endfield:cartilage_tack", "arknights_endfield:citrobucky_mix", "arknights_endfield:citrome_jam",
            "arknights_endfield:citrome_jelly", "arknights_endfield:citrome_pudding", "arknights_endfield:citromix_l",
            "arknights_endfield:citromix_rf", "arknights_endfield:citromix_ss", "arknights_endfield:coarse_flatbread",
            "arknights_endfield:corrective_remedy", "arknights_endfield:fillet_confit", "arknights_endfield:firestove_rice",
            "arknights_endfield:firetack", "arknights_endfield:fortifying_infusion", "arknights_endfield:ginseng_meat_stew",
            "arknights_endfield:hot_crunchy_ribs", "arknights_endfield:jincao_infusion", "arknights_endfield:jincao_tisane",
            "arknights_endfield:kunst_tube", "arknights_endfield:kunst_vial", "arknights_endfield:meat_stir_fry",
            "arknights_endfield:mossfield_pie", "arknights_endfield:perplexing_medication", "arknights_endfield:preserve_stew",
            "arknights_endfield:sensory_remedy", "arknights_endfield:smoked_riceball", "arknights_endfield:tartpepper_pickle",
            "arknights_endfield:tartpepper_salad", "arknights_endfield:valley_graybread", "arknights_endfield:wuling_fried_rice"
    );

    private static final List<String> TOOLS_ITEMS = Arrays.asList(
            "arknights_endfield:cryston_bottle", "arknights_endfield:cryston_component",
            "arknights_endfield:cryston_fiber", "arknights_endfield:cryston_part", "arknights_endfield:cryston_powder"
    );

    private static final Random RANDOM = new Random();

    public static class PlayerTaskData {
        private final UUID playerId;
        private final String playerName;
        private final List<Task> tasks = new ArrayList<>();
        private boolean dirty = false;

        public PlayerTaskData(UUID playerId, String playerName) {
            this.playerId = playerId;
            this.playerName = playerName;
        }

        public UUID getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public List<Task> getTasks() { return tasks; }
        public boolean isDirty() { return dirty; }
        public void setDirty(boolean dirty) { this.dirty = dirty; }

        public Task getTask(int index) {
            if (index >= 0 && index < tasks.size()) {
                return tasks.get(index);
            }
            return null;
        }

        public void markDirty() { this.dirty = true; }

        public List<Task> getWulingTasks() {
            if (tasks.size() >= 3) {
                return tasks.subList(0, 3);
            }
            return new ArrayList<>();
        }

        public List<Task> getSihaoTasks() {
            if (tasks.size() >= 6) {
                return tasks.subList(3, 6);
            }
            return new ArrayList<>();
        }

        public CompoundTag toNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("playerId", playerId);
            tag.putString("playerName", playerName);
            ListTag tasksList = new ListTag();
            for (Task task : tasks) {
                tasksList.add(task.toNBT());
            }
            tag.put("tasks", tasksList);
            return tag;
        }

        public static PlayerTaskData fromNBT(CompoundTag tag, UUID playerId, String playerName) {
            PlayerTaskData data = new PlayerTaskData(playerId, playerName);
            data.getTasks().clear();
            if (tag.contains("tasks")) {
                ListTag tasksList = tag.getList("tasks", 10);
                for (int i = 0; i < tasksList.size(); i++) {
                    CompoundTag taskTag = tasksList.getCompound(i);
                    Task task = Task.fromNBT(taskTag);
                    data.getTasks().add(task);
                }
            }
            return data;
        }
    }

    public static class TransferredRecord {
        private final UUID playerId;
        private final String playerName;
        private final String taskId;
        private final int reward;
        private final String sender;
        private final String recipient;
        private final String category;
        private final String itemId;
        private final int count;
        private long transferredTime;
        private boolean accepted;
        private boolean completed;
        private boolean failed;
        private String acceptedBy;
        private UUID acceptedByUUID;
        private long acceptDay;
        private boolean needRefresh;

        public TransferredRecord(UUID playerId, String playerName, String taskId, int reward,
                                 String sender, String recipient, String category, String itemId, int count,
                                 long transferredTime) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.taskId = taskId;
            this.reward = reward;
            this.sender = sender;
            this.recipient = recipient;
            this.category = category;
            this.itemId = itemId;
            this.count = count;
            this.transferredTime = transferredTime;
            this.accepted = false;
            this.completed = false;
            this.failed = false;
            this.acceptedBy = "";
            this.acceptedByUUID = null;
            this.acceptDay = -1;
            this.needRefresh = false;
        }

        public TransferredRecord(UUID playerId, String playerName, String taskId, int reward,
                                 String sender, String recipient, String category, String itemId, int count,
                                 long transferredTime, boolean accepted, boolean completed, boolean failed,
                                 String acceptedBy, UUID acceptedByUUID, long acceptDay, boolean needRefresh) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.taskId = taskId;
            this.reward = reward;
            this.sender = sender;
            this.recipient = recipient;
            this.category = category;
            this.itemId = itemId;
            this.count = count;
            this.transferredTime = transferredTime;
            this.accepted = accepted;
            this.completed = completed;
            this.failed = failed;
            this.acceptedBy = acceptedBy;
            this.acceptedByUUID = acceptedByUUID;
            this.acceptDay = acceptDay;
            this.needRefresh = needRefresh;
        }

        public UUID getPlayerId() { return playerId; }
        public String getPlayerName() { return playerName; }
        public String getTaskId() { return taskId; }
        public int getReward() { return reward; }
        public String getSender() { return sender; }
        public String getRecipient() { return recipient; }
        public String getCategory() { return category; }
        public String getItemId() { return itemId; }
        public int getCount() { return count; }
        public long getTransferredTime() { return transferredTime; }
        public void setTransferredTime(long transferredTime) { this.transferredTime = transferredTime; }
        public boolean isAccepted() { return accepted; }
        public boolean isCompleted() { return completed; }
        public boolean isFailed() { return failed; }
        public void setFailed(boolean failed) { this.failed = failed; }
        public String getAcceptedBy() { return acceptedBy; }
        public UUID getAcceptedByUUID() { return acceptedByUUID; }
        public long getAcceptDay() { return acceptDay; }
        public boolean isNeedRefresh() { return needRefresh; }
        public void setNeedRefresh(boolean needRefresh) { this.needRefresh = needRefresh; }

        public void setAccepted(boolean accepted) { this.accepted = accepted; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public void setAcceptedBy(String acceptedBy) { this.acceptedBy = acceptedBy; }
        public void setAcceptedByUUID(UUID acceptedByUUID) { this.acceptedByUUID = acceptedByUUID; }
        public void setAcceptDay(long acceptDay) { this.acceptDay = acceptDay; }

        public CompoundTag toNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("playerId", playerId);
            tag.putString("playerName", playerName);
            tag.putString("taskId", taskId);
            tag.putInt("reward", reward);
            tag.putString("sender", sender);
            tag.putString("recipient", recipient);
            tag.putString("category", category);
            tag.putString("itemId", itemId);
            tag.putInt("count", count);
            tag.putLong("transferredTime", transferredTime);
            tag.putBoolean("accepted", accepted);
            tag.putBoolean("completed", completed);
            tag.putBoolean("failed", failed);
            tag.putString("acceptedBy", acceptedBy != null ? acceptedBy : "");
            if (acceptedByUUID != null) {
                tag.putUUID("acceptedByUUID", acceptedByUUID);
            }
            tag.putLong("acceptDay", acceptDay);
            tag.putBoolean("needRefresh", needRefresh);
            return tag;
        }

        public static TransferredRecord fromNBT(CompoundTag tag) {
            boolean accepted = tag.contains("accepted") ? tag.getBoolean("accepted") : false;
            boolean completed = tag.contains("completed") ? tag.getBoolean("completed") : false;
            boolean failed = tag.contains("failed") ? tag.getBoolean("failed") : false;
            String acceptedBy = tag.contains("acceptedBy") ? tag.getString("acceptedBy") : "";
            UUID acceptedByUUID = tag.contains("acceptedByUUID") ? tag.getUUID("acceptedByUUID") : null;
            long acceptDay = tag.contains("acceptDay") ? tag.getLong("acceptDay") : -1;
            boolean needRefresh = tag.contains("needRefresh") ? tag.getBoolean("needRefresh") : false;

            return new TransferredRecord(
                    tag.getUUID("playerId"),
                    tag.getString("playerName"),
                    tag.getString("taskId"),
                    tag.getInt("reward"),
                    tag.getString("sender"),
                    tag.getString("recipient"),
                    tag.getString("category"),
                    tag.getString("itemId"),
                    tag.getInt("count"),
                    tag.getLong("transferredTime"),
                    accepted,
                    completed,
                    failed,
                    acceptedBy,
                    acceptedByUUID,
                    acceptDay,
                    needRefresh
            );
        }
    }

    public static class TaskCategory {
        private String category;
        private String itemId;
        private int count;
        private boolean accepted;
        private boolean transferred;
        private boolean completed;
        private boolean failed;
        private long lastUpdateTime;
        private boolean needRefresh;

        public TaskCategory() {
            this.category = "";
            this.itemId = "";
            this.count = 0;
            this.accepted = false;
            this.transferred = false;
            this.completed = false;
            this.failed = false;
            this.lastUpdateTime = -1;
            this.needRefresh = false;
        }

        public TaskCategory(String category, String itemId, int count) {
            this.category = category;
            this.itemId = itemId;
            this.count = count;
            this.accepted = false;
            this.transferred = false;
            this.completed = false;
            this.failed = false;
            this.lastUpdateTime = -1;
            this.needRefresh = false;
        }

        public TaskCategory(String category, String itemId, int count, boolean accepted, boolean transferred, boolean completed, boolean failed, long lastUpdateTime, boolean needRefresh) {
            this.category = category;
            this.itemId = itemId;
            this.count = count;
            this.accepted = accepted;
            this.transferred = transferred;
            this.completed = completed;
            this.failed = failed;
            this.lastUpdateTime = lastUpdateTime;
            this.needRefresh = needRefresh;
        }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getItemId() { return itemId; }
        public void setItemId(String itemId) { this.itemId = itemId; }
        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
        public boolean isAccepted() { return accepted; }
        public void setAccepted(boolean accepted) { this.accepted = accepted; }
        public boolean isTransferred() { return transferred; }
        public void setTransferred(boolean transferred) { this.transferred = transferred; }
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public boolean isFailed() { return failed; }
        public void setFailed(boolean failed) { this.failed = failed; }
        public long getLastUpdateTime() { return lastUpdateTime; }
        public void setLastUpdateTime(long lastUpdateTime) { this.lastUpdateTime = lastUpdateTime; }
        public boolean isNeedRefresh() { return needRefresh; }
        public void setNeedRefresh(boolean needRefresh) { this.needRefresh = needRefresh; }

        public void reset() {
            this.accepted = false;
            this.transferred = false;
            this.completed = false;
            this.failed = false;
            this.lastUpdateTime = -1;
            this.needRefresh = false;
        }

        public CompoundTag toNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putString("category", category);
            tag.putString("itemId", itemId);
            tag.putInt("count", count);
            tag.putBoolean("accepted", accepted);
            tag.putBoolean("transferred", transferred);
            tag.putBoolean("completed", completed);
            tag.putBoolean("failed", failed);
            tag.putLong("lastUpdateTime", lastUpdateTime);
            tag.putBoolean("needRefresh", needRefresh);
            return tag;
        }

        public static TaskCategory fromNBT(CompoundTag tag) {
            String category = tag.getString("category");
            String itemId = tag.getString("itemId");
            int count = tag.getInt("count");
            boolean accepted = tag.contains("accepted") ? tag.getBoolean("accepted") : false;
            boolean transferred = tag.contains("transferred") ? tag.getBoolean("transferred") : false;
            boolean completed = tag.contains("completed") ? tag.getBoolean("completed") : false;
            boolean failed = tag.contains("failed") ? tag.getBoolean("failed") : false;
            long lastUpdateTime = tag.contains("lastUpdateTime") ? tag.getLong("lastUpdateTime") : -1;
            boolean needRefresh = tag.contains("needRefresh") ? tag.getBoolean("needRefresh") : false;
            return new TaskCategory(category, itemId, count, accepted, transferred, completed, failed, lastUpdateTime, needRefresh);
        }
    }

    public static class Task {
        private String taskId;
        private int reward;
        private String region;
        private String sender;
        private String recipient;
        private final List<TaskCategory> categories = new ArrayList<>();
        private boolean completed;
        private String acceptedBy;

        public Task() {
            this.taskId = generateRandomTaskId();
            this.reward = 0;
            this.region = "";
            this.sender = "";
            this.recipient = "";
            this.completed = false;
            this.acceptedBy = "";
        }

        public Task(String taskId, int reward, String region, String sender, String recipient) {
            this.taskId = taskId;
            this.reward = reward;
            this.region = region;
            this.sender = sender;
            this.recipient = recipient;
            this.completed = false;
            this.acceptedBy = "";
        }

        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }
        public int getReward() { return reward; }
        public void setReward(int reward) { this.reward = reward; }
        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }
        public String getSender() { return sender; }
        public void setSender(String sender) { this.sender = sender; }
        public String getRecipient() { return recipient; }
        public void setRecipient(String recipient) { this.recipient = recipient; }
        public List<TaskCategory> getCategories() { return categories; }
        public boolean isCompleted() { return completed; }
        public void setCompleted(boolean completed) { this.completed = completed; }
        public String getAcceptedBy() { return acceptedBy; }
        public void setAcceptedBy(String acceptedBy) { this.acceptedBy = acceptedBy; }

        public TaskCategory getCategory(String categoryName) {
            for (TaskCategory category : categories) {
                if (category.getCategory().equals(categoryName)) {
                    return category;
                }
            }
            return null;
        }

        public void addCategory(TaskCategory category) {
            categories.add(category);
        }

        public boolean isRobotTask() {
            return ROBOT_SENDER.equals(sender) && ROBOT_SENDER.equals(recipient);
        }

        public void refreshItems() {
            for (TaskCategory category : categories) {
                if (!category.isAccepted() && !category.isTransferred() && !category.isFailed()) {
                    switch (category.getCategory()) {
                        case CATEGORY_RESOURCES:
                            category.setItemId(getRandomItemFromCategory(CATEGORY_RESOURCES));
                            break;
                        case CATEGORY_FOOD:
                            category.setItemId(getRandomItemFromCategory(CATEGORY_FOOD));
                            break;
                        case CATEGORY_TOOLS:
                            category.setItemId(getRandomItemFromCategory(CATEGORY_TOOLS));
                            break;
                    }
                }
            }
        }

        public boolean checkAndUpdateCompletion() {
            boolean allCompleted = true;
            for (TaskCategory category : categories) {
                if (category != null && !category.isCompleted() && !category.isFailed()) {
                    allCompleted = false;
                    break;
                }
            }
            boolean wasCompleted = this.completed;
            this.completed = allCompleted && !categories.isEmpty();
            return this.completed && !wasCompleted;
        }

        public void fullReset(String region, int taskIndex) {
            this.completed = false;
            this.acceptedBy = "";

            for (TaskCategory cat : this.categories) {
                if (cat != null) {
                    cat.reset();
                    int taskAmount = TASK_AMOUNTS[taskIndex];
                    cat.setItemId(getRandomItemFromCategory(cat.getCategory()));
                    cat.setCount(taskAmount);
                }
            }

            generateSenderAndRecipient(this, region, taskIndex);
        }

        public CompoundTag toNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putString("taskId", taskId);
            tag.putInt("reward", reward);
            tag.putString("region", region);
            tag.putString("sender", sender);
            tag.putString("recipient", recipient);
            tag.putBoolean("completed", completed);
            if (acceptedBy != null && !acceptedBy.isEmpty()) {
                tag.putString("acceptedBy", acceptedBy);
            }

            ListTag categoriesList = new ListTag();
            for (TaskCategory category : categories) {
                categoriesList.add(category.toNBT());
            }
            tag.put("categories", categoriesList);

            return tag;
        }

        public static Task fromNBT(CompoundTag tag) {
            String taskId = tag.getString("taskId");
            int reward = tag.getInt("reward");
            String region = tag.getString("region");
            String sender = tag.contains("sender") ? tag.getString("sender") : "";
            String recipient = tag.contains("recipient") ? tag.getString("recipient") : "";
            boolean completed = tag.contains("completed") ? tag.getBoolean("completed") : false;
            String acceptedBy = tag.contains("acceptedBy") ? tag.getString("acceptedBy") : "";

            Task task = new Task(taskId, reward, region, sender, recipient);
            task.setCompleted(completed);
            task.setAcceptedBy(acceptedBy);

            if (tag.contains("categories")) {
                ListTag categoriesList = tag.getList("categories", 10);
                for (int i = 0; i < categoriesList.size(); i++) {
                    CompoundTag categoryTag = categoriesList.getCompound(i);
                    task.addCategory(TaskCategory.fromNBT(categoryTag));
                }
            }

            return task;
        }
    }

    private static boolean clearExpiredKuaidiFromInventory(ServerPlayer player, String taskId, String category) {
        if (player == null) return false;

        boolean cleared = false;
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == ModItems.KUAIDI.get()) {
                CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                if (customData != null && !customData.isEmpty()) {
                    CompoundTag tag = customData.copyTag();
                    String itemTaskId = tag.getString("TaskId");
                    if (taskId.equals(itemTaskId)) {
                        inventory.setItem(i, ItemStack.EMPTY);
                        cleared = true;
                    }
                }
            }
        }

        if (cleared) {
            syncInventoryToClient(player);
        }
        return cleared;
    }

    private static void syncInventoryToClient(ServerPlayer player) {
        if (player != null) {
            player.inventoryMenu.broadcastChanges();
        }
    }

    private static void clearAllExpiredKuaidiInRegion(ServerPlayer player, String region) {
        if (player == null) return;

        boolean cleared = false;
        Inventory inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() == ModItems.KUAIDI.get()) {
                CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
                if (customData != null && !customData.isEmpty()) {
                    CompoundTag tag = customData.copyTag();
                    String itemTaskId = tag.getString("TaskId");

                    if (isTaskIdInRegion(itemTaskId, region)) {
                        inventory.setItem(i, ItemStack.EMPTY);
                        cleared = true;
                    }
                }
            }
        }

        if (cleared) {
            syncInventoryToClient(player);
        }
    }

    private static boolean isTaskIdInRegion(String taskId, String region) {
        if (taskId == null || region == null) return false;

        for (PlayerTaskData data : serverCache.values()) {
            for (Task task : data.getTasks()) {
                if (task != null && task.getTaskId().equals(taskId)) {
                    return region.equals(task.getRegion());
                }
            }
        }
        return false;
    }

    private static void syncDispatchDataToClient(UUID playerId) {
        if (serverInstance == null) return;

        ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
        if (player == null) return;

        DispatchScrollSystem system = DispatchScrollSystem.getInstance();
        long wuling = system.getWulingByUUID(playerId);
        long sihao = system.getSihaoByUUID(playerId);

        DispatchDataSyncPacket.sendToPlayer(player, wuling, sihao);
    }

    private static synchronized ExecutorService getSaveExecutor() {
        if (saveExecutor == null || saveExecutor.isShutdown() || saveExecutor.isTerminated()) {
            saveExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                t.setName("PlayerTaskData-Save");
                return t;
            });
        }
        return saveExecutor;
    }

    private static synchronized void shutdownSaveExecutor() {
        if (saveExecutor != null && !saveExecutor.isShutdown()) {
            saveExecutor.shutdown();
            try {
                if (!saveExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    saveExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                saveExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        saveExecutor = null;
    }

    private static void storeBoxPosition(UUID playerId, String taskKey, BlockPos pos) {
        playerTaskBoxPositions.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).put(taskKey, pos);
    }

    private static BlockPos getBoxPosition(UUID playerId, String taskKey) {
        Map<String, BlockPos> playerBoxes = playerTaskBoxPositions.get(playerId);
        if (playerBoxes != null) {
            return playerBoxes.get(taskKey);
        }
        return null;
    }

    private static void removeBoxPosition(UUID playerId, String taskKey) {
        Map<String, BlockPos> playerBoxes = playerTaskBoxPositions.get(playerId);
        if (playerBoxes != null) {
            playerBoxes.remove(taskKey);
            if (playerBoxes.isEmpty()) {
                playerTaskBoxPositions.remove(playerId);
            }
        }
    }

    private static void destroyKuaidiXiangBox(Level level, BlockPos pos) {
        if (level != null && pos != null) {
            level.destroyBlock(pos, false);
        }
    }

    private static void spawnKuaidiXiangAtPlayer(ServerPlayer player, Task task, TaskCategory taskCategory, String category, String playerName) {
        try {
            BlockPos playerPos = player.blockPosition();
            Level level = player.serverLevel();

            BlockPos spawnPos = findSuitablePosition(level, playerPos, player.getDirection());

            if (spawnPos == null) {
                return;
            }

            level.setBlock(spawnPos, ModBlocks.KUAIDI_XIANG.get().defaultBlockState(), 3);

            if (level.getBlockEntity(spawnPos) instanceof KuaidiXiangBlockEntity blockEntity) {
                long currentTick = getCurrentTickTime();
                blockEntity.setTaskData(
                        task.getTaskId(),
                        category,
                        taskCategory.getItemId(),
                        taskCategory.getCount(),
                        player.getUUID(),
                        playerName,
                        task.getReward(),
                        task.getSender(),
                        task.getRecipient(),
                        task.getRegion(),
                        currentTick
                );
                blockEntity.setChanged();

                String taskKey = task.getTaskId() + "_" + category;
                storeBoxPosition(player.getUUID(), taskKey, spawnPos);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static BlockPos findSuitablePosition(Level level, BlockPos playerPos, Direction facing) {
        List<BlockPos> candidates = new ArrayList<>();

        candidates.add(playerPos.relative(facing));
        candidates.add(playerPos.relative(facing.getOpposite()));
        candidates.add(playerPos.above());
        candidates.add(playerPos.below());
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            candidates.add(playerPos.relative(dir));
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            candidates.add(playerPos.relative(dir).above());
            candidates.add(playerPos.relative(dir).below());
        }

        for (BlockPos pos : candidates) {
            if (isPositionValidForBlock(level, pos)) {
                return pos;
            }
        }

        BlockPos groundPos = findGroundBelow(level, playerPos);
        if (groundPos != null && isPositionValidForBlock(level, groundPos)) {
            return groundPos;
        }

        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                BlockPos pos = playerPos.offset(x, 0, z);
                if (isPositionValidForBlock(level, pos)) {
                    return pos;
                }
                BlockPos posAbove = pos.above();
                if (isPositionValidForBlock(level, posAbove)) {
                    return posAbove;
                }
            }
        }

        return null;
    }

    private static BlockPos findGroundBelow(Level level, BlockPos playerPos) {
        for (int y = playerPos.getY() - 1; y > level.getMinBuildHeight(); y--) {
            BlockPos checkPos = new BlockPos(playerPos.getX(), y, playerPos.getZ());
            BlockState state = level.getBlockState(checkPos);
            if (!state.isAir() && state.isSolid() && state.canOcclude()) {
                BlockPos abovePos = checkPos.above();
                if (level.getBlockState(abovePos).isAir()) {
                    return abovePos;
                }
            }
        }
        return null;
    }

    private static boolean isPositionValidForBlock(Level level, BlockPos pos) {
        if (pos == null) return false;

        if (!level.isInWorldBounds(pos)) return false;

        BlockState targetState = level.getBlockState(pos);
        if (!targetState.isAir() && !targetState.canBeReplaced()) return false;

        BlockState belowState = level.getBlockState(pos.below());
        if (belowState.isAir()) return false;

        if (!belowState.isSolid() && !belowState.isFaceSturdy(level, pos.below(), Direction.UP)) return false;

        BlockState aboveState = level.getBlockState(pos.above());
        if (!aboveState.isAir() && !aboveState.canBeReplaced()) return false;

        return true;
    }

    public static long getTicksPerDay() { return TICKS_PER_DAY; }

    public static long getCurrentTickTime() {
        if (serverInstance == null) return 0;
        return serverInstance.overworld().getDayTime();
    }

    public static long getCurrentGameDay() {
        if (serverInstance == null) return 0;
        return serverInstance.overworld().getDayTime() / TICKS_PER_DAY;
    }

    public static PlayerTaskData getPlayerTaskData(UUID playerId, String playerName) {
        if (serverInstance == null) {
            return clientCache.get(playerId);
        }
        return getPlayerTaskDataServer(playerId, playerName);
    }

    public static PlayerTaskData getPlayerTaskDataServer(UUID playerId) {
        return getPlayerTaskDataServer(playerId, null);
    }

    public static PlayerTaskData getPlayerTaskDataServer(UUID playerId, String playerName) {
        return loadOrCreatePlayerTaskData(playerId, playerName);
    }

    public static boolean hasPlayerTaskData(UUID playerId) {
        return serverCache.containsKey(playerId);
    }

    public static void removePlayerTaskDataFromCache(UUID playerId) {
        serverCache.remove(playerId);
    }

    public static void requestPlayerTaskData(UUID playerId) {
        if (serverInstance == null) return;

        PlayerTaskData data = getPlayerTaskDataServer(playerId);
        if (data == null) return;

        ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
        if (player != null && player.isAlive()) {
            long serverTickTime = getCurrentTickTime();
            PacketDistributor.sendToPlayer(player, new TaskSyncPacket(data, serverTickTime));
        }
    }

    public static void requestTransferredRecords(ServerPlayer player, String region) {
        if (player == null || !player.isAlive()) return;

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> records;
            if ("武陵".equals(region)) {
                records = new ArrayList<>(wulingTransferredRecords);
            } else {
                records = new ArrayList<>(sihaoTransferredRecords);
            }
            long serverTickTime = getCurrentTickTime();
            PacketDistributor.sendToPlayer(player, new TaskSyncPacket(region, records, serverTickTime));
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void broadcastTransferredRecordsUpdate(String region) {
        if (serverInstance == null) return;

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> records;
            if ("武陵".equals(region)) {
                records = new ArrayList<>(wulingTransferredRecords);
            } else {
                records = new ArrayList<>(sihaoTransferredRecords);
            }

            long serverTickTime = getCurrentTickTime();
            TaskSyncPacket packet = new TaskSyncPacket(region, records, serverTickTime);

            for (ServerPlayer player : serverInstance.getPlayerList().getPlayers()) {
                if (player != null && player.isAlive()) {
                    PacketDistributor.sendToPlayer(player, packet);
                }
            }
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void updateClientCache(UUID playerId, String playerName, CompoundTag taskData) {
        PlayerTaskData data = PlayerTaskData.fromNBT(taskData, playerId, playerName);
        clientCache.put(playerId, data);
    }

    public static void refreshClientCache(UUID playerId) {
        if (serverInstance == null) return;

        PlayerTaskData data = getPlayerTaskDataServer(playerId);
        if (data == null) return;

        ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
        if (player != null && player.isAlive()) {
            long serverTickTime = getCurrentTickTime();
            PacketDistributor.sendToPlayer(player, new TaskSyncPacket(data, serverTickTime));
        }
    }

    public static void updateTransferredRecordsClient(String region, List<TransferredRecord> records) {
        clientTransferredCache.put(region, new ArrayList<>(records));
    }

    public static void clearClientTransferredCache() {
        clientTransferredCache.clear();
    }

    public static List<TransferredRecord> getTransferredRecords(String region) {
        if (serverInstance == null) {
            List<TransferredRecord> cached = clientTransferredCache.get(region);
            if (cached != null) {
                return new ArrayList<>(cached);
            }
            return new ArrayList<>();
        }

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            if ("武陵".equals(region)) {
                return new ArrayList<>(wulingTransferredRecords);
            } else if ("四号谷地".equals(region)) {
                return new ArrayList<>(sihaoTransferredRecords);
            }
            return new ArrayList<>();
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static List<TransferredRecord> getUnacceptedTransferredRecords(String region) {
        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> result = new ArrayList<>();
            if ("武陵".equals(region)) {
                for (TransferredRecord record : wulingTransferredRecords) {
                    if (!record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                        result.add(record);
                    }
                }
            } else if ("四号谷地".equals(region)) {
                for (TransferredRecord record : sihaoTransferredRecords) {
                    if (!record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                        result.add(record);
                    }
                }
            }
            return result;
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static String getCategoryDisplayName(String category) {
        switch (category) {
            case CATEGORY_RESOURCES: return "资源材料";
            case CATEGORY_FOOD: return "食物药剂";
            case CATEGORY_TOOLS: return "工具装备";
            default: return category;
        }
    }

    public static void setCategoryAcceptedServer(UUID playerId, String playerName, int taskIndex, String category, boolean accepted) {
        if (serverInstance == null) return;

        PlayerTaskData data = getPlayerTaskDataServer(playerId, playerName);
        if (data == null) return;
        Task task = data.getTask(taskIndex);
        if (task == null) return;

        TaskCategory taskCategory = task.getCategory(category);
        if (taskCategory == null) return;

        long currentTick = getCurrentTickTime();

        if (accepted) {
            taskCategory.setAccepted(true);
            taskCategory.setFailed(false);
            taskCategory.setLastUpdateTime(currentTick);
            task.setAcceptedBy(playerName);
            data.markDirty();

            ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
            if (player != null) {
                spawnKuaidiXiangAtPlayer(player, task, taskCategory, category, playerName);
            }
        } else {
            taskCategory.setAccepted(false);
            taskCategory.setLastUpdateTime(-1);
            task.setAcceptedBy("");
            data.markDirty();
        }

        savePlayerTaskDataAsync(playerId);
        broadcastPlayerDataUpdate(playerId, playerName, data);
    }

    public static void setCategoryTransferredServer(UUID playerId, String playerName, int taskIndex, String category, boolean transferred) {
        if (serverInstance == null) {
            return;
        }

        PlayerTaskData data = getPlayerTaskDataServer(playerId, playerName);
        if (data == null) {
            return;
        }
        Task task = data.getTask(taskIndex);
        if (task == null) {
            return;
        }

        TaskCategory taskCategory = task.getCategory(category);
        if (taskCategory == null) {
            return;
        }

        String region = task.getRegion();
        long currentTick = getCurrentTickTime();

        if (transferred) {
            String taskKey = task.getTaskId() + "_" + category;
            BlockPos boxPos = getBoxPosition(playerId, taskKey);

            if (boxPos != null) {
                Level level = serverInstance.overworld();
                if (level != null) {
                    level.destroyBlock(boxPos, false);
                    removeBoxPosition(playerId, taskKey);
                }
            }

            if (!taskCategory.isTransferred()) {
                TransferredRecord record = new TransferredRecord(
                        playerId, playerName,
                        task.getTaskId(),
                        task.getReward(),
                        task.getSender(),
                        task.getRecipient(),
                        category,
                        taskCategory.getItemId(),
                        taskCategory.getCount(),
                        currentTick
                );
                saveTransferredRecordAsync(region, record);
            }

            taskCategory.setTransferred(true);
            taskCategory.setCompleted(false);
            taskCategory.setFailed(false);
            taskCategory.setLastUpdateTime(currentTick);
            data.markDirty();

            broadcastTransferredRecordsUpdate(region);
        }

        savePlayerTaskDataAsync(playerId);
        broadcastPlayerDataUpdate(playerId, playerName, data);

        task.checkAndUpdateCompletion();
    }

    public static void setCategoryFailedServer(UUID playerId, String playerName, int taskIndex, String category, boolean failed) {
        if (serverInstance == null) return;

        PlayerTaskData data = getPlayerTaskDataServer(playerId, playerName);
        if (data == null) return;
        Task task = data.getTask(taskIndex);
        if (task == null) return;

        TaskCategory taskCategory = task.getCategory(category);
        if (taskCategory == null) return;

        if (failed) {
            taskCategory.setFailed(true);
            taskCategory.setAccepted(false);
            taskCategory.setTransferred(false);
            taskCategory.setCompleted(false);
            taskCategory.setLastUpdateTime(-1);
            data.markDirty();
        } else {
            taskCategory.setFailed(false);
            data.markDirty();
        }

        savePlayerTaskDataAsync(playerId);
        broadcastPlayerDataUpdate(playerId, playerName, data);

        task.checkAndUpdateCompletion();
    }

    /**
     * 根据物品的 NBT 标记对应的委托物品为失败
     * @param taskId 委托ID
     * @param itemId 物品ID
     * @param player 玩家
     */
    public static void markTaskCategoryFailedByItem(String taskId, String itemId, ServerPlayer player) {
        if (player == null) return;

        UUID playerId = player.getUUID();
        String playerName = player.getName().getString();

        PlayerTaskData data = getPlayerTaskDataServer(playerId, playerName);
        if (data == null) return;

        // 遍历玩家的所有任务
        for (int taskIndex = 0; taskIndex < data.getTasks().size(); taskIndex++) {
            Task task = data.getTask(taskIndex);
            if (task != null && task.getTaskId().equals(taskId)) {
                // 找到对应的委托，遍历三个物品分类
                for (TaskCategory category : task.getCategories()) {
                    if (category != null && category.getItemId().equals(itemId)) {
                        // 标记为失败
                        category.setFailed(true);
                        category.setAccepted(false);
                        category.setTransferred(false);
                        category.setCompleted(false);
                        category.setLastUpdateTime(-1);
                        data.markDirty();
                        savePlayerTaskDataAsync(playerId);

                        // 广播更新
                        broadcastPlayerDataUpdate(playerId, playerName, data);

                        // 检查并刷新
                        task.checkAndUpdateCompletion();

                        EndfieldStoreMod.LOGGER.info("【调试】委托物品标记为失败 - taskId: {}, itemId: {}, player: {}",
                                taskId, itemId, playerName);
                        return;
                    }
                }
                break;
            }
        }
    }

    private static void broadcastPlayerDataUpdate(UUID playerId, String playerName, PlayerTaskData data) {
        if (serverInstance == null) return;

        long serverTickTime = getCurrentTickTime();
        TaskSyncPacket packet = new TaskSyncPacket(data, serverTickTime);

        for (ServerPlayer player : serverInstance.getPlayerList().getPlayers()) {
            if (player != null && player.isAlive()) {
                PacketDistributor.sendToPlayer(player, packet);
            }
        }

        updateClientCache(playerId, playerName, data.toNBT());
    }

    private static void sendPlayerDataUpdate(UUID targetPlayerId, PlayerTaskData data) {
        if (serverInstance == null || targetPlayerId == null || data == null) return;

        ServerPlayer targetPlayer = serverInstance.getPlayerList().getPlayer(targetPlayerId);
        if (targetPlayer != null && targetPlayer.isAlive()) {
            long serverTickTime = getCurrentTickTime();
            TaskSyncPacket packet = new TaskSyncPacket(data, serverTickTime);
            PacketDistributor.sendToPlayer(targetPlayer, packet);
            updateClientCache(data.getPlayerId(), data.getPlayerName(), data.toNBT());
        }
    }

    public static boolean acceptTransferredTask(UUID playerId, String playerName, String region,
                                                UUID originalOwnerId, String originalOwnerName,
                                                String taskId, String category) {
        if (serverInstance == null) return false;

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList;
            if ("武陵".equals(region)) {
                targetList = wulingTransferredRecords;
            } else {
                targetList = sihaoTransferredRecords;
            }

            TransferredRecord foundRecord = null;
            for (TransferredRecord record : targetList) {
                if (record.getPlayerId().equals(originalOwnerId) &&
                        record.getTaskId().equals(taskId) &&
                        record.getCategory().equals(category) &&
                        !record.isAccepted() && !record.isFailed()) {
                    foundRecord = record;
                    break;
                }
            }

            if (foundRecord == null) return false;

            long currentTick = getCurrentTickTime();
            long currentDay = getCurrentGameDay();

            foundRecord.setAccepted(true);
            foundRecord.setFailed(false);
            foundRecord.setAcceptedBy(playerName);
            foundRecord.setAcceptedByUUID(playerId);
            foundRecord.setNeedRefresh(false);
            foundRecord.setAcceptDay(currentDay);

            saveTransferredRecordsToDisk(region);
            broadcastTransferredRecordsUpdate(region);

            PlayerTaskData originalOwnerData = getPlayerTaskDataServer(originalOwnerId, originalOwnerName);
            if (originalOwnerData != null) {
                for (Task task : originalOwnerData.getTasks()) {
                    if (task != null && task.getTaskId().equals(taskId) && task.getRegion().equals(region)) {
                        TaskCategory taskCategory = task.getCategory(category);
                        if (taskCategory != null) {
                            taskCategory.setCompleted(true);
                            taskCategory.setFailed(false);
                            task.setCompleted(true);
                            task.setAcceptedBy(playerName);
                            originalOwnerData.markDirty();
                        }
                        break;
                    }
                }

                savePlayerTaskDataAsync(originalOwnerId);
                sendPlayerDataUpdate(originalOwnerId, originalOwnerData);
                updateClientCache(originalOwnerId, originalOwnerName, originalOwnerData.toNBT());

                checkAndRefreshIfNeedRefresh(originalOwnerData, region);
            }

            PlayerTaskData acceptorData = getPlayerTaskDataServer(playerId, playerName);
            if (acceptorData != null) {
                int startIndex = "武陵".equals(region) ? 0 : 3;
                List<Task> tasks = acceptorData.getTasks();
                boolean found = false;

                for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
                    Task task = tasks.get(i);
                    if (task != null && task.getTaskId().equals(taskId)) {
                        TaskCategory taskCategory = task.getCategory(category);
                        if (taskCategory != null) {
                            taskCategory.setAccepted(true);
                            taskCategory.setFailed(false);
                            taskCategory.setLastUpdateTime(currentTick);
                            taskCategory.setTransferred(false);
                            taskCategory.setCompleted(false);
                            task.setCompleted(false);
                            task.setAcceptedBy(playerName);
                            acceptorData.markDirty();
                            found = true;

                            ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
                            if (player != null) {
                                spawnKuaidiXiangAtPlayer(player, task, taskCategory, category, playerName);
                            }
                        }
                        break;
                    }
                }

                savePlayerTaskDataAsync(playerId);
                sendPlayerDataUpdate(playerId, acceptorData);
            }

            return true;
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void completeTransferredTask(UUID playerId, String playerName, String region,
                                               UUID originalOwnerId, String originalOwnerName,
                                               String taskId, String category) {
        if (serverInstance == null) return;

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList;
            if ("武陵".equals(region)) {
                targetList = wulingTransferredRecords;
            } else {
                targetList = sihaoTransferredRecords;
            }

            TransferredRecord foundRecord = null;
            for (TransferredRecord record : targetList) {
                if (record.getPlayerId().equals(originalOwnerId) &&
                        record.getTaskId().equals(taskId) &&
                        record.getCategory().equals(category) &&
                        record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    foundRecord = record;
                    break;
                }
            }

            if (foundRecord == null) return;

            foundRecord.setCompleted(true);
            foundRecord.setFailed(false);
            saveTransferredRecordsToDisk(region);
            broadcastTransferredRecordsUpdate(region);

            PlayerTaskData acceptorData = getPlayerTaskDataServer(playerId, playerName);
            if (acceptorData != null) {
                for (Task task : acceptorData.getTasks()) {
                    if (task != null && task.getTaskId().equals(taskId) && task.getRegion().equals(region)) {
                        TaskCategory taskCategory = task.getCategory(category);
                        if (taskCategory != null) {
                            taskCategory.setCompleted(true);
                            taskCategory.setFailed(false);
                            acceptorData.markDirty();
                        }
                        break;
                    }
                }
                savePlayerTaskDataAsync(playerId);
                sendPlayerDataUpdate(playerId, acceptorData);

                String taskKey = taskId + "_" + category;
                BlockPos boxPos = getBoxPosition(playerId, taskKey);
                if (boxPos != null) {
                    ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
                    if (player != null) {
                        destroyKuaidiXiangBox(player.serverLevel(), boxPos);
                        removeBoxPosition(playerId, taskKey);
                    }
                }

                checkAndRefreshIfNeedRefresh(acceptorData, region);
            }
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void failTransferredTask(UUID playerId, String playerName, String region,
                                           UUID originalOwnerId, String originalOwnerName,
                                           String taskId, String category) {
        if (serverInstance == null) return;

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList;
            if ("武陵".equals(region)) {
                targetList = wulingTransferredRecords;
            } else {
                targetList = sihaoTransferredRecords;
            }

            TransferredRecord foundRecord = null;
            for (TransferredRecord record : targetList) {
                if (record.getPlayerId().equals(originalOwnerId) &&
                        record.getTaskId().equals(taskId) &&
                        record.getCategory().equals(category) &&
                        record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    foundRecord = record;
                    break;
                }
            }

            if (foundRecord == null) return;

            foundRecord.setFailed(true);
            foundRecord.setCompleted(false);
            saveTransferredRecordsToDisk(region);
            broadcastTransferredRecordsUpdate(region);

            PlayerTaskData acceptorData = getPlayerTaskDataServer(playerId, playerName);
            if (acceptorData != null) {
                for (Task task : acceptorData.getTasks()) {
                    if (task != null && task.getTaskId().equals(taskId) && task.getRegion().equals(region)) {
                        TaskCategory taskCategory = task.getCategory(category);
                        if (taskCategory != null) {
                            taskCategory.setFailed(true);
                            taskCategory.setCompleted(false);
                            acceptorData.markDirty();
                        }
                        break;
                    }
                }
                savePlayerTaskDataAsync(playerId);
                sendPlayerDataUpdate(playerId, acceptorData);

                String taskKey = taskId + "_" + category;
                BlockPos boxPos = getBoxPosition(playerId, taskKey);
                if (boxPos != null) {
                    ServerPlayer player = serverInstance.getPlayerList().getPlayer(playerId);
                    if (player != null) {
                        destroyKuaidiXiangBox(player.serverLevel(), boxPos);
                        removeBoxPosition(playerId, taskKey);
                    }
                }

                checkAndRefreshIfNeedRefresh(acceptorData, region);
            }
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    private static void checkAndRefreshIfNeedRefresh(PlayerTaskData data, String region) {
        if (data == null || region == null) return;

        UUID playerId = data.getPlayerId();
        boolean hasNeedRefresh = false;

        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();
        for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (task != null) {
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null && cat.isNeedRefresh()) {
                        hasNeedRefresh = true;
                        break;
                    }
                }
            }
        }

        if (!hasNeedRefresh) {
            transferredRecordsLock.lock();
            try {
                loadTransferredRecords();
                List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;
                for (TransferredRecord record : targetList) {
                    if (record.getAcceptedByUUID() != null && record.getAcceptedByUUID().equals(playerId) && record.isNeedRefresh()) {
                        hasNeedRefresh = true;
                        break;
                    }
                }
            } finally {
                transferredRecordsLock.unlock();
            }
        }

        if (hasNeedRefresh) {
            long currentDay = getCurrentGameDay();
            refreshPlayerRegion(data, region, currentDay);
            clearRegionNeedRefresh(playerId, data, region);
            savePlayerTaskDataAsync(data.getPlayerId());
        }
    }

    private static boolean hasAcceptedTask(PlayerTaskData data, String region) {
        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();

        for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (task != null) {
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null && cat.isAccepted() && !cat.isCompleted() && !cat.isFailed()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasAcceptedTransferredTask(UUID playerId, String region) {
        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;

            for (TransferredRecord record : targetList) {
                if (record.getAcceptedByUUID() != null &&
                        record.getAcceptedByUUID().equals(playerId) &&
                        record.isAccepted() &&
                        !record.isCompleted() &&
                        !record.isFailed()) {
                    return true;
                }
            }
            return false;
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    private static boolean hasAnyAcceptedTask(UUID playerId, PlayerTaskData data, String region) {
        return hasAcceptedTask(data, region) || hasAcceptedTransferredTask(playerId, region);
    }

    private static boolean hasNeedRefreshInRegion(UUID playerId, PlayerTaskData data, String region) {
        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();

        for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (task != null) {
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null && cat.isNeedRefresh()) {
                        return true;
                    }
                }
            }
        }

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;

            for (TransferredRecord record : targetList) {
                if (record.getAcceptedByUUID() != null &&
                        record.getAcceptedByUUID().equals(playerId) &&
                        record.isAccepted() &&
                        !record.isCompleted() &&
                        !record.isFailed() &&
                        record.isNeedRefresh()) {
                    return true;
                }
            }
        } finally {
            transferredRecordsLock.unlock();
        }

        return false;
    }

    private static void markRegionNeedRefresh(UUID playerId, PlayerTaskData data, String region) {
        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();

        for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (task != null) {
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null && cat.isAccepted() && !cat.isCompleted() && !cat.isFailed()) {
                        cat.setNeedRefresh(true);
                    }
                }
            }
        }

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;

            for (TransferredRecord record : targetList) {
                if (record.getAcceptedByUUID() != null &&
                        record.getAcceptedByUUID().equals(playerId) &&
                        record.isAccepted() &&
                        !record.isCompleted() &&
                        !record.isFailed()) {
                    record.setNeedRefresh(true);
                }
            }

            saveTransferredRecordsToDisk(region);
        } finally {
            transferredRecordsLock.unlock();
        }

        data.markDirty();
    }

    private static void clearRegionNeedRefresh(UUID playerId, PlayerTaskData data, String region) {
        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();

        for (int i = startIndex; i < startIndex + 3 && i < tasks.size(); i++) {
            Task task = tasks.get(i);
            if (task != null) {
                for (TaskCategory cat : task.getCategories()) {
                    if (cat != null) {
                        cat.setNeedRefresh(false);
                    }
                }
            }
        }

        data.markDirty();
    }

    private static void deductPenaltyForPlayer(UUID playerId, String playerName, int reward, String region) {
        // 惩罚机制预留，暂不实现
    }

    private static void checkNormalTaskExpired() {
        long currentTickTime = getCurrentTickTime();
        Set<UUID> playersToRefreshWuling = new HashSet<>();
        Set<UUID> playersToRefreshSihao = new HashSet<>();

        for (PlayerTaskData data : serverCache.values()) {
            List<Task> tasks = data.getTasks();
            boolean wulingHasExpired = false;
            boolean sihaoHasExpired = false;

            for (int i = 0; i < tasks.size(); i++) {
                Task task = tasks.get(i);
                if (task != null) {
                    String region = task.getRegion();
                    for (TaskCategory category : task.getCategories()) {
                        if (category.isAccepted() && !category.isCompleted() && !category.isFailed()) {
                            long lastUpdate = category.getLastUpdateTime();
                            if (lastUpdate > 0 && (currentTickTime - lastUpdate) >= TICKS_PER_DAY) {
                                category.setAccepted(false);
                                category.setFailed(true);
                                category.setLastUpdateTime(-1);
                                data.markDirty();

                                if ("武陵".equals(region)) {
                                    wulingHasExpired = true;
                                } else if ("四号谷地".equals(region)) {
                                    sihaoHasExpired = true;
                                }
                                break;
                            }
                        }

                        if (category.isTransferred() && !category.isCompleted() && !category.isAccepted() && !category.isFailed()) {
                            transferredRecordsLock.lock();
                            try {
                                loadTransferredRecords();
                                List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;
                                boolean isAccepted = false;
                                for (TransferredRecord record : targetList) {
                                    if (record.getTaskId().equals(task.getTaskId()) &&
                                            record.getCategory().equals(category.getCategory())) {
                                        isAccepted = record.isAccepted();
                                        break;
                                    }
                                }
                                if (!isAccepted) {
                                    long transferredTime = category.getLastUpdateTime();
                                    if (transferredTime > 0 && (currentTickTime - transferredTime) >= TICKS_PER_DAY) {
                                        category.setTransferred(false);
                                        category.setFailed(true);
                                        category.setLastUpdateTime(-1);
                                        data.markDirty();

                                        Iterator<TransferredRecord> iterator = targetList.iterator();
                                        while (iterator.hasNext()) {
                                            TransferredRecord record = iterator.next();
                                            if (record.getTaskId().equals(task.getTaskId()) &&
                                                    record.getCategory().equals(category.getCategory())) {
                                                iterator.remove();
                                                saveTransferredRecordsToDisk(region);
                                                break;
                                            }
                                        }
                                    }
                                }
                            } finally {
                                transferredRecordsLock.unlock();
                            }
                        }
                    }
                }
            }

            if (wulingHasExpired) {
                playersToRefreshWuling.add(data.getPlayerId());
            }
            if (sihaoHasExpired) {
                playersToRefreshSihao.add(data.getPlayerId());
            }
        }

        long currentDay = getCurrentGameDay();
        for (UUID playerId : playersToRefreshWuling) {
            PlayerTaskData data = serverCache.get(playerId);
            if (data != null) {
                refreshPlayerRegion(data, "武陵", currentDay);
            }
        }
        for (UUID playerId : playersToRefreshSihao) {
            PlayerTaskData data = serverCache.get(playerId);
            if (data != null) {
                refreshPlayerRegion(data, "四号谷地", currentDay);
            }
        }
    }

    private static void checkTransferredTaskExpired() {
        long currentTickTime = getCurrentTickTime();

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();

            for (TransferredRecord record : wulingTransferredRecords) {
                if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    long recordAge = currentTickTime - record.getTransferredTime();
                    if (recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                        record.setFailed(true);
                        record.setCompleted(false);

                        PlayerTaskData acceptorData = getPlayerTaskDataServer(record.getAcceptedByUUID(), record.getAcceptedBy());
                        if (acceptorData != null) {
                            checkAndRefreshIfNeedRefresh(acceptorData, "武陵");
                        }
                    }
                }
            }

            for (TransferredRecord record : sihaoTransferredRecords) {
                if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    long recordAge = currentTickTime - record.getTransferredTime();
                    if (recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                        record.setFailed(true);
                        record.setCompleted(false);

                        PlayerTaskData acceptorData = getPlayerTaskDataServer(record.getAcceptedByUUID(), record.getAcceptedBy());
                        if (acceptorData != null) {
                            checkAndRefreshIfNeedRefresh(acceptorData, "四号谷地");
                        }
                    }
                }
            }

            saveTransferredRecordsToDisk("武陵");
            saveTransferredRecordsToDisk("四号谷地");
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    private static void checkAllOnDayChange(long newGameDay) {
        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            long currentTickTime = getCurrentTickTime();

            List<TransferredRecord> toRemoveWuling = new ArrayList<>();
            List<TransferredRecord> toRemoveSihao = new ArrayList<>();

            for (TransferredRecord record : wulingTransferredRecords) {
                long recordAge = currentTickTime - record.getTransferredTime();

                if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    if (recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                        toRemoveWuling.add(record);
                    } else if (!record.isNeedRefresh()) {
                        record.setNeedRefresh(true);
                        saveTransferredRecordsToDisk("武陵");
                    }
                }
                else if (!record.isAccepted() && !record.isCompleted() && !record.isFailed() && recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                    PlayerTaskData ownerData = getPlayerTaskDataServer(record.getPlayerId(), record.getPlayerName());
                    if (ownerData != null) {
                        refreshPlayerRegion(ownerData, "武陵", newGameDay);

                        for (Task task : ownerData.getTasks()) {
                            if (task != null && task.getTaskId().equals(record.getTaskId())) {
                                for (TaskCategory cat : task.getCategories()) {
                                    if (cat != null && cat.getCategory().equals(record.getCategory())) {
                                        cat.setTransferred(false);
                                        cat.setCompleted(false);
                                        cat.setAccepted(false);
                                        cat.setFailed(true);
                                        cat.setNeedRefresh(false);
                                        ownerData.markDirty();
                                        break;
                                    }
                                }
                                break;
                            }
                        }
                        savePlayerTaskDataAsync(ownerData.getPlayerId());
                    }
                    toRemoveWuling.add(record);
                }
                else if (record.isCompleted() || record.isFailed()) {
                    toRemoveWuling.add(record);
                }
            }

            for (TransferredRecord record : sihaoTransferredRecords) {
                long recordAge = currentTickTime - record.getTransferredTime();

                if (record.isAccepted() && !record.isCompleted() && !record.isFailed()) {
                    if (recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                        toRemoveSihao.add(record);
                    } else if (!record.isNeedRefresh()) {
                        record.setNeedRefresh(true);
                        saveTransferredRecordsToDisk("四号谷地");
                    }
                }
                else if (!record.isAccepted() && !record.isCompleted() && !record.isFailed() && recordAge >= TRANSFERRED_RECORD_EXPIRY_TICKS) {
                    PlayerTaskData ownerData = getPlayerTaskDataServer(record.getPlayerId(), record.getPlayerName());
                    if (ownerData != null) {
                        refreshPlayerRegion(ownerData, "四号谷地", newGameDay);

                        for (Task task : ownerData.getTasks()) {
                            if (task != null && task.getTaskId().equals(record.getTaskId())) {
                                for (TaskCategory cat : task.getCategories()) {
                                    if (cat != null && cat.getCategory().equals(record.getCategory())) {
                                        cat.setTransferred(false);
                                        cat.setCompleted(false);
                                        cat.setAccepted(false);
                                        cat.setFailed(true);
                                        cat.setNeedRefresh(false);
                                        ownerData.markDirty();
                                        break;
                                    }
                                }
                                break;
                            }
                        }
                        savePlayerTaskDataAsync(ownerData.getPlayerId());
                    }
                    toRemoveSihao.add(record);
                }
                else if (record.isCompleted() || record.isFailed()) {
                    toRemoveSihao.add(record);
                }
            }

            for (TransferredRecord record : toRemoveWuling) {
                wulingTransferredRecords.remove(record);
            }
            for (TransferredRecord record : toRemoveSihao) {
                sihaoTransferredRecords.remove(record);
            }

            for (PlayerTaskData data : serverCache.values()) {
                UUID playerId = data.getPlayerId();
                String playerName = data.getPlayerName();

                boolean hasAnyAccepted = hasAnyAcceptedTask(playerId, data, "武陵");
                boolean hasNeedRefresh = hasNeedRefreshInRegion(playerId, data, "武陵");

                if (hasNeedRefresh) {
                    refreshPlayerRegion(data, "武陵", newGameDay);
                    clearRegionNeedRefresh(playerId, data, "武陵");
                } else if (hasAnyAccepted) {
                    int startIndex = 0;
                    for (int i = startIndex; i < startIndex + 3 && i < data.getTasks().size(); i++) {
                        Task task = data.getTasks().get(i);
                        if (task != null) {
                            for (TaskCategory cat : task.getCategories()) {
                                if (cat != null && cat.isAccepted() && !cat.isCompleted() && !cat.isFailed()) {
                                    cat.setNeedRefresh(true);
                                }
                            }
                        }
                    }
                    data.markDirty();
                    savePlayerTaskDataAsync(data.getPlayerId());
                } else {
                    refreshPlayerRegion(data, "武陵", newGameDay);
                    clearRegionNeedRefresh(playerId, data, "武陵");
                }

                hasAnyAccepted = hasAnyAcceptedTask(playerId, data, "四号谷地");
                hasNeedRefresh = hasNeedRefreshInRegion(playerId, data, "四号谷地");

                if (hasNeedRefresh) {
                    refreshPlayerRegion(data, "四号谷地", newGameDay);
                    clearRegionNeedRefresh(playerId, data, "四号谷地");
                } else if (hasAnyAccepted) {
                    markRegionNeedRefresh(playerId, data, "四号谷地");
                } else {
                    refreshPlayerRegion(data, "四号谷地", newGameDay);
                    clearRegionNeedRefresh(playerId, data, "四号谷地");
                }

                data.markDirty();
                savePlayerTaskDataAsync(data.getPlayerId());
            }

            saveTransferredRecordsToDisk("武陵");
            saveTransferredRecordsToDisk("四号谷地");
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    private static void refreshPlayerRegion(PlayerTaskData data, String region, long currentDay) {
        int startIndex = "武陵".equals(region) ? 0 : 3;
        List<Task> tasks = data.getTasks();
        boolean refreshed = false;

        while (tasks.size() < TASK_COUNT) {
            tasks.add(null);
        }

        for (int i = startIndex; i < startIndex + 3; i++) {
            Task task = tasks.get(i);
            if (task == null) {
                String taskId = generateRandomTaskId();
                task = new Task(taskId, TASK_REWARDS[i], region, "", "");
                generateSenderAndRecipient(task, region, i);
                int taskAmount = TASK_AMOUNTS[i];
                task.addCategory(new TaskCategory(CATEGORY_RESOURCES, getRandomItemFromCategory(CATEGORY_RESOURCES), taskAmount));
                task.addCategory(new TaskCategory(CATEGORY_FOOD, getRandomItemFromCategory(CATEGORY_FOOD), taskAmount));
                task.addCategory(new TaskCategory(CATEGORY_TOOLS, getRandomItemFromCategory(CATEGORY_TOOLS), taskAmount));
                tasks.set(i, task);
                refreshed = true;
            } else {
                task.fullReset(region, i);
                refreshed = true;
            }
        }

        if (refreshed) {
            data.setDirty(true);
            savePlayerTaskDataAsync(data.getPlayerId());

            sendPlayerDataUpdate(data.getPlayerId(), data);
            broadcastTransferredRecordsUpdate(region);
        }

        transferredRecordsLock.lock();
        try {
            loadTransferredRecords();
            List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;
            List<TransferredRecord> toRemove = new ArrayList<>();
            for (TransferredRecord record : targetList) {
                if (record.getPlayerId().equals(data.getPlayerId()) && !record.isAccepted() && !record.isFailed()) {
                    toRemove.add(record);
                }
            }
            targetList.removeAll(toRemove);
            if (!toRemove.isEmpty()) {
                saveTransferredRecordsToDisk(region);
            }
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    private static void checkDayChange() {
        long newGameDay = getCurrentGameDay();
        if (newGameDay > currentGameDay) {
            resetRobotCountForNewDay(newGameDay);
            checkAllOnDayChange(newGameDay);
            currentGameDay = newGameDay;
            saveAllDirtyData();
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        serverInstance = event.getServer();
        initializeFolders(serverInstance);
        if (serverInstance != null) {
            currentGameDay = serverInstance.overworld().getDayTime() / TICKS_PER_DAY;
            resetRobotCountForNewDay(currentGameDay);
        }
        getSaveExecutor();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        saveAllDirtyData();
        shutdownSaveExecutor();
        serverInstance = null;
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel().isClientSide()) return;

        clearTransferredCache();

        if (serverInstance != null) {
            Path worldPath = serverInstance.getWorldPath(LevelResource.ROOT);
            transferredFolderPath = worldPath.resolve(TRANSFERRED_SUBFOLDER);
            try {
                Files.createDirectories(transferredFolderPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (serverInstance == null) return;
        if (event.getEntity() instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer) event.getEntity();
            UUID playerId = player.getUUID();
            String playerName = player.getName().getString();

            try {
                PlayerTaskData data = getPlayerTaskDataServer(playerId, playerName);
                long currentDay = getCurrentGameDay();

                boolean hasAnyWuling = false;
                boolean hasAnySihao = false;
                for (Task task : data.getTasks()) {
                    if (task != null) {
                        if ("武陵".equals(task.getRegion())) hasAnyWuling = true;
                        if ("四号谷地".equals(task.getRegion())) hasAnySihao = true;
                    }
                }

                if (!hasAnyWuling) {
                    refreshPlayerRegion(data, "武陵", currentDay);
                }
                if (!hasAnySihao) {
                    refreshPlayerRegion(data, "四号谷地", currentDay);
                }

                long serverTickTime = getCurrentTickTime();
                PacketDistributor.sendToPlayer(player, new TaskSyncPacket(data, serverTickTime));
                updateClientCache(playerId, playerName, data.toNBT());

                syncDispatchDataToClient(playerId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID playerId = event.getEntity().getUUID();
        try {
            savePlayerTaskData(playerId);
            serverCache.remove(playerId);
            playerTaskBoxPositions.remove(playerId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (serverInstance == null) return;
        tickCounter++;
        if (tickCounter >= CHECK_INTERVAL) {
            tickCounter = 0;
            try {
                checkDayChange();
                checkNormalTaskExpired();
                checkTransferredTaskExpired();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static void resetRobotCountForNewDay(long newGameDay) {
        if (trackedGameDayForRobot != newGameDay) {
            wulingRobotCountToday = 0;
            sihaoRobotCountToday = 0;
            trackedGameDayForRobot = newGameDay;
        }
    }

    private static void initializeFolders(MinecraftServer server) {
        try {
            Path worldPath = server.getWorldPath(LevelResource.ROOT);
            tasksFolderPath = worldPath.resolve(TASK_SUBFOLDER);
            Files.createDirectories(tasksFolderPath);
            transferredFolderPath = worldPath.resolve(TRANSFERRED_SUBFOLDER);
            Files.createDirectories(transferredFolderPath);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String generateRandomTaskId() {
        String chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        StringBuilder sb = new StringBuilder(TASK_ID_LENGTH);
        for (int i = 0; i < TASK_ID_LENGTH; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    public static String getRandomItemFromCategory(String category) {
        List<String> itemList;
        switch (category) {
            case CATEGORY_RESOURCES: itemList = RESOURCES_ITEMS; break;
            case CATEGORY_FOOD: itemList = FOOD_ITEMS; break;
            case CATEGORY_TOOLS: itemList = TOOLS_ITEMS; break;
            default: return "";
        }
        return itemList.isEmpty() ? "" : itemList.get(RANDOM.nextInt(itemList.size()));
    }

    private static boolean shouldGenerateRobotTask(String region) {
        if (TASK_REGIONS[0].equals(region)) {
            if (wulingRobotCountToday >= MAX_ROBOT_PER_REGION_PER_DAY) return false;
        } else {
            if (sihaoRobotCountToday >= MAX_ROBOT_PER_REGION_PER_DAY) return false;
        }
        return RANDOM.nextDouble() < ROBOT_PROBABILITY;
    }

    private static void generateSenderAndRecipient(Task task, String region, int taskIndex) {
        boolean isWuling = TASK_REGIONS[0].equals(region);
        if (shouldGenerateRobotTask(region)) {
            task.setSender(ROBOT_SENDER);
            task.setRecipient(ROBOT_SENDER);
            if (isWuling) wulingRobotCountToday++;
            else sihaoRobotCountToday++;
        } else {
            if (isWuling) {
                task.setSender(WULING_SENDERS.get(RANDOM.nextInt(WULING_SENDERS.size())));
                task.setRecipient(WULING_RECIPIENTS.get(RANDOM.nextInt(WULING_RECIPIENTS.size())));
            } else {
                task.setSender(SIHAO_SENDERS.get(RANDOM.nextInt(SIHAO_SENDERS.size())));
                task.setRecipient(SIHAO_RECIPIENTS.get(RANDOM.nextInt(SIHAO_RECIPIENTS.size())));
            }
        }
    }

    private static void createDefaultTaskData(PlayerTaskData data) {
        data.getTasks().clear();
        long currentDay = 0;
        if (serverInstance != null) {
            currentDay = serverInstance.overworld().getDayTime() / TICKS_PER_DAY;
            resetRobotCountForNewDay(currentDay);
        }
        Set<String> usedIds = new HashSet<>();

        for (int taskIndex = 0; taskIndex < TASK_COUNT; taskIndex++) {
            String taskId = generateRandomTaskId();
            while (usedIds.contains(taskId)) taskId = generateRandomTaskId();
            usedIds.add(taskId);
            String region = TASK_REGIONS[taskIndex];
            Task task = new Task(taskId, TASK_REWARDS[taskIndex], region, "", "");
            generateSenderAndRecipient(task, region, taskIndex);
            int taskAmount = TASK_AMOUNTS[taskIndex];
            task.addCategory(new TaskCategory(CATEGORY_RESOURCES, getRandomItemFromCategory(CATEGORY_RESOURCES), taskAmount));
            task.addCategory(new TaskCategory(CATEGORY_FOOD, getRandomItemFromCategory(CATEGORY_FOOD), taskAmount));
            task.addCategory(new TaskCategory(CATEGORY_TOOLS, getRandomItemFromCategory(CATEGORY_TOOLS), taskAmount));
            task.setCompleted(false);
            data.getTasks().add(task);
        }
        data.setDirty(true);
    }

    private static PlayerTaskData loadOrCreatePlayerTaskData(UUID playerId, String playerName) {
        if (serverCache.containsKey(playerId)) {
            return serverCache.get(playerId);
        }

        Path playerFilePath = tasksFolderPath.resolve(playerId.toString() + ".dat");
        PlayerTaskData data = new PlayerTaskData(playerId, playerName);

        if (Files.exists(playerFilePath)) {
            try {
                CompoundTag root = NbtIo.readCompressed(playerFilePath, NbtAccounter.unlimitedHeap());
                data = PlayerTaskData.fromNBT(root, playerId, playerName);
            } catch (IOException e) {
                e.printStackTrace();
                createDefaultTaskData(data);
            }
        } else {
            Path oldFilePath = tasksFolderPath.resolve(playerName + ".dat");
            if (Files.exists(oldFilePath)) {
                try {
                    CompoundTag root = NbtIo.readCompressed(oldFilePath, NbtAccounter.unlimitedHeap());
                    data = PlayerTaskData.fromNBT(root, playerId, playerName);
                    Files.deleteIfExists(oldFilePath);
                } catch (IOException e) {
                    createDefaultTaskData(data);
                }
            } else {
                createDefaultTaskData(data);
            }
        }

        serverCache.put(playerId, data);
        savePlayerTaskDataAsync(playerId);
        return data;
    }

    public static boolean savePlayerTaskData(UUID playerId) {
        PlayerTaskData data = serverCache.get(playerId);
        if (data == null) return false;

        if (!data.isDirty()) {
            Path playerFilePath = tasksFolderPath.resolve(playerId.toString() + ".dat");
            if (Files.exists(playerFilePath)) return true;
        }

        try {
            CompoundTag root = data.toNBT();
            Path playerFilePath = tasksFolderPath.resolve(playerId.toString() + ".dat");
            Files.createDirectories(playerFilePath.getParent());
            NbtIo.writeCompressed(root, playerFilePath);
            data.setDirty(false);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void saveAllDirtyData() {
        for (UUID playerId : serverCache.keySet()) {
            PlayerTaskData data = serverCache.get(playerId);
            if (data != null && data.isDirty()) {
                savePlayerTaskData(playerId);
            }
        }
    }

    private static void savePlayerTaskDataAsync(UUID playerId) {
        ExecutorService executor = getSaveExecutor();
        CompletableFuture.runAsync(() -> {
            try {
                savePlayerTaskData(playerId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, executor);
    }

    private static void saveTransferredRecordAsync(String region, TransferredRecord record) {
        if (record != null) {
            transferredRecordsLock.lock();
            try {
                List<TransferredRecord> targetList;
                if ("武陵".equals(region)) {
                    targetList = wulingTransferredRecords;
                } else {
                    targetList = sihaoTransferredRecords;
                }
                targetList.add(record);
            } finally {
                transferredRecordsLock.unlock();
            }
        }

        ExecutorService executor = getSaveExecutor();
        CompletableFuture.runAsync(() -> {
            try {
                saveTransferredRecordsToDisk(region);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, executor);
    }

    private static void saveTransferredRecordsToDisk(String region) {
        transferredRecordsLock.lock();
        try {
            String fileName = "武陵".equals(region) ? TRANSFERRED_WULING_FILE : TRANSFERRED_SIHAO_FILE;
            Path filePath = transferredFolderPath.resolve(fileName);

            CompoundTag root = new CompoundTag();
            ListTag recordsList = new ListTag();
            List<TransferredRecord> targetList = "武陵".equals(region) ? wulingTransferredRecords : sihaoTransferredRecords;

            for (TransferredRecord r : targetList) {
                recordsList.add(r.toNBT());
            }
            root.put("records", recordsList);

            Files.createDirectories(filePath.getParent());
            NbtIo.writeCompressed(root, filePath);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            transferredRecordsLock.unlock();
        }

        broadcastTransferredRecordsUpdate(region);
    }

    private static void loadTransferredRecords() {
        if (transferredFolderPath == null) return;

        transferredRecordsLock.lock();
        try {
            Path wulingPath = transferredFolderPath.resolve(TRANSFERRED_WULING_FILE);
            if (Files.exists(wulingPath)) {
                try {
                    CompoundTag root = NbtIo.readCompressed(wulingPath, NbtAccounter.unlimitedHeap());
                    if (root.contains("records")) {
                        ListTag recordsList = root.getList("records", 10);
                        wulingTransferredRecords.clear();
                        for (int i = 0; i < recordsList.size(); i++) {
                            CompoundTag recordTag = recordsList.getCompound(i);
                            wulingTransferredRecords.add(TransferredRecord.fromNBT(recordTag));
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            Path sihaoPath = transferredFolderPath.resolve(TRANSFERRED_SIHAO_FILE);
            if (Files.exists(sihaoPath)) {
                try {
                    CompoundTag root = NbtIo.readCompressed(sihaoPath, NbtAccounter.unlimitedHeap());
                    if (root.contains("records")) {
                        ListTag recordsList = root.getList("records", 10);
                        sihaoTransferredRecords.clear();
                        for (int i = 0; i < recordsList.size(); i++) {
                            CompoundTag recordTag = recordsList.getCompound(i);
                            sihaoTransferredRecords.add(TransferredRecord.fromNBT(recordTag));
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            transferredRecordsLoaded = true;
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void clearClientCache() {
        clientCache.clear();
    }

    public static void clearTransferredCache() {
        transferredRecordsLock.lock();
        try {
            transferredRecordsLoaded = false;
            wulingTransferredRecords.clear();
            sihaoTransferredRecords.clear();
        } finally {
            transferredRecordsLock.unlock();
        }
    }

    public static void clearAllCaches() {
        clientCache.clear();
        clientTransferredCache.clear();
        transferredRecordsLock.lock();
        try {
            transferredRecordsLoaded = false;
            wulingTransferredRecords.clear();
            sihaoTransferredRecords.clear();
        } finally {
            transferredRecordsLock.unlock();
        }
        serverCache.clear();
        playerTaskBoxPositions.clear();
    }
}