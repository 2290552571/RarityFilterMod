package com.apothrarityfilter.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.apothrarityfilter.ApothRarityFilter;
import com.refinedmods.refinedstorage.screen.grid.stack.IGridStack;

import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 品质筛选的客户端状态：当前选中的品质、可选品质列表，以及单个物品是否命中的判定。
 *
 * <p>状态是静态的，因此与精致存储自带的搜索框一样，在同一会话内跨界面保持（重启后回到“全部”）。</p>
 */
public final class RarityFilterState {
    /** 0 = 不筛选；1..n 对应 {@link #entries} 的下标 + 1。 */
    private static final int ALL = 0;

    private static final ItemStack ALL_ICON = new ItemStack(Items.NETHER_STAR);

    private static int index = ALL;
    private static List<Entry> entries = Collections.emptyList();
    private static List<ResourceLocation> cachedIds = Collections.emptyList();
    private static boolean failureLogged;
    private static int testCalls;
    private static int testHits;
    private static boolean sampleLogged;
    private static boolean appliedLogged;

    public record Entry(ResourceLocation id, Component name, ItemStack icon) {}

    private RarityFilterState() {
    }

    /**
     * 同步神化品质注册表。神化的品质表是数据驱动的（数据包重载会重建实例），
     * 所以每次网格重新排序前都比对一次，变了就重建。
     */
    public static void ensureReady() {
        List<DynamicHolder<LootRarity>> ordered = collectRarities();

        List<ResourceLocation> ids = new ArrayList<>(ordered.size());
        for (DynamicHolder<LootRarity> holder : ordered) {
            if (holder != null && holder.isBound()) {
                ids.add(holder.getId());
            }
        }
        if (ids.equals(cachedIds)) {
            return;
        }
        rebuild(ordered);
    }

    /**
     * 取品质顺序表。
     *
     * <p>首选 {@code getOrderedRarities()}；某些环境下该字段可能还没被 onReload 填充
     * （返回 null 或空），此时从最小品质沿 {@code next()} 链兜底遍历。</p>
     */
    private static List<DynamicHolder<LootRarity>> collectRarities() {
        try {
            List<DynamicHolder<LootRarity>> ordered = RarityRegistry.INSTANCE.getOrderedRarities();
            if (ordered != null && !ordered.isEmpty()) {
                return ordered;
            }
        } catch (Throwable t) {
            logFailureOnce(t);
        }

        List<DynamicHolder<LootRarity>> fallback = new ArrayList<>();
        try {
            DynamicHolder<LootRarity> current = RarityRegistry.getMinRarity();
            for (int guard = 0; guard < 32 && current != null && current.isBound(); guard++) {
                fallback.add(current);
                DynamicHolder<LootRarity> next = RarityRegistry.next(current);
                if (next == null || next.getId().equals(current.getId())) {
                    break;
                }
                current = next;
            }
        } catch (Throwable t) {
            logFailureOnce(t);
        }
        return fallback;
    }

    private static void rebuild(List<DynamicHolder<LootRarity>> ordered) {
        List<Entry> newEntries = new ArrayList<>(ordered.size());
        List<ResourceLocation> newIds = new ArrayList<>(ordered.size());
        for (DynamicHolder<LootRarity> holder : ordered) {
            if (holder == null || !holder.isBound()) {
                continue;
            }
            LootRarity rarity = holder.get();
            Item material = rarity.getMaterial();
            ItemStack icon = (material == null || material == Items.AIR)
                    ? new ItemStack(Items.NETHER_STAR)
                    : new ItemStack(material);
            newEntries.add(new Entry(holder.getId(), rarity.toComponent(), icon));
            newIds.add(holder.getId());
        }
        entries = List.copyOf(newEntries);
        cachedIds = List.copyOf(newIds);
        if (index > entries.size()) {
            index = ALL;
        }
        ApothRarityFilter.LOGGER.info("神化品质筛选：品质表已加载 {} 个 -> {}", entries.size(), cachedIds);
    }

    public static int entryCount() {
        return entries.size();
    }

    public static int count() {
        return entries.size() + 1;
    }

    public static boolean isActive() {
        return index > ALL && index <= entries.size();
    }

    public static ItemStack icon() {
        return isActive() ? entries.get(index - 1).icon() : ALL_ICON;
    }

    public static String tooltip() {
        if (entries.isEmpty()) {
            return Component.translatable("gui.apothrarityfilter.tooltip.not_loaded").getString();
        }
        Component name = isActive()
                ? entries.get(index - 1).name()
                : Component.translatable("gui.apothrarityfilter.tooltip.all");
        return Component.translatable("gui.apothrarityfilter.tooltip.filter", name).getString();
    }

