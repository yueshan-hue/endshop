package com.example.examplemod.command;

import com.example.examplemod.data.DispatchScrollSystem;
import com.example.examplemod.data.PlayerTaskDataManager;
import com.example.examplemod.data.WorldDataInitializer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ModCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("godown")
                .requires(source -> true)
                .then(Commands.argument("dimension", ResourceLocationArgument.id())
                        .suggests(ModCommands::suggestDimensions)
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ModCommands::teleportToDimension)
                                        )
                                )
                        )
                        .executes(context -> {
                            context.getSource().sendFailure(Component.literal("用法: /godown <维度> <x> <y> <z>"));
                            return 0;
                        })
                )
                .executes(context -> {
                    context.getSource().sendFailure(Component.literal("用法: /godown <维度> <x> <y> <z>"));
                    return 0;
                })
        );

        registerDispatchCommands(dispatcher);
        registerPriceCommands(dispatcher);
        registerTaskResetCommands(dispatcher);
    }

    private static void registerDispatchCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("dispatch")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("wuling")
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> addWuling(context,
                                                        EntityArgument.getPlayer(context, "player"),
                                                        LongArgumentType.getLong(context, "amount")))
                                        )
                                )
                        )
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> removeWuling(context,
                                                        EntityArgument.getPlayer(context, "player"),
                                                        LongArgumentType.getLong(context, "amount")))
                                        )
                                )
                        )
                        .then(Commands.literal("get")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> getWuling(context,
                                                EntityArgument.getPlayer(context, "player")))
                                )
                        )
                )
                .then(Commands.literal("sihao")
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> addSihao(context,
                                                        EntityArgument.getPlayer(context, "player"),
                                                        LongArgumentType.getLong(context, "amount")))
                                        )
                                )
                        )
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> removeSihao(context,
                                                        EntityArgument.getPlayer(context, "player"),
                                                        LongArgumentType.getLong(context, "amount")))
                                        )
                                )
                        )
                        .then(Commands.literal("get")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> getSihao(context,
                                                EntityArgument.getPlayer(context, "player")))
                                )
                        )
                )
                .then(Commands.literal("help")
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal("§6调度卷轴命令帮助:"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch wuling add <玩家> <数量> §7- 增加玩家武陵派遣卷轴"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch wuling remove <玩家> <数量> §7- 减少玩家武陵派遣卷轴"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch wuling get <玩家> §7- 查看玩家武陵派遣卷轴数量"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch sihao add <玩家> <数量> §7- 增加玩家四号关帝派遣卷轴"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch sihao remove <玩家> <数量> §7- 减少玩家四号关帝派遣卷轴"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/dispatch sihao get <玩家> §7- 查看玩家四号关帝派遣卷轴数量"), false);
                            return 1;
                        })
                )
        );
    }

    private static void registerPriceCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("price")
                .requires(source -> source.hasPermission(2))

                .then(Commands.literal("list")
                        .executes(ModCommands::listAllPrices)
                )

                .then(Commands.literal("get")
                        .then(Commands.argument("itemId", StringArgumentType.word())
                                .suggests(ModCommands::suggestItemIds)
                                .executes(ModCommands::getItemPrice)
                        )
                )

                .then(Commands.literal("set")
                        .then(Commands.argument("itemId", StringArgumentType.word())
                                .suggests(ModCommands::suggestItemIds)
                                .then(Commands.argument("price", IntegerArgumentType.integer(0, 1000000))
                                        .executes(ModCommands::setItemPrice)
                                )
                        )
                )

                .then(Commands.literal("multiplier")
                        .then(Commands.literal("get")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ModCommands::getAllPlayerMultipliers)
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::getPlayerItemMultiplier)
                                        )
                                )
                        )
                )

                .then(Commands.literal("limit")
                        .then(Commands.literal("list")
                                .executes(ModCommands::listAllLimits)
                        )
                        .then(Commands.literal("get")
                                .then(Commands.argument("itemId", StringArgumentType.word())
                                        .suggests(ModCommands::suggestItemIds)
                                        .executes(ModCommands::getItemLimit)
                                )
                        )
                        .then(Commands.literal("check")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ModCommands::checkPlayerPurchases)
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::checkPlayerItemPurchase)
                                        )
                                )
                        )
                )

                .then(Commands.literal("stock")
                        .then(Commands.literal("mode")
                                .executes(ModCommands::getStockMode)
                                .then(Commands.argument("shared", BoolArgumentType.bool())
                                        .executes(ModCommands::setStockMode)
                                )
                        )

                        .then(Commands.literal("get")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::getPlayerItemStock)
                                        )
                                )
                        )

                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(-1, 100000000))
                                                        .executes(ModCommands::setPlayerItemStock)
                                                )
                                        )
                                )
                        )

                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000000))
                                                        .executes(ModCommands::addPlayerItemStock)
                                                )
                                        )
                                )
                        )

                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000000))
                                                        .executes(ModCommands::removePlayerItemStock)
                                                )
                                        )
                                )
                        )

                        .then(Commands.literal("default")
                                .then(Commands.literal("get")
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::getDefaultStock)
                                        )
                                )
                                .then(Commands.literal("set")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(-1, 100000000))
                                                        .executes(ModCommands::setDefaultStock)
                                                )
                                        )
                                )
                                .then(Commands.literal("add")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000000))
                                                        .executes(ModCommands::addDefaultStock)
                                                )
                                        )
                                )
                                .then(Commands.literal("remove")
                                        .requires(source -> source.hasPermission(2))
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000000))
                                                        .executes(ModCommands::removeDefaultStock)
                                                )
                                        )
                                )
                                .then(Commands.literal("reset")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(ModCommands::resetAllDefaultStocks)
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::resetDefaultStock)
                                        )
                                )
                        )

                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ModCommands::resetPlayerStocks)
                                        .then(Commands.argument("itemId", StringArgumentType.word())
                                                .suggests(ModCommands::suggestItemIds)
                                                .executes(ModCommands::resetPlayerItemStock)
                                        )
                                )
                        )
                )

                .then(Commands.literal("help")
                        .executes(ModCommands::priceHelp)
                )
        );
    }

    /**
     * 注册委托重置命令
     */
    private static void registerTaskResetCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("task")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reset")
                        .then(Commands.literal("all")
                                .executes(ModCommands::resetAllPlayersTasks)
                        )
                        .then(Commands.literal("player")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> {
                                            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
                                            return resetPlayerTasks(context, targetPlayer);
                                        })
                                )
                        )
                )
                .then(Commands.literal("help")
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal("§6委托重置命令帮助:"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/task reset all §7- 重置所有玩家的委托数据（清空并重新生成）"), false);
                            context.getSource().sendSuccess(() -> Component.literal("§e/task reset player <玩家> §7- 重置指定玩家的委托数据（清空并重新生成）"), false);
                            return 1;
                        })
                )
        );
    }

    // ==================== 委托重置命令实现 ====================

    /**
     * 重置所有玩家的委托数据（清空缓存并重新生成）
     */
    private static int resetAllPlayersTasks(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            // 获取所有在线玩家列表
            List<ServerPlayer> players = source.getServer().getPlayerList().getPlayers();
            final int playerCount = players.size();

            // 清空所有缓存
            PlayerTaskDataManager.clearAllCaches();

            // 重新加载所有在线玩家的数据
            for (ServerPlayer player : players) {
                UUID playerId = player.getUUID();
                String playerName = player.getName().getString();
                PlayerTaskDataManager.getPlayerTaskDataServer(playerId, playerName);
            }

            source.sendSuccess(() -> Component.literal("§a成功重置所有玩家的委托数据！"), true);
            source.sendSuccess(() -> Component.literal("§e已重新加载 §6" + playerCount + " §e个在线玩家的委托数据"), false);

            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c重置失败: " + e.getMessage()));
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 重置指定玩家的委托数据
     */
    private static int resetPlayerTasks(CommandContext<CommandSourceStack> context, ServerPlayer targetPlayer) {
        CommandSourceStack source = context.getSource();

        try {
            UUID playerId = targetPlayer.getUUID();
            String playerName = targetPlayer.getName().getString();

            // 使用公共方法从缓存中移除
            PlayerTaskDataManager.removePlayerTaskDataFromCache(playerId);

            // 重新创建数据
            PlayerTaskDataManager.getPlayerTaskDataServer(playerId, playerName);

            // 通知执行者
            source.sendSuccess(() -> Component.literal("§a成功重置玩家 §e" + playerName + " §a的委托数据！"), true);

            // 如果玩家在线，发送同步包
            if (targetPlayer.isAlive()) {
                PlayerTaskDataManager.requestPlayerTaskData(playerId);
                source.sendSuccess(() -> Component.literal("§7已向玩家发送数据同步请求"), false);
            }

            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c重置失败: " + e.getMessage()));
            e.printStackTrace();
            return 0;
        }
    }

    // ==================== 以下为原有方法（保持不变） ====================

    /**
     * 获取物品中文名称（从语言文件读取）
     */
    private static String getItemChineseName(String itemId) {
        String lowerCaseId = itemId.toLowerCase();
        String translationKey = "item.endfieldstore." + lowerCaseId;
        Component translated = Component.translatable(translationKey);
        String name = translated.getString();

        if (name.equals(translationKey)) {
            return itemId;
        }
        return name;
    }

    private static CompletableFuture<Suggestions> suggestItemIds(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();

        for (String itemId : allPrices.keySet()) {
            String chineseName = getItemChineseName(itemId);
            if (!chineseName.equals(itemId)) {
                builder.suggest(itemId, Component.literal("§7" + chineseName + " §8- §7" + itemId));
            } else {
                builder.suggest(itemId);
            }
        }

        return builder.buildFuture();
    }

    private static int getStockMode(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean isShared = WorldDataInitializer.isStockShared();
        String modeName = WorldDataInitializer.getStockModeName();

        source.sendSuccess(() -> Component.literal("§6=== 当前库存模式 ==="), false);
        source.sendSuccess(() -> Component.literal("§e模式: " + (isShared ? "§c共享" : "§a独立") + " §7(" + modeName + ")"), false);
        source.sendSuccess(() -> Component.literal("§7说明: " + (isShared ? "所有玩家共享库存，一人购买影响所有人" : "每个玩家拥有独立库存")), false);
        source.sendSuccess(() -> Component.literal("§e切换命令: §7/price stock mode true (共享) 或 /price stock mode false (独立)"), false);

        return 1;
    }

    private static int setStockMode(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean shared = BoolArgumentType.getBool(context, "shared");

        boolean currentMode = WorldDataInitializer.isStockShared();
        if (currentMode == shared) {
            source.sendFailure(Component.literal("§c当前已经是" + (shared ? "共享" : "独立") + "模式"));
            return 0;
        }

        WorldDataInitializer.setStockShared(shared);
        String modeName = shared ? "共享" : "独立";

        source.sendSuccess(() -> Component.literal("§a已切换到" + modeName + "模式"), true);

        if (shared) {
            source.sendSuccess(() -> Component.literal("§7所有玩家的库存已统一为平均值"), false);
        }

        return 1;
    }

    private static int getPlayerItemStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();

            return displayItemStock(source, targetPlayer, itemId);

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int displayItemStock(CommandSourceStack source, ServerPlayer player, String itemId) {
        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        UUID playerId = player.getUUID();
        int stock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§6=== 物品库存详情 ==="), false);

        source.sendSuccess(() -> Component.literal("§e玩家: §f" + player.getName().getString()), false);

        if (!chineseName.equals(itemId)) {
            source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        } else {
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        }

        if (stock == -1) {
            source.sendSuccess(() -> Component.literal("§e当前库存: §d无限"), false);
        } else {
            String color = stock > 0 ? "§a" : "§c";
            source.sendSuccess(() -> Component.literal("§e当前库存: " + color + stock), false);
        }

        int defaultStock = WorldDataInitializer.getDefaultItemStock(itemId);
        if (defaultStock != -1) {
            source.sendSuccess(() -> Component.literal("§e默认库存: §7" + defaultStock), false);
        }

        return 1;
    }

    private static int setPlayerItemStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            int amount = IntegerArgumentType.getInteger(context, "amount");

            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            int oldStock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
            WorldDataInitializer.setPlayerItemStock(playerId, itemId, amount);

            String chineseName = getItemChineseName(itemId);
            String oldDisplay = oldStock == -1 ? "无限" : String.valueOf(oldStock);
            String newDisplay = amount == -1 ? "无限" : String.valueOf(amount);

            source.sendSuccess(() -> Component.literal("§a成功设置 " + targetPlayer.getName().getString() + " 的库存"), true);
            source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
            source.sendSuccess(() -> Component.literal("§e原库存: §7" + oldDisplay + " §8→ §a" + newDisplay), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int addPlayerItemStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            int amount = IntegerArgumentType.getInteger(context, "amount");

            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            int oldStock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
            if (oldStock == -1) {
                source.sendFailure(Component.literal("§c该物品是无限库存，无法增加"));
                return 0;
            }

            WorldDataInitializer.addPlayerItemStock(playerId, itemId, amount);
            int newStock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);

            String chineseName = getItemChineseName(itemId);

            source.sendSuccess(() -> Component.literal("§a成功增加 " + targetPlayer.getName().getString() + " 的库存 §e+" + amount), true);
            source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
            source.sendSuccess(() -> Component.literal("§e原库存: §7" + oldStock + " §8→ §a" + newStock), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int removePlayerItemStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            int amount = IntegerArgumentType.getInteger(context, "amount");

            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            int oldStock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);
            if (oldStock == -1) {
                source.sendFailure(Component.literal("§c该物品是无限库存，无法减少"));
                return 0;
            }

            if (oldStock < amount) {
                source.sendFailure(Component.literal("§c库存不足，当前库存: " + oldStock));
                return 0;
            }

            WorldDataInitializer.setPlayerItemStock(playerId, itemId, oldStock - amount);
            int newStock = WorldDataInitializer.getPlayerItemStock(playerId, itemId);

            String chineseName = getItemChineseName(itemId);

            source.sendSuccess(() -> Component.literal("§a成功减少 " + targetPlayer.getName().getString() + " 的库存 §c-" + amount), true);
            source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
            source.sendSuccess(() -> Component.literal("§e原库存: §7" + oldStock + " §8→ §a" + newStock), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int resetPlayerStocks(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            UUID playerId = targetPlayer.getUUID();

            WorldDataInitializer.resetPlayerStocks(playerId);

            source.sendSuccess(() -> Component.literal("§a已重置 " + targetPlayer.getName().getString() + " 的所有库存到默认值"), true);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int resetPlayerItemStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            WorldDataInitializer.resetPlayerItemStock(playerId, itemId);

            String chineseName = getItemChineseName(itemId);
            int defaultStock = WorldDataInitializer.getDefaultItemStock(itemId);
            String defaultDisplay = defaultStock == -1 ? "无限" : String.valueOf(defaultStock);

            source.sendSuccess(() -> Component.literal("§a已重置 " + targetPlayer.getName().getString() + " 的 " +
                    (chineseName.equals(itemId) ? itemId : chineseName) + " 库存为默认值: §e" + defaultDisplay), true);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int getDefaultStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int defaultStock = WorldDataInitializer.getDefaultItemStock(itemId);
        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§6=== 物品默认库存详情 ==="), false);

        if (!chineseName.equals(itemId)) {
            source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        } else {
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        }

        if (defaultStock == -1) {
            source.sendSuccess(() -> Component.literal("§e默认库存: §d无限"), false);
        } else {
            source.sendSuccess(() -> Component.literal("§e默认库存: §a" + defaultStock), false);
        }

        source.sendSuccess(() -> Component.literal("§e设置命令: §7/price stock default set " + itemId + " <数量>"), false);

        return 1;
    }

    private static int setDefaultStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
        int amount = IntegerArgumentType.getInteger(context, "amount");

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int oldDefault = WorldDataInitializer.getDefaultItemStock(itemId);
        WorldDataInitializer.setDefaultItemStock(itemId, amount);

        String chineseName = getItemChineseName(itemId);
        String oldDisplay = oldDefault == -1 ? "无限" : String.valueOf(oldDefault);
        String newDisplay = amount == -1 ? "无限" : String.valueOf(amount);

        source.sendSuccess(() -> Component.literal("§a成功设置默认库存"), true);
        source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
        source.sendSuccess(() -> Component.literal("§e原默认库存: §7" + oldDisplay + " §8→ §a" + newDisplay), false);
        source.sendSuccess(() -> Component.literal("§7注意: 此修改只影响新玩家，已有玩家库存不会自动更新"), false);

        return 1;
    }

    private static int addDefaultStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
        int amount = IntegerArgumentType.getInteger(context, "amount");

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int oldDefault = WorldDataInitializer.getDefaultItemStock(itemId);
        if (oldDefault == -1) {
            source.sendFailure(Component.literal("§c该物品默认库存为无限，无法增加"));
            return 0;
        }

        int newDefault = oldDefault + amount;
        WorldDataInitializer.setDefaultItemStock(itemId, newDefault);

        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§a成功增加默认库存 §e+" + amount), true);
        source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
        source.sendSuccess(() -> Component.literal("§e原默认库存: §7" + oldDefault + " §8→ §a" + newDefault), false);

        return 1;
    }

    private static int removeDefaultStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
        int amount = IntegerArgumentType.getInteger(context, "amount");

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int oldDefault = WorldDataInitializer.getDefaultItemStock(itemId);
        if (oldDefault == -1) {
            source.sendFailure(Component.literal("§c该物品默认库存为无限，无法减少"));
            return 0;
        }

        if (oldDefault < amount) {
            source.sendFailure(Component.literal("§c默认库存不足，当前默认库存: " + oldDefault));
            return 0;
        }

        int newDefault = oldDefault - amount;
        WorldDataInitializer.setDefaultItemStock(itemId, newDefault);

        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§a成功减少默认库存 §c-" + amount), true);
        source.sendSuccess(() -> Component.literal("§e物品: §f" + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")")), false);
        source.sendSuccess(() -> Component.literal("§e原默认库存: §7" + oldDefault + " §8→ §a" + newDefault), false);

        return 1;
    }

    private static int resetAllDefaultStocks(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        WorldDataInitializer.resetAllDefaultStocks();

        source.sendSuccess(() -> Component.literal("§a已重置所有默认库存到初始值"), true);

        return 1;
    }

    private static int resetDefaultStock(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        WorldDataInitializer.resetDefaultStock(itemId);

        String chineseName = getItemChineseName(itemId);
        int defaultStock = WorldDataInitializer.getDefaultItemStock(itemId);
        String valueDisplay = defaultStock == -1 ? "无限" : String.valueOf(defaultStock);

        source.sendSuccess(() -> Component.literal("§a已重置 " + (chineseName.equals(itemId) ? itemId : chineseName + " §7(" + itemId + ")") + " 的默认库存为: §e" + valueDisplay), true);

        return 1;
    }

    private static int listAllPrices(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();

        if (allPrices.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§c暂无物品价格数据"), false);
            return 0;
        }

        source.sendSuccess(() -> Component.literal("§6=== 四号物品价格列表 ==="), false);
        source.sendSuccess(() -> Component.literal("§7输入 /price get <物品ID> 查看详情"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        List<String> sortedIds = new ArrayList<>(allPrices.keySet());
        Collections.sort(sortedIds);

        for (String itemId : sortedIds) {
            int price = allPrices.get(itemId);
            String chineseName = getItemChineseName(itemId);

            if (!chineseName.equals(itemId)) {
                source.sendSuccess(() -> Component.literal(
                        String.format("§e%s §7(%s) §6- §a%d",
                                chineseName, itemId, price)
                ), false);
            } else {
                source.sendSuccess(() -> Component.literal(
                        String.format("§e%s §6- §a%d",
                                itemId, price)
                ), false);
            }
        }

        source.sendSuccess(() -> Component.literal(""), false);
        source.sendSuccess(() -> Component.literal("§7总计: §e" + allPrices.size() + " §7个物品"), false);

        return 1;
    }

    private static int getItemPrice(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int price = WorldDataInitializer.getItemPrice(itemId);
        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§6=== 物品价格详情 ==="), false);

        if (!chineseName.equals(itemId)) {
            source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        } else {
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        }

        source.sendSuccess(() -> Component.literal("§e当前价格: §a" + price), false);
        source.sendSuccess(() -> Component.literal("§e设置命令: §7/price set " + itemId + " <价格>"), false);

        return 1;
    }

    private static int setItemPrice(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
        int price = IntegerArgumentType.getInteger(context, "price");

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        String chineseName = getItemChineseName(itemId);
        int oldPrice = allPrices.get(itemId);

        WorldDataInitializer.updateItemPrice(itemId, price);

        source.sendSuccess(() -> Component.literal("§6=== 价格修改成功 ==="), true);

        if (!chineseName.equals(itemId)) {
            source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), true);
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), true);
        } else {
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), true);
        }

        source.sendSuccess(() -> Component.literal("§e原价格: §c" + oldPrice + " §7→ §a" + price), true);

        return 1;
    }

    private static int getAllPlayerMultipliers(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            UUID playerId = targetPlayer.getUUID();

            Map<String, Double> multipliers = WorldDataInitializer.getAllPlayerMultipliers(playerId);

            if (multipliers.isEmpty()) {
                source.sendSuccess(() -> Component.literal("§e玩家 " + targetPlayer.getName().getString() + " 暂无涨幅数据"), false);
                return 0;
            }

            source.sendSuccess(() -> Component.literal("§6=== " + targetPlayer.getName().getString() + " 的物品涨幅 ==="), false);
            source.sendSuccess(() -> Component.literal("§7涨幅范围: §c-100% §7到 §a+1000%"), false);
            source.sendSuccess(() -> Component.literal(""), false);

            List<String> sortedIds = new ArrayList<>(multipliers.keySet());
            Collections.sort(sortedIds);

            for (String itemId : sortedIds) {
                double multiplier = multipliers.get(itemId);
                String chineseName = getItemChineseName(itemId);
                int actualPrice = WorldDataInitializer.getActualItemPrice(playerId, itemId);

                String formattedMultiplier = WorldDataInitializer.formatMultiplier(multiplier);

                String colorCode;
                if (multiplier >= 5.0) colorCode = "§c";
                else if (multiplier >= 2.0) colorCode = "§6";
                else if (multiplier >= 0) colorCode = "§a";
                else if (multiplier >= -0.5) colorCode = "§7";
                else colorCode = "§8";

                if (!chineseName.equals(itemId)) {
                    source.sendSuccess(() -> Component.literal(
                            String.format("§e%s §7(%s) §8- %s%s §8| §b实际价格: §f%d",
                                    chineseName, itemId, colorCode, formattedMultiplier, actualPrice)
                    ), false);
                } else {
                    source.sendSuccess(() -> Component.literal(
                            String.format("§e%s §8- %s%s §8| §b实际价格: §f%d",
                                    itemId, colorCode, formattedMultiplier, actualPrice)
                    ), false);
                }
            }

            source.sendSuccess(() -> Component.literal(""), false);
            source.sendSuccess(() -> Component.literal("§7总计: §e" + multipliers.size() + " §7个物品"), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int getPlayerItemMultiplier(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            double multiplier = WorldDataInitializer.getPlayerItemMultiplier(playerId, itemId);
            int basePrice = WorldDataInitializer.getItemPrice(itemId);
            int actualPrice = WorldDataInitializer.getActualItemPrice(playerId, itemId);
            String chineseName = getItemChineseName(itemId);

            source.sendSuccess(() -> Component.literal("§6=== 物品涨幅详情 ==="), false);

            source.sendSuccess(() -> Component.literal("§e玩家: §f" + targetPlayer.getName().getString()), false);

            if (!chineseName.equals(itemId)) {
                source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
                source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
            } else {
                source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
            }

            source.sendSuccess(() -> Component.literal("§e基础价格: §f" + basePrice), false);

            String colorCode;
            if (multiplier >= 5.0) colorCode = "§c";
            else if (multiplier >= 2.0) colorCode = "§6";
            else if (multiplier >= 0) colorCode = "§a";
            else if (multiplier >= -0.5) colorCode = "§7";
            else colorCode = "§8";

            source.sendSuccess(() -> Component.literal("§e当前涨幅: " + colorCode + WorldDataInitializer.formatMultiplier(multiplier)), false);
            source.sendSuccess(() -> Component.literal("§e实际价格: §b" + actualPrice), false);

            String formula = String.format("§7计算: %d × (1 + %.1f%%) = %d",
                    basePrice, multiplier * 100, actualPrice);
            source.sendSuccess(() -> Component.literal(formula), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int listAllLimits(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        Map<String, int[]> allRules = WorldDataInitializer.getAllItemLimitRules();

        if (allRules.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§c暂无物品限购数据"), false);
            return 0;
        }

        source.sendSuccess(() -> Component.literal("§6=== 物品限购规则列表 ==="), false);
        source.sendSuccess(() -> Component.literal("§7输入 /price limit get <物品ID> 查看详情"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        List<String> sortedIds = new ArrayList<>(allRules.keySet());
        Collections.sort(sortedIds);

        for (String itemId : sortedIds) {
            int[] rule = allRules.get(itemId);
            int limit = rule[0];
            int refreshType = rule[1];
            String refreshName = WorldDataInitializer.getRefreshTypeDisplayName(refreshType);
            String chineseName = getItemChineseName(itemId);

            if (!chineseName.equals(itemId)) {
                source.sendSuccess(() -> Component.literal(
                        String.format("§e%s §7(%s) §8- §a限购 %d §8| §7%s",
                                chineseName, itemId, limit, refreshName)
                ), false);
            } else {
                source.sendSuccess(() -> Component.literal(
                        String.format("§e%s §8- §a限购 %d §8| §7%s",
                                itemId, limit, refreshName)
                ), false);
            }
        }

        source.sendSuccess(() -> Component.literal(""), false);
        source.sendSuccess(() -> Component.literal("§7总计: §e" + allRules.size() + " §7个物品有限购规则"), false);

        return 1;
    }

    private static int getItemLimit(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();

        Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
        if (!allPrices.containsKey(itemId)) {
            source.sendFailure(Component.literal("§c未找到物品: " + itemId));
            return 0;
        }

        int[] rule = WorldDataInitializer.getItemLimitRule(itemId);
        String chineseName = getItemChineseName(itemId);

        source.sendSuccess(() -> Component.literal("§6=== 物品限购详情 ==="), false);

        if (!chineseName.equals(itemId)) {
            source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        } else {
            source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
        }

        if (rule == null) {
            source.sendSuccess(() -> Component.literal("§e限购规则: §7无限购"), false);
        } else {
            int limit = rule[0];
            int refreshType = rule[1];
            String refreshName = WorldDataInitializer.getRefreshTypeDisplayName(refreshType);

            source.sendSuccess(() -> Component.literal("§e限购数量: §a" + limit), false);
            source.sendSuccess(() -> Component.literal("§e刷新类型: §7" + refreshName), false);

            switch (refreshType) {
                case WorldDataInitializer.REFRESH_DAILY:
                    source.sendSuccess(() -> Component.literal("§7说明: 每天0点重置购买数量"), false);
                    break;
                case WorldDataInitializer.REFRESH_WEEKLY:
                    source.sendSuccess(() -> Component.literal("§7说明: 每周一0点重置购买数量"), false);
                    break;
                case WorldDataInitializer.REFRESH_BIWEEKLY:
                    source.sendSuccess(() -> Component.literal("§7说明: 每两天重置一次"), false);
                    break;
                case WorldDataInitializer.REFRESH_THREE_DAYS:
                    source.sendSuccess(() -> Component.literal("§7说明: 每三天重置一次"), false);
                    break;
                case WorldDataInitializer.REFRESH_ONCE:
                    source.sendSuccess(() -> Component.literal("§c说明: 仅限购一次，不可再次购买"), false);
                    break;
            }
        }

        return 1;
    }

    private static int checkPlayerPurchases(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> purchases = WorldDataInitializer.getAllPlayerItemPurchases(playerId);
            Map<String, int[]> allRules = WorldDataInitializer.getAllItemLimitRules();

            if (purchases.isEmpty() && allRules.isEmpty()) {
                source.sendSuccess(() -> Component.literal("§e玩家 " + targetPlayer.getName().getString() + " 暂无购买记录和限购规则"), false);
                return 0;
            }

            source.sendSuccess(() -> Component.literal("§6=== " + targetPlayer.getName().getString() + " 的购买情况 ==="), false);
            source.sendSuccess(() -> Component.literal("§7格式: 物品名 (ID) - 已购/限购 [刷新类型]"), false);
            source.sendSuccess(() -> Component.literal(""), false);

            Set<String> allItemIds = new HashSet<>();
            allItemIds.addAll(allRules.keySet());
            allItemIds.addAll(purchases.keySet());

            List<String> sortedIds = new ArrayList<>(allItemIds);
            Collections.sort(sortedIds);

            for (String itemId : sortedIds) {
                String chineseName = getItemChineseName(itemId);
                int purchased = purchases.getOrDefault(itemId, 0);
                int[] rule = allRules.get(itemId);

                if (rule == null) {
                    if (!chineseName.equals(itemId)) {
                        source.sendSuccess(() -> Component.literal(
                                String.format("§e%s §7(%s) §8- §a已购 %d §8| §7无限购",
                                        chineseName, itemId, purchased)
                        ), false);
                    } else {
                        source.sendSuccess(() -> Component.literal(
                                String.format("§e%s §8- §a已购 %d §8| §7无限购",
                                        itemId, purchased)
                        ), false);
                    }
                } else {
                    int limit = rule[0];
                    int refreshType = rule[1];
                    String refreshName = WorldDataInitializer.getRefreshTypeDisplayName(refreshType);

                    String colorCode;
                    if (purchased >= limit) {
                        colorCode = "§c";
                    } else if (purchased >= limit * 0.8) {
                        colorCode = "§6";
                    } else {
                        colorCode = "§a";
                    }

                    if (!chineseName.equals(itemId)) {
                        source.sendSuccess(() -> Component.literal(
                                String.format("§e%s §7(%s) §8- %s已购 %d§8/§a%d §8| §7%s",
                                        chineseName, itemId, colorCode, purchased, limit, refreshName)
                        ), false);
                    } else {
                        source.sendSuccess(() -> Component.literal(
                                String.format("§e%s §8- %s已购 %d§8/§a%d §8| §7%s",
                                        itemId, colorCode, purchased, limit, refreshName)
                        ), false);
                    }
                }
            }

            source.sendSuccess(() -> Component.literal(""), false);
            source.sendSuccess(() -> Component.literal("§7总计: §e" + allItemIds.size() + " §7个物品"), false);

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int checkPlayerItemPurchase(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        try {
            ServerPlayer targetPlayer = EntityArgument.getPlayer(context, "player");
            String itemId = StringArgumentType.getString(context, "itemId").toLowerCase();
            UUID playerId = targetPlayer.getUUID();

            Map<String, Integer> allPrices = WorldDataInitializer.getAllItemPrices();
            if (!allPrices.containsKey(itemId)) {
                source.sendFailure(Component.literal("§c未找到物品: " + itemId));
                return 0;
            }

            int purchased = WorldDataInitializer.getPlayerItemPurchased(playerId, itemId);
            int[] rule = WorldDataInitializer.getItemLimitRule(itemId);
            String chineseName = getItemChineseName(itemId);

            int currentDay = 0;
            try {
                if (source.getServer() != null) {
                    currentDay = (int) source.getServer().overworld().getDayTime() / 24000;
                }
            } catch (Exception e) {
            }

            source.sendSuccess(() -> Component.literal("§6=== 物品购买详情 ==="), false);

            source.sendSuccess(() -> Component.literal("§e玩家: §f" + targetPlayer.getName().getString()), false);

            if (!chineseName.equals(itemId)) {
                source.sendSuccess(() -> Component.literal("§e物品名称: §f" + chineseName), false);
                source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
            } else {
                source.sendSuccess(() -> Component.literal("§e物品ID: §f" + itemId), false);
            }

            if (rule == null) {
                source.sendSuccess(() -> Component.literal("§e限购规则: §7无限购"), false);
                source.sendSuccess(() -> Component.literal("§e已购数量: §a" + purchased), false);
            } else {
                int limit = rule[0];
                int refreshType = rule[1];
                String refreshName = WorldDataInitializer.getRefreshTypeDisplayName(refreshType);
                int remaining = Math.max(0, limit - purchased);

                source.sendSuccess(() -> Component.literal("§e限购数量: §a" + limit), false);
                source.sendSuccess(() -> Component.literal("§e刷新类型: §7" + refreshName), false);

                String purchasedColor;
                if (purchased >= limit) {
                    purchasedColor = "§c";
                } else if (purchased >= limit * 0.8) {
                    purchasedColor = "§6";
                } else {
                    purchasedColor = "§a";
                }
                source.sendSuccess(() -> Component.literal("§e已购数量: " + purchasedColor + purchased), false);

                if (remaining > 0) {
                    source.sendSuccess(() -> Component.literal("§e剩余可购: §b" + remaining), false);
                } else {
                    source.sendSuccess(() -> Component.literal("§e剩余可购: §c0 (已达上限)"), false);
                }

                if (refreshType != WorldDataInitializer.REFRESH_ONCE) {
                    String resetInfo;
                    switch (refreshType) {
                        case WorldDataInitializer.REFRESH_DAILY:
                            resetInfo = "明天0点重置";
                            break;
                        case WorldDataInitializer.REFRESH_WEEKLY:
                            int daysUntilMonday = (7 - (currentDay % 7)) % 7;
                            resetInfo = daysUntilMonday + "天后重置 (周一)";
                            break;
                        case WorldDataInitializer.REFRESH_BIWEEKLY:
                            resetInfo = (currentDay % 2 == 0) ? "今天重置" : "明天重置";
                            break;
                        case WorldDataInitializer.REFRESH_THREE_DAYS:
                            int daysUntilReset = (3 - (currentDay % 3)) % 3;
                            resetInfo = daysUntilReset + "天后重置";
                            break;
                        default:
                            resetInfo = "未知";
                    }
                    source.sendSuccess(() -> Component.literal("§e下次重置: §7" + resetInfo), false);
                } else {
                    source.sendSuccess(() -> Component.literal("§c说明: 仅限购一次，不可再次购买"), false);
                }
            }

            return 1;

        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("§c获取玩家失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int priceHelp(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        source.sendSuccess(() -> Component.literal("§6=== 物品价格管理命令帮助 ==="), false);
        source.sendSuccess(() -> Component.literal("§e/price list §7- 列出所有物品价格"), false);
        source.sendSuccess(() -> Component.literal("§e/price get <物品ID> §7- 查询单个物品详细信息"), false);
        source.sendSuccess(() -> Component.literal("§e/price set <物品ID> <价格> §7- 设置物品价格"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        source.sendSuccess(() -> Component.literal("§6=== 涨幅相关命令 ==="), false);
        source.sendSuccess(() -> Component.literal("§e/price multiplier get <玩家> §7- 查看指定玩家所有物品涨幅"), false);
        source.sendSuccess(() -> Component.literal("§e/price multiplier get <玩家> <物品ID> §7- 查看指定玩家单个物品涨幅"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        source.sendSuccess(() -> Component.literal("§6=== 限购相关命令 ==="), false);
        source.sendSuccess(() -> Component.literal("§e/price limit list §7- 列出所有物品限购规则"), false);
        source.sendSuccess(() -> Component.literal("§e/price limit get <物品ID> §7- 查看单个物品限购规则"), false);
        source.sendSuccess(() -> Component.literal("§e/price limit check <玩家> §7- 查看指定玩家所有物品购买情况"), false);
        source.sendSuccess(() -> Component.literal("§e/price limit check <玩家> <物品ID> §7- 查看指定玩家单个物品购买情况"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        source.sendSuccess(() -> Component.literal("§6=== 库存相关命令 ==="), false);
        source.sendSuccess(() -> Component.literal("§e/price stock mode §7- 查看当前库存模式"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock mode true §7- 切换到共享模式"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock mode false §7- 切换到独立模式"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock get <玩家> <物品ID> §7- 查看玩家物品库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock set <玩家> <物品ID> <数量> §7- 设置玩家物品库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock add <玩家> <物品ID> <数量> §7- 增加玩家物品库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock remove <玩家> <物品ID> <数量> §7- 减少玩家物品库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default get <物品ID> §7- 查看默认库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default set <物品ID> <数量> §7- 设置默认库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default add <物品ID> <数量> §7- 增加默认库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default remove <物品ID> <数量> §7- 减少默认库存"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default reset §7- 重置所有默认库存到初始值"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock default reset <物品ID> §7- 重置单个默认库存到初始值"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock reset <玩家> §7- 重置玩家所有库存到默认值"), false);
        source.sendSuccess(() -> Component.literal("§e/price stock reset <玩家> <物品ID> §7- 重置玩家单个物品库存到默认值"), false);
        source.sendSuccess(() -> Component.literal(""), false);

        source.sendSuccess(() -> Component.literal("§7示例:"), false);
        source.sendSuccess(() -> Component.literal("§7  /price stock mode true §f- 切换到共享模式"), false);
        source.sendSuccess(() -> Component.literal("§7  /price stock get Steve rgbg §f- 查看Steve的软骨饼干库存"), false);
        source.sendSuccess(() -> Component.literal("§7  /price stock set Steve rgbg 100 §f- 设置Steve的软骨饼干库存为100"), false);
        source.sendSuccess(() -> Component.literal("§7  /price stock default set rgbg 45 §f- 设置软骨饼干默认库存为45"), false);

        return 1;
    }

    private static int addWuling(CommandContext<CommandSourceStack> context, ServerPlayer player, long amount) {
        try {
            DispatchScrollSystem.getInstance().addWuling(player, amount);
            long current = DispatchScrollSystem.getInstance().getWuling(player);
            context.getSource().sendSuccess(() -> Component.literal("§a成功增加 " + player.getName().getString() + " 的武陵派遣卷轴 " + amount + "，当前数量: " + current), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int removeWuling(CommandContext<CommandSourceStack> context, ServerPlayer player, long amount) {
        try {
            boolean success = DispatchScrollSystem.getInstance().removeWuling(player, amount);
            if (success) {
                long current = DispatchScrollSystem.getInstance().getWuling(player);
                context.getSource().sendSuccess(() -> Component.literal("§a成功减少 " + player.getName().getString() + " 的武陵派遣卷轴 " + amount + "，当前数量: " + current), true);
            } else {
                context.getSource().sendFailure(Component.literal("§c" + player.getName().getString() + " 的武陵派遣卷轴数量不足"));
            }
            return success ? 1 : 0;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int getWuling(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        try {
            long current = DispatchScrollSystem.getInstance().getWuling(player);
            context.getSource().sendSuccess(() -> Component.literal("§e" + player.getName().getString() + " 的武陵派遣卷轴数量: §6" + current), false);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int addSihao(CommandContext<CommandSourceStack> context, ServerPlayer player, long amount) {
        try {
            DispatchScrollSystem.getInstance().addSihao(player, amount);
            long current = DispatchScrollSystem.getInstance().getSihao(player);
            context.getSource().sendSuccess(() -> Component.literal("§a成功增加 " + player.getName().getString() + " 的四号关帝派遣卷轴 " + amount + "，当前数量: " + current), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int removeSihao(CommandContext<CommandSourceStack> context, ServerPlayer player, long amount) {
        try {
            boolean success = DispatchScrollSystem.getInstance().removeSihao(player, amount);
            if (success) {
                long current = DispatchScrollSystem.getInstance().getSihao(player);
                context.getSource().sendSuccess(() -> Component.literal("§a成功减少 " + player.getName().getString() + " 的四号关帝派遣卷轴 " + amount + "，当前数量: " + current), true);
            } else {
                context.getSource().sendFailure(Component.literal("§c" + player.getName().getString() + " 的四号关帝派遣卷轴数量不足"));
            }
            return success ? 1 : 0;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static int getSihao(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        try {
            long current = DispatchScrollSystem.getInstance().getSihao(player);
            context.getSource().sendSuccess(() -> Component.literal("§e" + player.getName().getString() + " 的四号关帝派遣卷轴数量: §6" + current), false);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("操作失败: " + e.getMessage()));
            return 0;
        }
    }

    private static CompletableFuture<Suggestions> suggestDimensions(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        builder.suggest("minecraft:overworld");
        builder.suggest("minecraft:the_nether");
        builder.suggest("minecraft:the_end");

        // 自定义维度
        builder.suggest("endfieldstore:void_world");
        builder.suggest("endfieldstore:space");
        builder.suggest("endfieldstore:wuling_city");

        return builder.buildFuture();
    }

    private static int teleportToDimension(CommandContext<CommandSourceStack> context) {
        try {
            CommandSourceStack source = context.getSource();
            ResourceLocation dimensionId = ResourceLocationArgument.getId(context, "dimension");
            int x = IntegerArgumentType.getInteger(context, "x");
            int y = IntegerArgumentType.getInteger(context, "y");
            int z = IntegerArgumentType.getInteger(context, "z");

            if (!source.isPlayer()) {
                source.sendFailure(Component.literal("只有玩家可以使用此命令"));
                return 0;
            }

            ResourceKey<net.minecraft.world.level.Level> dimensionKey =
                    ResourceKey.create(Registries.DIMENSION, dimensionId);

            ServerLevel targetLevel = source.getServer().getLevel(dimensionKey);

            if (targetLevel == null) {
                source.sendFailure(Component.literal("维度不存在: " + dimensionId));
                return 0;
            }

            Vec3 pos = new Vec3(x + 0.5, y, z + 0.5);

            ServerPlayer player = source.getPlayerOrException();
            player.teleportTo(targetLevel, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
            return 1;

        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("传送失败: " + e.getMessage()));
            return 0;
        }
    }
}