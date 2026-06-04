package com.example.examplemod;

import com.example.examplemod.command.ModCommands;
import com.example.examplemod.common.block.ZhongmodiDitaiBlock;
import com.example.examplemod.common.item.ModCreativeTabs;
import com.example.examplemod.common.item.ModItems;
import com.example.examplemod.data.ModConfig;
import com.example.examplemod.data.PlayerTaskDataManager;
import com.example.examplemod.data.WorldDataInitializer;
import com.example.examplemod.entity.ModEntities;
import com.example.examplemod.gui.KuaiDiXiangGUI;
import com.example.examplemod.gui.KuaiDiXiangMenu;
import com.example.examplemod.network.OpenAnchorGUIPacket;
import com.example.examplemod.network.RecordingPostKillPacket;
import com.example.examplemod.network.ResourceGUI.ResourceDataRequestPacket;
import com.example.examplemod.network.ResourceGUI.ResourceDataSyncPacket;
import com.example.examplemod.network.ResourceGUI.ResourceDataUpdatePacket;
import com.example.examplemod.network.StructureSelectSyncPacket;
import com.example.examplemod.network.WarehouseGUI.TaskRequestPacket;
import com.example.examplemod.network.WarehouseGUI.TaskSyncPacket;
import com.example.examplemod.network.WarehouseGUI.TaskUpdatePacket;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@Mod(EndfieldStoreMod.MODID)
public class EndfieldStoreMod {
    public static final String MODID = "endfieldstore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE));

    // 注册 MenuType - 使用 IMenuTypeExtension 来读取 BlockPos
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<KuaiDiXiangMenu>> KUAI_DI_XIANG_MENU =
            MENU_TYPES.register("kuaidixiang_menu", () -> IMenuTypeExtension.create((id, inv, buf) -> {
                BlockPos pos = buf.readBlockPos();
                BlockEntity blockEntity = inv.player.level().getBlockEntity(pos);
                if (blockEntity instanceof com.example.examplemod.common.blockentity.KuaidiXiangBlockEntity kxbe) {
                    return new KuaiDiXiangMenu(id, inv, kxbe);
                }
                return new KuaiDiXiangMenu(id, inv, null);
            }));

    public EndfieldStoreMod(IEventBus modEventBus, ModContainer modContainer) {
        System.out.println("!!! ExampleMod 构造函数被调用 !!!");

        try {
            Class.forName("software.bernie.geckolib.GeckoLib");
            System.out.println("!!! GeckoLib 类已加载 !!!");
        } catch (ClassNotFoundException e) {
            System.out.println("!!! GeckoLib 未找到，某些模型可能无法加载 !!!");
        }

        // 注册所有 DeferredRegister
        BLOCKS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        com.example.examplemod.common.block.ModBlocks.register(modEventBus);

        modEventBus.addListener(this::registerPackets);
        modEventBus.addListener(this::addCreative);

        if (FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            modEventBus.addListener(this::clientSetup);
            modEventBus.addListener(this::onRegisterMenuScreens);
        }

        // 注册 NeoForge 事件总线监听器
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(EndfieldStoreMod::onBlockRightClick);

        // 注册命令 - 使用 NeoForge.EVENT_BUS，而不是 modEventBus
        NeoForge.EVENT_BUS.addListener(this::registerCommands);

        try {
            Class<?> dispatchClass = Class.forName("com.example.examplemod.data.DispatchScrollSystem");
            NeoForge.EVENT_BUS.register(dispatchClass.getMethod("getInstance").invoke(null));
        } catch (Exception e) {
            System.out.println("!!! DispatchScrollSystem 未找到，跳过注册 !!!");
        }

        NeoForge.EVENT_BUS.addListener(EntityInteractHandler::onEntityInteract);
        NeoForge.EVENT_BUS.register(WorldDataInitializer.class);
        NeoForge.EVENT_BUS.register(PlayerTaskDataManager.class);
        ModConfig.register(modContainer);

        LOGGER.info("ExampleMod 初始化完成");
        System.out.println("!!! ExampleMod 初始化完成 !!!");
    }

    /**
     * 注册命令 - 使用 RegisterCommandsEvent
     * 这个方法会由 NeoForge.EVENT_BUS 调用
     */
    private void registerCommands(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
        LOGGER.info("已注册所有命令");
        System.out.println("!!! 命令注册成功 !!!");
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        System.out.println("!!! 客户端设置被调用 !!!");
    }

