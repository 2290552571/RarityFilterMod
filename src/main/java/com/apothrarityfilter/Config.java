package com.apothrarityfilter;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 客户端配置。
 *
 * <p>提供总开关：关闭后 Mixin 完全不介入，网格行为与未安装本模组时一致，
 * 便于玩家在出现冲突时自救，也避免模组在他人整合包里"不可控"。</p>
 */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_GRID_FILTER;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Rarity filter settings").push("grid");
        ENABLE_GRID_FILTER = builder
                .comment("Add the rarity filter button to Refined Storage grids and filter items by Apotheosis rarity.")
                .define("enableGridFilter", true);
        builder.pop();
        SPEC = builder.build();
    }

    private Config() {
    }

    /**
     * 配置尚未加载时按"启用"处理，避免早期调用把功能误关掉。
     */
    public static boolean gridFilterEnabled() {
        try {
            return ENABLE_GRID_FILTER.get();
        } catch (Throwable t) {
            return true;
        }
    }
}
