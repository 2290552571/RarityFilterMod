package com.apothrarityfilter.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.apothrarityfilter.Config;
import com.apothrarityfilter.client.RarityFilterState;
import com.huanghuang.rsintegration.feature.unifiedgrid.client.UnifiedGridView;
import com.refinedmods.refinedstorage.screen.grid.stack.IGridStack;

/**
 * 兼容 rs_integration（Unified Grid）：装了它之后网格实际使用的是
 * {@code UnifiedGridView}（独立实现 IGridView），而不是 {@code GridViewImpl}，
 * 因此必须单独接驳，否则品质筛选完全不会生效。
 *
 * <p>该类不存在时由所在 mixin 配置的 {@code required: false} 兜住，不会导致启动失败。</p>
 */
@Mixin(value = UnifiedGridView.class, remap = false)
public abstract class UnifiedGridViewMixin {
    /** 显示列表（getStacks() 返回的就是它），完整数据在 rows/rowIds 里，不动它们。 */
    @Shadow
    private List<IGridStack> visible;

    @Inject(method = "sort", at = @At("TAIL"), remap = false)
    private void rarityfilter$filterAfterSort(CallbackInfo ci) {
        if (!Config.gridFilterEnabled()) {
            return;
        }
        this.visible = RarityFilterState.filterList(this.visible);
    }

    @Inject(method = "forceSort", at = @At("TAIL"), remap = false)
    private void rarityfilter$filterAfterForceSort(CallbackInfo ci) {
        if (!Config.gridFilterEnabled()) {
            return;
        }
        this.visible = RarityFilterState.filterList(this.visible);
    }
}
