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

public class CutAlloySlabRecipe extends CustomRecipe {

    public CutAlloySlabRecipe() {
        super();
    }

    /**
     * Slab pattern: exactly 3 cut copper blocks in a single row.
     * Accepts both alloy cut copper blocks and vanilla cut copper blocks.
     * If all 3 are the same vanilla block, defers to the vanilla recipe.
     * Outputs 6 alloy slabs.
     */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 1) return false;

        boolean hasAlloy = false;
        Block firstVanilla = null;
        boolean allSameVanilla = true;

        for (int col = 0; col < 3; col++) {
            ItemStack stack = input.getItem(col, 0);
            if (stack.isEmpty()) return false;
            if (!CopperIngredient.CUT.matches(stack)) return false;

            Block block = ((BlockItem) stack.getItem()).getBlock();
            if (CopperIngredient.CUT.isAlloy(block)) {
                hasAlloy = true;
            } else {
                if (firstVanilla == null) firstVanilla = block;
                else if (block != firstVanilla) allSameVanilla = false;
            }
        }

        // If all 3 are the same vanilla block, let the vanilla recipe handle it
        if (!hasAlloy && allSameVanilla) return false;

        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        var builder = new AlloyComposition.Builder(108);
        for (int col = 0; col < 3; col++) {
            CopperIngredient.CUT.appendTo(builder, input.getItem(col, 0));
        }
        AlloyComposition composition = builder.build();
        ItemStack result = new ItemStack(MoreCopperBlock.CUT_ALLOY_COPPER_SLAB.get(), 6);
        result.set(AlloyCopperBlockItem.SLAB_COMPOSITION.get(), composition);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipeSerializers.CUT_ALLOY_SLAB_RECIPE.get();
    }
}
