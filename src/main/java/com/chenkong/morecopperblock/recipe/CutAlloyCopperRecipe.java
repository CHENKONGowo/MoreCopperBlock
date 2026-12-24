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

public class CutAlloyCopperRecipe extends CustomRecipe {

    public CutAlloyCopperRecipe() {
        super();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 2 || input.height() != 2) return false;

        boolean hasAlloy = false;
        Block firstVanilla = null;
        boolean allVanillaSame = true;

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                ItemStack stack = input.getItem(col, row);
                if (stack.isEmpty()) return false;
                if (!CopperIngredient.BLOCK.matches(stack)) return false;

                Block block = ((BlockItem) stack.getItem()).getBlock();
                if (CopperIngredient.BLOCK.isAlloy(block)) {
                    hasAlloy = true;
                } else {
                    if (firstVanilla == null) firstVanilla = block;
                    else if (block != firstVanilla) allVanillaSame = false;
                }
            }
        }

        // If all 4 are the same vanilla block, let the vanilla recipe handle it
        if (!hasAlloy && allVanillaSame) return false;

        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        var builder = new AlloyComposition.Builder(36);
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                CopperIngredient.BLOCK.appendTo(builder, input.getItem(col, row));
            }
        }
        AlloyComposition composition = builder.build();
        ItemStack result = new ItemStack(MoreCopperBlock.CUT_ALLOY_COPPER_BLOCK.get(), 4);
        result.set(AlloyCopperBlockItem.CUT_COMPOSITION.get(), composition);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipeSerializers.CUT_ALLOY_COPPER_RECIPE.get();
    }
}
