package com.chenkong.morecopperblock.block;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.function.Supplier;

/** Each level groups identical, contiguous ingredients in first-occurrence order. */
public enum AlloyName {
    BLOCK(AlloyCopperBlockItem.COMPOSITION, 9, null, "", "", "suffix"),
    CUT(AlloyCopperBlockItem.CUT_COMPOSITION, 4, BLOCK, "(", ")", "cut_suffix"),
    SLAB(AlloyCopperBlockItem.SLAB_COMPOSITION, 3, CUT, "[", "]", "cut_slab_suffix"),
    STAIRS(AlloyCopperBlockItem.STAIRS_COMPOSITION, 6, CUT, "[", "]", "cut_stairs_suffix"),
    CHISELED(AlloyCopperBlockItem.CHISELED_COMPOSITION, 2, SLAB, "{", "}", "chiseled_suffix");

    private static final String[] TYPE_TRANSLATION_KEYS = {
            "alloy.morecopperblock.type.copper",
            "alloy.morecopperblock.type.exposed",
            "alloy.morecopperblock.type.weathered",
            "alloy.morecopperblock.type.oxidized",
            "alloy.morecopperblock.type.waxed",
            "alloy.morecopperblock.type.waxed_exposed",
            "alloy.morecopperblock.type.waxed_weathered",
            "alloy.morecopperblock.type.waxed_oxidized"
    };

    private static final String[] COUNT_TRANSLATION_KEYS = {
            null,
            "alloy.morecopperblock.count.2",
            "alloy.morecopperblock.count.3",
            "alloy.morecopperblock.count.4",
            "alloy.morecopperblock.count.5",
            "alloy.morecopperblock.count.6",
            "alloy.morecopperblock.count.7",
            "alloy.morecopperblock.count.8",
            "alloy.morecopperblock.count.9"
    };

    private final Supplier<DataComponentType<AlloyComposition>> component;
    private final int groups;
    private final @Nullable AlloyName child;
    private final int width;
    private final String open;
    private final String close;
    private final String suffix;
    // Keep translated components rather than rendered strings so language changes still work.
    private final LinkedHashMap<AlloyComposition, Component> cache = new LinkedHashMap<>(32, 0.75f, true);

    AlloyName(Supplier<DataComponentType<AlloyComposition>> component, int groups, @Nullable AlloyName child,
              String open, String close, String suffix) {
        this.component = component;
        this.groups = groups;
        this.child = child;
        this.width = child == null ? 1 : child.groups * child.width;
        this.open = open;
        this.close = close;
        this.suffix = "alloy.morecopperblock." + suffix;
    }

    public @Nullable AlloyComposition composition(DataComponentGetter source) {
        AlloyComposition values = source.get(component.get());
        return values != null && values.size() == groups * width ? values : null;
    }

    @Nullable Component nameFor(ItemStack stack) {
        AlloyComposition values = composition(stack);
        return values == null ? null : cachedName(values);
    }

    private synchronized @Nullable Component cachedName(AlloyComposition values) {
        Component cached = cache.get(values);
        if (cached != null) return cached.copy();

        if (this == BLOCK && uniform(values, 0, 9, 0)) return null;

        Component name = build(values, 0).append(Component.translatable(suffix));
        cache.put(values, name);
        if (cache.size() > 32) cache.pollFirstEntry();
        return name.copy();
    }

    private MutableComponent build(AlloyComposition values, int offset) {
        MutableComponent result = Component.empty();
        // At most nine positions. Track matches without copying sublists or building string keys.
        int used = 0;
        boolean first = true;
        for (int i = 0; i < groups; i++) {
            if ((used & (1 << i)) != 0) continue;
            int start = offset + i * width;
            // Chiseled blocks include both slabs, even if a slab contains only plain copper.
            if (this != CHISELED && uniform(values, start, width, 0)) continue;

            StringBuilder positions = new StringBuilder();
            if (!first) positions.append('-');
            first = false;
            positions.append(i + 1);
            int count = 1;
            for (int j = i + 1; j < groups; j++) {
                if ((used & (1 << j)) == 0 && same(values, start, offset + j * width, width)) {
                    used |= 1 << j;
                    positions.append(',').append(j + 1);
                    count++;
                }
            }
            result.append(positions.append('-').toString());
            if (count > 1) result.append(Component.translatable(COUNT_TRANSLATION_KEYS[count - 1]));

            int type = values.get(start);
            if (child == null) {
                result.append(Component.translatable(TYPE_TRANSLATION_KEYS[type]));
            } else {
                result.append(open);
                if (child == BLOCK && uniform(values, start, width, type)) {
                    result.append(Component.translatable(TYPE_TRANSLATION_KEYS[type]));
                } else {
                    result.append(child.build(values, start));
                }
                result.append(close);
            }
        }
        return result;
    }

    private static boolean same(AlloyComposition values, int a, int b, int length) {
        for (int i = 0; i < length; i++) {
            if (values.get(a + i) != values.get(b + i)) return false;
        }
        return true;
    }

    private static boolean uniform(AlloyComposition values, int start, int length, int type) {
        for (int i = 0; i < length; i++) {
            if (values.get(start + i) != type) return false;
        }
        return true;
    }
}
