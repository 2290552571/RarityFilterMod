package com.apothrarityfilter.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.apothrarityfilter.Config;
import com.apothrarityfilter.client.RarityFilterSideButton;
import com.refinedmods.refinedstorage.screen.BaseScreen;
import com.refinedmods.refinedstorage.screen.grid.GridScreen;

/**
 * 在网格界面初始化完成后，往左侧按钮列追加品质筛选按钮。
 *
 * <p>BaseScreen.init() 每次都会把 sideButtonY 重置为 6 并清空按钮列表，然后才调用 onPostInit，
 * 因此在 onPostInit 末尾添加不会重复，也会自动纵向排到精致存储自带按钮的下方。</p>
 */
@Mixin(GridScreen.class)
public abstract class GridScreenMixin {
    // remap = false：onPostInit 是精致存储自己的方法名，不在 MC 映射表里。
    @Inject(method = "onPostInit", at = @At("TAIL"), remap = false)
    private void apothrarityfilter$addRarityButton(int leftPos, int topPos, CallbackInfo ci) {
        if (!Config.gridFilterEnabled()) {
            return;
        }
        GridScreen self = (GridScreen) (Object) this;
        ((BaseScreen<?>) (Object) this).addSideButton(new RarityFilterSideButton(self));
    }
}
