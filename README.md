
任务列表就3个任务
任务每天都会刷新
每个任务都需要4中物品原材料 食品 药剂 加工品
大型货物，报酬312000(*0.7*根据快递的受损程度计算)，每种物品8000个
中型货物，报酬150787(*0.7*根据快递的受损程度计算)，每种物品4000个
小型货物，报酬 104860(*0.7*根据快递的受损程度计算)，每种物品2000个

玩家接取委托之后会在玩家的附近生成一个那个对应大小的快递箱，然后玩家右键快递箱会有对应物品的数量提示之类的，然后按要求放好物品，点击打包按钮(物品种类数量不对都无法点击打包按钮)
就获得一个快递箱物品，无法丢弃和放入GUI(如果玩家背包式满的则随机丢弃一个物品拿上快递箱物品)
玩家用快递箱物品有点那个快递发射器(需要有电)则完成委托


玩家要是接取委托之后玩家没时间做可以转交，点击转交之后可以做其他任务，其他玩家打开委托列表就不止是看到3个了会看到其他玩家转交的委托
如果有玩家转接了，则把快递箱物品弄到接取委托的那个玩家附近，然后其他玩家就看不到那个转接的委托了
如果在特定时间内没人接取则扣除报酬*0.3
转接和普通委托都是没人接取或者做完，（24小时内）就扣除报酬*0.3





委托正清情况下应该是游戏天数发生变化的时候就触发刷新，以下情况有变化
正常委托接取
情况1
玩家A接取委托之后，第一天没完成（储存刷新天数），当他第二天完成或者超时的时候就立刻处理储存的刷新
情况2
玩家A接取委托之后，当天就完成了，不立刻刷新，因为没储存的刷新天数，当游戏天数发生变化的时候也就是第二天就立刻刷新

正常委托转接
这里要注意的是处理超时和完成都是处理玩家A的，不用管玩家B是否完成，因为玩家B接取A转接的委托的时候A的转接的委托就是完成的了
情况1
玩家A转接委托之后，第一天没人接取委托（储存刷新天数），当第二天有人接取或者超时的时候就立刻处理储存的刷新，这里只刷新玩家A对应地区的3个委托
情况2
玩家A转接委托之后，当天就有人接取了，不立刻刷新，因为没储存的刷新天数，当游戏天数发生变化的时候也就是第二天就立刻刷新

接取其他玩家转接的委托（这里有一个问题就是我接取A转接的委托之倒计时的那个时间戳应该更新一下因为他是我的委托了应该从新从24小时倒计时）
情况1
接取B转接的委托之后，第一天没完成（储存刷新天书啊），当第二天完成或者超时的时候就立刻处理储存的刷新，刷新玩家B的对应地区的3个委托
情况2
接取委托之后，当天就完成了，不立刻刷新，因为没储存的刷新天数，当游戏天数发生变化的时候也就是第二天就立刻刷新









BlockEntity 中自定义存储逻辑（用 ItemStackHandler 或自定义 NBT）
GUI 中自己绘制物品 + 自己处理点击逻辑