    private void onRegisterMenuScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(KUAI_DI_XIANG_MENU.get(), KuaiDiXiangGUI::new);
        System.out.println("!!! 注册菜单屏幕 !!!");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        ModCreativeTabs.CreativeTabHandler.addCreative(event);
    }

    private void registerPackets(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(MODID);

        registrar.playBidirectional(
                OpenAnchorGUIPacket.TYPE,
                OpenAnchorGUIPacket.STREAM_CODEC,
                OpenAnchorGUIPacket::handle
        );

        registrar.playToClient(
                TaskUpdatePacket.TYPE,
                TaskUpdatePacket.STREAM_CODEC,
                TaskUpdatePacket::handle
        );

        registrar.playToClient(
                TaskSyncPacket.TYPE,
                TaskSyncPacket.STREAM_CODEC,
                TaskSyncPacket::handle
        );

        registrar.playToServer(
                TaskRequestPacket.TYPE,
                TaskRequestPacket.STREAM_CODEC,
                TaskRequestPacket::handle
        );

        registrar.playToServer(
                ResourceDataRequestPacket.TYPE,
                ResourceDataRequestPacket.STREAM_CODEC,
                ResourceDataRequestPacket::handle
        );

        registrar.playToClient(
                ResourceDataSyncPacket.TYPE,
                ResourceDataSyncPacket.STREAM_CODEC,
                ResourceDataSyncPacket::handle
        );

        registrar.playToServer(
                ResourceDataUpdatePacket.TYPE,
                ResourceDataUpdatePacket.STREAM_CODEC,
                ResourceDataUpdatePacket::handle
        );

        registrar.playToServer(
                com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket.TYPE,
                com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket.STREAM_CODEC,
                com.example.examplemod.network.Diaoduquan.DispatchDataRequestPacket::handle
        );

        registrar.playToClient(
                com.example.examplemod.network.Diaoduquan.DispatchDataSyncPacket.TYPE,
                com.example.examplemod.network.Diaoduquan.DispatchDataSyncPacket.STREAM_CODEC,
                com.example.examplemod.network.Diaoduquan.DispatchDataSyncPacket::handle
        );

        registrar.playToServer(
                com.example.examplemod.network.Diaoduquan.DispatchDataUpdatePacket.TYPE,
                com.example.examplemod.network.Diaoduquan.DispatchDataUpdatePacket.STREAM_CODEC,
                com.example.examplemod.network.Diaoduquan.DispatchDataUpdatePacket::handle
        );

        // 新增：注册调度券取出/存入操作包
        registrar.playToServer(
                com.example.examplemod.network.Diaoduquan.DispatchScrollOperationPacket.TYPE,
                com.example.examplemod.network.Diaoduquan.DispatchScrollOperationPacket.STREAM_CODEC,
                com.example.examplemod.network.Diaoduquan.DispatchScrollOperationPacket::handle
        );

        registrar.playToClient(
                StructureSelectSyncPacket.TYPE,
                StructureSelectSyncPacket.STREAM_CODEC,
                StructureSelectSyncPacket::handleClient
        );

        registrar.playToServer(
                RecordingPostKillPacket.TYPE,
                RecordingPostKillPacket.STREAM_CODEC,
                RecordingPostKillPacket::handle
        );

        LOGGER.info("已注册网络包");
        System.out.println("!!! 网络包注册成功 !!!");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("服务器启动");
        System.out.println("!!! 服务器启动 !!!");
    }

    /**
     * 玩家登录时同步配置到客户端
     */
    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        int structureSelect = ModConfig.SERVER.structureSelect.get();

        // 将 Player 转换为 ServerPlayer
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new StructureSelectSyncPacket(structureSelect));
            LOGGER.info("已同步 structureSelect 配置给玩家: {}", structureSelect);
            System.out.println("!!! 已同步 structureSelect 配置给玩家: " + structureSelect + " !!!");
        }
    }

    // ==================== 方块右键事件处理器 ====================
    public static void onBlockRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide) return;

        Player player = event.getEntity();
        ItemStack itemStack = event.getItemStack();

        if (itemStack.getItem() == ModItems.SJ.get()) {
            BlockPos pos = event.getPos();
            BlockState state = event.getLevel().getBlockState(pos);

            if (state.getBlock() == com.besson.endfield.block.ModBlocks.PROTOCOL_ANCHOR_CORE.get()) {

                MinecraftServer server = event.getLevel().getServer();
                if (server == null) return;

                int currentLevel = 1;
                try {
                    Path worldPath = server.getWorldPath(LevelResource.ROOT);
                    File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();

                    if (dataFile.exists()) {
                        CompoundTag root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());
                        String key = pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

                        if (root.contains("levels")) {
                            ListTag list = root.getList("levels", 10);
                            for (int i = 0; i < list.size(); i++) {
                                CompoundTag entry = list.getCompound(i);
                                if (entry.getString("pos").equals(key)) {
                                    currentLevel = entry.getInt("level");
                                    break;
                                }
                            }
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }

                if (currentLevel >= 80) {
                    player.sendSystemMessage(Component.literal("§c该锚点已达最大等级！"));
                    event.setCanceled(true);
                    return;
                }

                int slotIndex = -1;
                for (int i = 0; i < player.getInventory().items.size(); i++) {
                    ItemStack stack = player.getInventory().items.get(i);
                    if (!stack.isEmpty() && stack.getItem() == ModItems.SJ.get()) {
                        slotIndex = i;
                        break;
                    }
                }

                if (slotIndex == -1) {
                    player.sendSystemMessage(Component.literal("§c需要仓储升级模板才能升级！"));
                    event.setCanceled(true);
                    return;
                }

                player.getInventory().items.get(slotIndex).shrink(1);

                try {
                    Path worldPath = server.getWorldPath(LevelResource.ROOT);
                    File dataFile = worldPath.resolve("data/anchor_levels.dat").toFile();
                    dataFile.getParentFile().mkdirs();

                    CompoundTag root;
                    ListTag list;
                    String key = pos.getX() + "_" + pos.getY() + "_" + pos.getZ();

                    if (dataFile.exists()) {
                        root = NbtIo.readCompressed(dataFile.toPath(), NbtAccounter.unlimitedHeap());
                        if (root.contains("levels")) {
                            list = root.getList("levels", 10);
                        } else {
                            list = new ListTag();
                        }
                    } else {
                        root = new CompoundTag();
                        list = new ListTag();
                    }

                    boolean found = false;
                    for (int i = 0; i < list.size(); i++) {
                        CompoundTag entry = list.getCompound(i);
                        if (entry.getString("pos").equals(key)) {
                            entry.putInt("level", currentLevel + 1);
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        CompoundTag newEntry = new CompoundTag();
                        newEntry.putString("pos", key);
                        newEntry.putInt("level", currentLevel + 1);
                        list.add(newEntry);
                    }

                    root.put("levels", list);
                    NbtIo.writeCompressed(root, dataFile.toPath());

                } catch (IOException e) {
                    e.printStackTrace();
                }

                player.sendSystemMessage(Component.literal("§a升级成功！当前等级: " + (currentLevel + 1)));
                event.setCanceled(true);
                System.out.println("!!! 仓储升级模板已消耗，锚点升级 !!!");
            }
        }
    }

    // ==================== 实体交互事件处理器 ====================
    public static class EntityInteractHandler {
        @SubscribeEvent
        public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
            System.out.println("【调试】实体交互事件被触发！");

            if (event.getLevel().isClientSide) {
                System.out.println("【调试】客户端事件，忽略");
                return;
            }

            if (!(event.getTarget() instanceof ItemEntity itemEntity)) {
                return;
            }

            CompoundTag persistentData = itemEntity.getPersistentData();
            if (!persistentData.getBoolean("IsDisplayItem")) {
                return;
            }

            BlockPos ownerPos = new BlockPos(
                    persistentData.getInt("OwnerPosX"),
                    persistentData.getInt("OwnerPosY"),
                    persistentData.getInt("OwnerPosZ")
            );

            BlockEntity blockEntity = event.getLevel().getBlockEntity(ownerPos);
            if (!(blockEntity instanceof ZhongmodiDitaiBlock.ZhongmodiDitaiEntity entity)) {
                return;
            }

            int slot = persistentData.getInt("ItemSlot");

            if (!event.getEntity().isShiftKeyDown()) {
                return;
            }

            event.setCanceled(true);
            entity.handleItemInteraction(event.getEntity(), slot);
        }
    }
}