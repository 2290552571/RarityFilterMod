package com.apothrarityfilter;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * 品质筛选（Rarity Filter for Apotheosis）。
 *
 * <p>纯客户端功能：在精致存储（Refined Storage）的网格界面左侧追加一个品质筛选侧边按钮，
 * 按神化（Apotheosis）的品质（LootRarity）过滤网格中的物品。</p>
 *
 * <p>本类会被专用服务端加载，因此不得引用任何客户端类型。</p>
 */
@Mod(ApothRarityFilter.MOD_ID)
public final class ApothRarityFilter {
    public static final String MOD_ID = "rarityfilter";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ApothRarityFilter() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
    }
}