### 资源材料类
- aggagrit - 阿格 grit
- aggagrit_block - 阿格 grit 块
- aggagrit_cluster - 阿格 grit 簇
- aketine - 阿凯汀
- aketine_powder - 阿凯汀粉
- aketine_seed - 阿凯汀种子
- amber_rice - 琥珀稻
- amber_rice_seed - 琥珀稻种子
- amethyst_bottle - 紫水晶瓶
- amethyst_component - 紫水晶组件
- amethyst_fiber - 紫水晶纤维
- amethyst_ore - 紫水晶矿石
- amethyst_part - 紫水晶零件
- amethyst_powder - 紫水晶粉
- arts_tube - 源石技艺管
- arts_vial - 源石技艺瓶
- carbon - 碳
- carbon_powder - 碳粉
- chitin_bit - 甲壳碎片
- citrome - 柠檬石
- citrome_powder - 柠檬石粉
- citrome_seed - 柠檬石种子
- citromix - 柠檬混合粉
- cuprium - 铜
- cuprium_component - 铜组件
- cuprium_jar - 铜罐
- cuprium_ore - 铜矿
- cuprium_part - 铜零件
- cuprium_powder - 铜粉
- dense_carbon_powder - 致密碳粉
- dense_ferrium_powder - 致密铁粉
- dense_originium_powder - 致密源石粉
- dense_origocrust_powder - 致密源石外壳粉
- ferrium - 铁
- ferrium_bottle - 铁瓶
- ferrium_component - 铁组件
- ferrium_ore - 铁矿石
- ferrium_part - 铁零件
- ferrium_powder - 铁粉
- fillet - 鱼片
- firebuckle - 火扣
- firebuckle_powder - 火扣粉
- fluffed_jincao - 蓬松金草
- fluffed_jincao_powder - 蓬松金草粉
- garden_fried_rice - 花园炒饭
- garden_stir_fry - 花园炒菜
- glowbug - 萤火虫
- grass_chaff - 草屑
- ground_buckflower_powder - 磨碎的 buckflower 粉
- ground_citrome_powder - 磨碎的柠檬石粉
- hc_battery - HC 电池
- hollow_bone - 空心骨
- hollow_bonechip - 空心骨片
- industrial_explosive - 工业炸药
- jincao - 金草
- jincao_drink - 金草饮料
- jincao_powder - 金草粉
- jincao_seed - 金草种子
- jincao_tea - 金草茶
- lc_battery - LC 电池
- originium_ore - 源石矿石
- originium_powder - 源石粉
- origocrust - 源石外壳
- origocrust_powder - 源石外壳粉
- packed_origocrust - 压缩源石外壳
- redjade_ginseng - 红jade人参
- redjade_ginseng_seed - 红jade人参种子
- reed_rye - 芦苇黑麦
- reed_rye_seed - 芦苇黑麦种子
- sandleaf - 沙叶
- sandleaf_powder - 沙叶粉
- sandleaf_seed - 沙叶种子
- savory_fillet - 美味鱼片
- savory_tangbao - 美味汤包
- savory_tangmian - 美味汤面
- scorchbug - 焦虫
- sc_battery - SC 电池
- soaked_wood - 浸泡过的木材
- soaked_woodchip - 浸泡过的木屑
- stabilized_carbon - 稳定碳
- steel - 钢
- steel_bottle - 钢瓶
- steel_jar - 钢罐
- steel_part - 钢零件
- tartpepper - 酸椒
- tartpepper_pickle - 酸椒泡菜
- tartpepper_salad - 酸椒沙拉
- tartpepper_seed - 酸椒种子
- thorny_yazhen - 多刺雅真
- thorny_yazhen_powder - 多刺雅真粉
- umbraline - 暗影线
- wood - 木材
- yazhen - 雅真
- yazhen_powder - 雅真粉
- yazhen_seed - 雅真种子
- yazhen_spray_l - 雅真喷雾 L
- yazhen_spray_s - 雅真喷雾 S
- yazhen_syringe_a - 雅真注射器 A
- yazhen_syringe_c - 雅真注射器 C
### 食物和药剂类
- ashpin_remedy - 灰针药剂
- bizarrotack - 奇异 tack
- bizarro_chili - 奇异辣椒
- blanched_remedy - 漂白药剂
- buckflower - 巴克花
- buckflower_powder - 巴克花粉
- buckflower_seed - 巴克花种子
- buckpill_l - 巴克丸 L
- buckpill_rf - 巴克丸 RF
- buckpill_s - 巴克丸 S
- buck_capsule_a - 巴克胶囊 A
- buck_capsule_b - 巴克胶囊 B
- buck_capsule_c - 巴克胶囊 C
- bugtack - 虫 tack
- canned_citrome_a - 罐装柠檬石 A
- canned_citrome_b - 罐装柠檬石 B
- canned_citrome_c - 罐装柠檬石 C
- cartilage_bit - 软骨碎片
- cartilage_tack - 软骨 tack
- citrobucky_mix - 柠檬巴克混合粉
- citrome_jam - 柠檬石果酱
- citrome_jelly - 柠檬石果冻
- citrome_pudding - 柠檬石布丁
- citromix_l - 柠檬混合粉 L
- citromix_rf - 柠檬混合粉 RF
- citromix_ss - 柠檬混合粉 SS
- coarse_flatbread - 粗面包
- corrective_remedy - 修正药剂
- fillet_confit - 油封鱼片
- firestove_rice - 火炉饭
- firetack - 火 tack
- fortifying_infusion - 强化输液
- ginseng_meat_stew - 人参炖肉
- hot_crunchy_ribs - 热脆排骨
- jincao_infusion - 金草输液
- jincao_tisane - 金草药茶
- kunst_tube - 昆斯特管
- kunst_vial - 昆斯特瓶
- meat_stir_fry - 肉炒菜
- mossfield_pie - 苔藓场馅饼
- perplexing_medication - 令人困惑的药物
- preserve_stew - 腌制炖菜
- sensory_remedy - 感官药剂
- smoked_riceball - 熏饭团
- tartpepper_pickle - 酸椒泡菜
- tartpepper_salad - 酸椒沙拉
- valley_graybread - 山谷灰面包
- wuling_fried_rice - 武陵炒饭
### 工具和装备类
- cryston_bottle - 水晶瓶
- cryston_component - 水晶组件
- cryston_fiber - 水晶纤维
- cryston_part - 水晶零件
- cryston_powder - 水晶粉




















武陵---
委托人-

收件人-





四号谷地---

委托人-
不是废品佬
莫莉
陆言

收件人-
英格
齐纶
彦宁
常沄
杰里米


特殊委托人(两个地区都有)-
57.39%的概率robot发布委托的寄件人是robot，一天只能刷出两个robot委托人
完美完成robot委托时，有3%的概率会给玩家一份精美的赠礼。礼品可能是调度卷，药剂，食物，三选一。