    /** 循环切换；dir 为 1 或 -1（Shift 反向）。 */
    public static void cycle(int dir) {
        ensureReady();
        int size = count();
        if (size <= 1) {
            ApothRarityFilter.LOGGER.info("神化品质筛选：品质表为空，无法切换（entries=0）");
            return;
        }
        index = Math.floorMod(index + dir, size);
        ApothRarityFilter.LOGGER.info("神化品质筛选：切换为 {}（{}/{}）",
                isActive() ? entries.get(index - 1).id() : "全部", index, size - 1);
    }

    /**
     * 过滤显示列表。
     *
     * <p>不修改传入列表：需要裁剪时返回新列表，未命中任何过滤时原样返回，避免每帧多余分配。
     * 数据源（网格内部的 map）不受影响，所以切回"全部"能完整恢复。</p>
     */
    public static List<IGridStack> filterList(List<IGridStack> source) {
        if (source == null || source.isEmpty() || !isActive()) {
            return source;
        }
        List<IGridStack> filtered = new ArrayList<>(source.size());
        for (IGridStack stack : source) {
            if (testStack(stack)) {
                filtered.add(stack);
            }
        }
        if (filtered.size() == source.size()) {
            return source;
        }
        if (!appliedLogged) {
            appliedLogged = true;
            ApothRarityFilter.LOGGER.info("神化品质筛选：过滤已生效 {} -> {}（品质 {}）",
                    source.size(), filtered.size(), entries.get(index - 1).id());
        }
        return filtered;
    }

    /** 重置单次统计（切换筛选前调用）。 */
    public static void resetStats() {
        testCalls = 0;
        testHits = 0;
    }

    public static int testCalls() {
        return testCalls;
    }

    public static int testHits() {
        return testHits;
    }

    /**
     * 精致存储的网格条目过滤入口。
     *
     * <p>只用接口方法 {@code IGridStack#getIngredient()} 取内容，不依赖具体实现类：
     * 装了 rs_integration 时条目是它自己的实现，按 ItemGridStack 做 instanceof 会全部落空。</p>
     */
    public static boolean testStack(IGridStack stack) {
        if (!isActive()) {
            return true;
        }
        Object ingredient = null;
        if (stack != null) {
            try {
                ingredient = stack.getIngredient();
            } catch (Throwable t) {
                logFailureOnce(t);
            }
        }
        boolean hit = ingredient instanceof ItemStack item && !item.isEmpty() && test(item);
        testCalls++;
        if (hit) {
            testHits++;
        }
        return hit;
    }

    /**
     * 判定单个物品是否属于当前选中的品质。
     *
     * <p>覆盖神化的三类内容：</p>
     * <ol>
     *   <li>带词缀的装备与宝石：品质写在 {@code affix_data.rarity}，用 {@link AffixHelper#getRarity} 读取；</li>
     *   <li>品质材料：物品本身即某个品质的材料，用 {@link RarityRegistry#getMaterialRarity} 反查。</li>
     * </ol>
     */
    public static boolean test(ItemStack stack) {
        if (!isActive()) {
            return true;
        }
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            ResourceLocation want = entries.get(index - 1).id();

            DynamicHolder<LootRarity> holder = AffixHelper.getRarity(stack);
            if (!sampleLogged) {
                sampleLogged = true;
                ApothRarityFilter.LOGGER.info("神化品质筛选：样本物品 {} 品质={} 目标={}",
                        stack.getItem(), holder != null && holder.isBound() ? holder.getId() : "unbound", want);
            }
            if (holder != null && holder.isBound()) {
                return want.equals(holder.getId());
            }

            Item item = stack.getItem();
            if (RarityRegistry.isMaterial(item)) {
                DynamicHolder<LootRarity> materialRarity = RarityRegistry.getMaterialRarity(item);
                return materialRarity != null && materialRarity.isBound()
                        && want.equals(materialRarity.getId());
            }
            return false;
        } catch (Throwable t) {
            // 数据未加载 / NBT 异常时宁可不过滤，也不要让物品从网格里消失。
            logFailureOnce(t);
            return true;
        }
    }

    private static void logFailureOnce(Throwable t) {
        if (!failureLogged) {
            failureLogged = true;
            ApothRarityFilter.LOGGER.warn("品质筛选无法读取神化品质数据，已临时禁用过滤", t);
        }
    }
}
