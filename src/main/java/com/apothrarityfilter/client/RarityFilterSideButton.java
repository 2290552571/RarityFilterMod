package com.apothrarityfilter.client;

import com.apothrarityfilter.ApothRarityFilter;
import com.refinedmods.refinedstorage.screen.grid.GridScreen;
import com.refinedmods.refinedstorage.screen.grid.view.IGridView;
import com.refinedmods.refinedstorage.screen.widget.sidebutton.SideButton;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/**
 * 网格左侧的品质筛选按钮：左键切到下一个品质，Shift + 左键切回上一个。
 *
 * <p>图标使用该品质对应的神化材料物品；“全部”状态使用下界之星。</p>
 */
public class RarityFilterSideButton extends SideButton {
    private final GridScreen gridScreen;

    public RarityFilterSideButton(GridScreen screen) {
        super(screen);
        this.gridScreen = screen;
        ApothRarityFilter.LOGGER.info("神化品质筛选：按钮已挂载到网格界面");
    }

    @Override
    protected void renderButtonIcon(GuiGraphics graphics, int x, int y) {
        RarityFilterState.ensureReady();
        ItemStack icon = RarityFilterState.icon();
        screen.renderItem(graphics, x, y, icon);
    }

    @Override
    protected String getSideButtonTooltip() {
        return RarityFilterState.tooltip();
    }

    @Override
    public void onPress() {
        // @Override 在此同时起到校验作用：确认覆盖的确实是按钮的点击回调。
        IGridView view = gridScreen.getView();
        int beforeStacks = view.getStacks().size();
        int beforeAll = view.getAllStacks().size();
        RarityFilterState.resetStats();
        RarityFilterState.cycle(Screen.hasShiftDown() ? -1 : 1);
        view.sort();
        gridScreen.updateScrollbar();
        ApothRarityFilter.LOGGER.info(
                "神化品质筛选：点击后 view={} 前 stacks={} all={} 后 stacks={} 过滤调用={} 命中={}",
                view.getClass().getName(), beforeStacks, beforeAll, view.getStacks().size(),
                RarityFilterState.testCalls(), RarityFilterState.testHits());
    }
}
