package com.chenkong.morecopperblock.recipe;

import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopperCollection;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

import static com.chenkong.morecopperblock.MoreCopperBlock.*;

/** The same type mapping is used for matching and for packing every crafting input. */
enum CopperIngredient {
    BLOCK(9, AlloyCopperBlockItem.COMPOSITION, Blocks.COPPER_BLOCK, ALLOY_COPPER_BLOCK),
    CUT(36, AlloyCopperBlockItem.CUT_COMPOSITION, Blocks.CUT_COPPER, CUT_ALLOY_COPPER_BLOCK),
    SLAB(108, AlloyCopperBlockItem.SLAB_COMPOSITION, Blocks.CUT_COPPER_SLAB, CUT_ALLOY_COPPER_SLAB);

    private final int slots;
    private final Supplier<DataComponentType<AlloyComposition>> component;
    private final Block[] vanilla;
    private final DeferredBlock<?> alloy;

    CopperIngredient(int slots, Supplier<DataComponentType<AlloyComposition>> component,
                     WeatheringCopperCollection<Block> copper, DeferredBlock<?> alloy) {
        this.slots = slots;
        this.component = component;
        this.alloy = alloy;
        var plain = copper.weathering();
        var waxed = copper.waxed();
        this.vanilla = new Block[] {
                plain.unaffected(), plain.exposed(), plain.weathered(), plain.oxidized(),
                waxed.unaffected(), waxed.exposed(), waxed.weathered(), waxed.oxidized()
        };
    }

    boolean matches(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item
                && (isAlloy(item.getBlock()) || vanillaType(item.getBlock()) >= 0);
    }

    boolean isAlloy(Block block) {
        return block == alloy.get();
    }

    private int vanillaType(Block block) {
        for (int i = 0; i < vanilla.length; i++) {
            if (block == vanilla[i]) return i;
        }
        return -1;
    }

    void appendTo(AlloyComposition.Builder builder, ItemStack stack) {
        Block block = ((BlockItem) stack.getItem()).getBlock();
        if (!isAlloy(block)) {
            builder.fill(vanillaType(block), slots);
            return;
        }
        AlloyComposition part = stack.get(component.get());
        if (part == null || part.size() != slots) builder.fill(0, slots);
        else builder.append(part);
    }
}
