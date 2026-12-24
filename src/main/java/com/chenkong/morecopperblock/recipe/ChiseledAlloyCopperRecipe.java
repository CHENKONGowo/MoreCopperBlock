package com.chenkong.morecopperblock.recipe;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class ChiseledAlloyCopperRecipe extends CustomRecipe {

    public ChiseledAlloyCopperRecipe() {
        super();
    }

    /**
     * Chiseled pattern: exactly 2 cut copper slabs stacked vertically (1×2).
     * Accepts both alloy and vanilla cut copper slabs.
     * If both are the same vanilla block, defers to the vanilla recipe.
     * Outputs 1 chiseled alloy copper block.
     */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 1 || input.height() != 2) return false;

        boolean hasAlloy = false;
        Block firstVanilla = null;
        boolean allSameVanilla = true;

        for (int row = 0; row < 2; row++) {
            ItemStack stack = input.getItem(0, row);
            if (stack.isEmpty()) return false;
            if (!CopperIngredient.SLAB.matches(stack)) return false;

            Block block = ((BlockItem) stack.getItem()).getBlock();
            if (CopperIngredient.SLAB.isAlloy(block)) {
                hasAlloy = true;
            } else {
                if (firstVanilla == null) firstVanilla = block;
                else if (block != firstVanilla) allSameVanilla = false;
            }
        }

        // If both are the same vanilla slab, let the vanilla recipe handle it
        if (!hasAlloy && allSameVanilla) return false;

        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        var builder = new AlloyComposition.Builder(216);
        for (int row = 0; row < 2; row++) {
            CopperIngredient.SLAB.appendTo(builder, input.getItem(0, row));
        }
        AlloyComposition composition = builder.build();
        ItemStack result = new ItemStack(MoreCopperBlock.CHISELED_ALLOY_COPPER_BLOCK.get(), 1);
        result.set(AlloyCopperBlockItem.CHISELED_COMPOSITION.get(), composition);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipeSerializers.CHISELED_ALLOY_COPPER_RECIPE.get();
    }
}
