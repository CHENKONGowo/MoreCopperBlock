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

public class CutAlloyStairsRecipe extends CustomRecipe {

    public CutAlloyStairsRecipe() {
        super();
    }

    /**
     * Stair pattern in a 3×3 crafting grid, or its horizontal mirror:
     *   X  -  -
     *   X  X  -
     *   X  X  X
     * Accepts both alloy cut copper blocks and vanilla cut copper blocks.
     * If all 6 are the same vanilla block, defers to the vanilla recipe.
     * Outputs 4 alloy stairs.
     */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) return false;

        boolean mirrored = input.getItem(0, 0).isEmpty();
        boolean hasAlloy = false;
        Block firstVanilla = null;
        boolean allSameVanilla = true;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                ItemStack stack = input.getItem(mirrored ? 2 - col : col, row);
                if (col <= row) {
                    if (stack.isEmpty()) return false;
                    if (!CopperIngredient.CUT.matches(stack)) return false;
                    Block block = ((BlockItem) stack.getItem()).getBlock();
                    if (CopperIngredient.CUT.isAlloy(block)) {
                        hasAlloy = true;
                    } else {
                        if (firstVanilla == null) firstVanilla = block;
                        else if (block != firstVanilla) allSameVanilla = false;
                    }
                } else {
                    if (!stack.isEmpty()) return false;
                }
            }
        }

        // If all 6 are the same vanilla block, let the vanilla recipe handle it
        if (!hasAlloy && allSameVanilla) return false;

        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        // Canonical order keeps a reflected recipe stackable with the original.
        boolean mirrored = input.getItem(0, 0).isEmpty();
        var builder = new AlloyComposition.Builder(216);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col <= row; col++) {
                CopperIngredient.CUT.appendTo(builder, input.getItem(mirrored ? 2 - col : col, row));
            }
        }
        AlloyComposition composition = builder.build();
        ItemStack result = new ItemStack(MoreCopperBlock.CUT_ALLOY_COPPER_STAIRS.get(), 4);
        result.set(AlloyCopperBlockItem.STAIRS_COMPOSITION.get(), composition);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipeSerializers.CUT_ALLOY_STAIRS_RECIPE.get();
    }
}
