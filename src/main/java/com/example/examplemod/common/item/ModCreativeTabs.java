package com.example.examplemod.common.item;

import com.example.examplemod.EndfieldStoreMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EndfieldStoreMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB =
            CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.examplemod"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> new ItemStack(ModItems.CZBQL.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.WULING_DISPATCH_SCROLL.get());
                        output.accept(ModItems.SIHAO_GUANDI_DISPATCH_SCROLL.get());
                        output.accept(ModItems.YAOSHI.get());
                        output.accept(ModItems.YOU.get());
                        output.accept(ModItems.MOTUOCHE.get());
                        output.accept(ModItems.ZHONMODI_DITAI.get());
                        output.accept(ModItems.RGBG.get());
                        output.accept(ModItems.SZCR.get());
                        output.accept(ModItems.WLSDSHGDGTZHT.get());
                        output.accept(ModItems.XXZY.get());
                        output.accept(ModItems.LZXHXK.get());
                        output.accept(ModItems.ZPZS.get());
                        output.accept(ModItems.ZDZS.get());
                        output.accept(ModItems.YZ.get());
                        output.accept(ModItems.YSHYMHZ.get());
                        output.accept(ModItems.YRSWF.get());
                        output.accept(ModItems.YHKTKHZ.get());
                        output.accept(ModItems.YGBDYC.get());
                        output.accept(ModItems.XYYP.get());
                        output.accept(ModItems.XYLZZ.get());
                        output.accept(ModItems.XYLZ.get());
                        output.accept(ModItems.XTJKHZ.get());
                        output.accept(ModItems.XRGDTWQ.get());
                        output.accept(ModItems.XRGDLP.get());
                        output.accept(ModItems.XRGD.get());
                        output.accept(ModItems.XMS.get());
                        output.accept(ModItems.XKSDHZ.get());
                        output.accept(ModItems.WQJCZZ.get());
                        output.accept(ModItems.WQJCTZ.get());
                        output.accept(ModItems.TSSXTHZ.get());
                        output.accept(ModItems.TJPKFYZ.get());
                        output.accept(ModItems.TJ.get());
                        output.accept(ModItems.SSKPZHZ.get());
                        output.accept(ModItems.SRW.get());
                        output.accept(ModItems.SMKWJ.get());
                        output.accept(ModItems.SJPJ.get());
                        output.accept(ModItems.QYLW.get());
                        output.accept(ModItems.QGMZ.get());
                        output.accept(ModItems.PSTP.get());
                        output.accept(ModItems.MZXJ.get());
                        output.accept(ModItems.MNH.get());
                        output.accept(ModItems.MDCJHZ.get());
                        output.accept(ModItems.LCHS.get());
                        output.accept(ModItems.JJZKGHZ.get());
                        output.accept(ModItems.JCXFPZ.get());
                        output.accept(ModItems.HSKZHZ.get());
                        output.accept(ModItems.GJZTQ.get());
                        output.accept(ModItems.GJRZZT.get());
                        output.accept(ModItems.GJPYZXX.get());
                        output.accept(ModItems.GDSPRHZ.get());
                        output.accept(ModItems.CLDSMP.get());
                        output.accept(ModItems.BJLJMHZ.get());
                        output.accept(ModItems.BDZY.get());
                        output.accept(ModItems.WHZH.get());
                        output.accept(ModItems.SJ.get());
                        output.accept(ModItems.KUAIDI_FASHEQI.get());
                        output.accept(ModItems.KUAIDI.get());
                        output.accept(ModItems.DIANCHI.get());
                        output.accept(ModItems.YSZZ.get());
                        output.accept(ModItems.ZMDYS.get());
                        output.accept(ModItems.CAILUZHUANG.get());
                    }).build());

    public static class CreativeTabHandler {
        public static void addCreative(BuildCreativeModeTabContentsEvent event) {
            // 添加采录桩蛋到原版生物蛋标签页
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
                event.accept(ModItems.CLZGEE.get());
            }
        }
    }
}