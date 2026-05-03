package com.example.examplemod.common.item;

import com.example.examplemod.entity.ModEntities;
import com.example.examplemod.entity.RecordingPostEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 物品注册类
 */
@EventBusSubscriber(modid = "endfieldstore")
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("endfieldstore");

    // 创造标签栏
    public static final DeferredItem<Item> CZBQL = ITEMS.register("czbql",
            () -> new Item(new Item.Properties()));

    // 武陵调度卷
    public static final DeferredItem<Item> WULING_DISPATCH_SCROLL = ITEMS.register("wuling_dispatch_scroll",
            () -> new Item(new Item.Properties()));

    // 四号谷地调度卷
    public static final DeferredItem<Item> SIHAO_GUANDI_DISPATCH_SCROLL = ITEMS.register("sihao_guandi_dispatch_scroll",
            () -> new Item(new Item.Properties()));

    // 钥匙
    public static final DeferredItem<Item> YAOSHI = ITEMS.register("yaoshi",
            () -> new Item(new Item.Properties()));

    //源石种子
    public static final DeferredItem<Item> YSZZ = ITEMS.register("yuanshizhongzi",
            () -> new Item(new Item.Properties()));
    //终末地源石
    public static final DeferredItem<Item> ZMDYS = ITEMS.register("zhongmodiyuanshi",
            () -> new Item(new Item.Properties()));

    //采录桩
    public static final DeferredItem<Item> CAILUZHUANG = ITEMS.register("cailuzhuang",
            () -> new Item(new Item.Properties()));

    // 采录桩蛋
    public static final DeferredItem<Item> CLZGEE = ITEMS.register("clz_gee",
            () -> new Item(new Item.Properties()) {
                @Override
                public InteractionResult useOn(UseOnContext context) {
                    Level level = context.getLevel();
                    if (level.isClientSide) {
                        return InteractionResult.SUCCESS;
                    }

                    ItemStack itemStack = context.getItemInHand();
                    Player player = context.getPlayer();
                    BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

                    // 在右键位置生成实体
                    RecordingPostEntity entity = new RecordingPostEntity(ModEntities.RECORDING_POST.get(), level);
                    entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    level.addFreshEntity(entity);

                    if (player != null && !player.isCreative()) {
                        itemStack.shrink(1);
                    }

                    return InteractionResult.CONSUME;
                }
            });

    // 电池
    public static final DeferredItem<Item> DIANCHI = ITEMS.register("dianchi",
            () -> new Item(new Item.Properties()
                    .stacksTo(1) // 设置为只能堆叠1个
            ));

    // 快递
    public static final DeferredItem<Item> KUAIDI = ITEMS.register("kuaidi",
            () -> new SpecialUndroppableItem(new Item.Properties()
                    .stacksTo(1)           // 只能堆叠1个
                    .fireResistant()       // 防火
                    .durability(301)       // 设置最大耐久300，保证耐久条显示
            )
    );

    // 油
    public static final DeferredItem<Item> YOU = ITEMS.register("you",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> KUAIDI_FASHEQI =
            ITEMS.register("kuaidi_fasheqi",
                    () -> new BlockItem(
                            com.example.examplemod.common.block.ModBlocks.KUAIDI_FASHEQI.get(),
                            new Item.Properties()
                    ));

    // 摩托车 - 右键召唤实体
    public static final DeferredItem<Item> MOTUOCHE = ITEMS.register("motuoche",
            () -> new Item(new Item.Properties()) {
                @Override
                public InteractionResult useOn(UseOnContext context) {
                    Level level = context.getLevel();
                    if (!level.isClientSide) {
                        var entity = ModEntities.ARC2000.get().create(level);
                        if (entity != null) {
                            entity.setPos(context.getClickLocation().x, context.getClickLocation().y, context.getClickLocation().z);
                            entity.setYRot(context.getPlayer().getYRot());
                            level.addFreshEntity(entity);
                            if (!context.getPlayer().isCreative()) {
                                context.getItemInHand().shrink(1);
                            }
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            });

    // 中模帝台方块物品 - 使用 BlockItem 子类
    public static final DeferredItem<ZhongmodiDitaiBlockItem> ZHONMODI_DITAI =
            ITEMS.register("zhonmodi_ditai",
                    () -> new ZhongmodiDitaiBlockItem(
                            com.example.examplemod.common.block.ModBlocks.ZHONMODI_DITAI.get(),
                            new Item.Properties()
                    ));

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
    }

    public static final DeferredItem<Item> SJ = ITEMS.register("sj",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> RGBG = ITEMS.register("rgbg",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SZCR = ITEMS.register("szcr",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> WLSDSHGDGTZHT = ITEMS.register("wlsdshgdgtzhtp",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XXZY = ITEMS.register("xxzy",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> LZXHXK = ITEMS.register("lzxhxk",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ZPZS = ITEMS.register("zpzs",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ZDZS = ITEMS.register("zdzs",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> YZ = ITEMS.register("yz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> YSHYMHZ = ITEMS.register("yshymhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> YRSWF = ITEMS.register("yrswf",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> YHKTKHZ = ITEMS.register("yhktkhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> YGBDYC = ITEMS.register("ygbdyc",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XYYP = ITEMS.register("xyyp",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XYLZZ = ITEMS.register("xylzz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XYLZ = ITEMS.register("xylz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XTJKHZ = ITEMS.register("xtjkhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XRGDTWQ = ITEMS.register("xrgdtwq",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XRGDLP = ITEMS.register("xrgdlp",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XRGD = ITEMS.register("xrgd",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XMS = ITEMS.register("xms",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> XKSDHZ = ITEMS.register("xksdhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> WQJCZZ = ITEMS.register("wqjczz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> WQJCTZ = ITEMS.register("wqjctz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> TSSXTHZ = ITEMS.register("tssxthz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> TJPKFYZ = ITEMS.register("tjpkfyz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> TJ = ITEMS.register("tj",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SSKPZHZ = ITEMS.register("sskpzhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SRW = ITEMS.register("srw",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SMKWJ = ITEMS.register("smkwj",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> SJPJ = ITEMS.register("sjpj",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> QYLW = ITEMS.register("qylw",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> QGMZ = ITEMS.register("qgmz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> PSTP = ITEMS.register("pstp",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> MZXJ = ITEMS.register("mzxj",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> MNH = ITEMS.register("mnh",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> MDCJHZ = ITEMS.register("mdcjhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> LCHS = ITEMS.register("lchs",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> JJZKGHZ = ITEMS.register("jjzkghz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> JCXFPZ = ITEMS.register("jcxfpz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> HSKZHZ = ITEMS.register("hskzhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> GJZTQ = ITEMS.register("gjztq",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> GJRZZT = ITEMS.register("gjrzzt",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> GJPYZXX = ITEMS.register("gjpyzxx",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> GDSPRHZ = ITEMS.register("gdsprhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> CLDSMP = ITEMS.register("cldsmp",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> BJLJMHZ = ITEMS.register("bjljmhz",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> BDZY = ITEMS.register("bdzy",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> WHZH = ITEMS.register("whzh",
            () -> new Item(new Item.Properties()));
}