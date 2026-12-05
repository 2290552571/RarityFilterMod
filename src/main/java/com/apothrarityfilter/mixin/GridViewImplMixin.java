package com.apothrarityfilter.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.apothrarityfilter.Config;
import com.apothrarityfilter.client.RarityFilterState;
import com.refinedmods.refinedstorage.screen.grid.stack.IGridStack;
import com.refinedmods.refinedstorage.screen.grid.view.GridViewImpl;

/**
 * 在网格排序结束后，直接对显示列表 {@code stacks} 做品质过滤。
 *
 * <p>为什么不接 {@code getActiveFilters()}：那是 private 方法，属于非公开 API，
 * 且返回值可能被其它模组（例如 rs_integration 的搜索缓存）替换或跳过，
 * 一旦不生效就会表现为"点了按钮但列表不变"。</p>
 *
 * <p>这里改为在 {@code forceSort()} / {@code sort()} 的末尾处理结果字段：
 * 无论内部过滤链如何被改写，最终显示的列表都会被我们裁剪一遍；
 * 数据源 {@code map} 保持完整，因此切回"全部"时能完整恢复。</p>
 */
// remap = false：本类只涉及精致存储自己的成员（stacks 字段、sort/forceSort），
// 没有 MC 成员需要重映射；不加会被注解处理器当成"缺失映射的 @Shadow 字段"而编译失败。
@Mixin(value = GridViewImpl.class, remap = false)
public abstract class GridViewImplMixin {
    @Shadow
    private List<IGridStack> stacks;

    @Inject(method = "forceSort", at = @At("TAIL"), remap = false)
    private void rarityfilter$filterAfterForceSort(CallbackInfo ci) {
        if (!Config.gridFilterEnabled()) {
            return;
        }
        this.stacks = RarityFilterState.filterList(this.stacks);
    }

    /**
     * 兜底：rs_integration 会在 {@code forceSort} 的 HEAD 处取消调用（搜索缓存短路），
     * 此时上面的 TAIL 不会执行，但 {@code sort()} 本身仍会正常返回。
     */
    @Inject(method = "sort", at = @At("TAIL"), remap = false)
    private void rarityfilter$filterAfterSort(CallbackInfo ci) {
        if (!Config.gridFilterEnabled()) {
            return;
        }
        this.stacks = RarityFilterState.filterList(this.stacks);
    }
}
