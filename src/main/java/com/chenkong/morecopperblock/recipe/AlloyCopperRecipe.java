package com.chenkong.morecopperblock.recipe;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import com.chenkong.morecopperblock.item.ModItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopperCollection;

public class AlloyCopperRecipe extends CustomRecipe {

    public AlloyCopperRecipe() {
        super();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) return false;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                ItemStack stack = input.getItem(col, row);
                if (stack.isEmpty()) return false;
                if (!isCopperIngot(stack)) return false;
            }
        }
        return true;
    }

    /** Vanilla copper block for each ingot type. */
    private static Block getVanillaCopperBlock(int typeId) {
        WeatheringCopperCollection<Block> c = Blocks.COPPER_BLOCK;
        return switch (typeId) {
            case 0 -> c.weathering().unaffected();
            case 1 -> c.weathering().exposed();
            case 2 -> c.weathering().weathered();
            case 3 -> c.weathering().oxidized();
            case 4 -> c.waxed().unaffected();
            case 5 -> c.waxed().exposed();
            case 6 -> c.waxed().weathered();
            case 7 -> c.waxed().oxidized();
            default -> c.weathering().unaffected();
        };
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        var builder = new AlloyComposition.Builder(9);
        int firstType = -1;
        boolean allSame = true;

        for (int i = 0; i < 9; i++) {
            int row = i / 3;
            int col = i % 3;
            int type = getIngotTypeId(input.getItem(col, row));
            builder.add(type);
            if (i == 0) {
                firstType = type;
            } else if (type != firstType) {
                allSame = false;
            }
        }

        // All 9 ingots are the same type → craft the corresponding vanilla copper block
        if (allSame) {
            return new ItemStack(getVanillaCopperBlock(firstType));
        }

        AlloyComposition composition = builder.build();
        ItemStack result = new ItemStack(MoreCopperBlock.ALLOY_COPPER_BLOCK.get(), 1);
        result.set(AlloyCopperBlockItem.COMPOSITION.get(), composition);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipeSerializers.ALLOY_COPPER_RECIPE.get();
    }

    private boolean isCopperIngot(ItemStack stack) {
        return stack.is(Items.COPPER_INGOT)
                || stack.is(ModItems.EXPOSED_COPPER_INGOT.get())
                || stack.is(ModItems.WEATHERED_COPPER_INGOT.get())
                || stack.is(ModItems.OXIDIZED_COPPER_INGOT.get())
                || stack.is(ModItems.WAXED_COPPER_INGOT.get())
                || stack.is(ModItems.WAXED_EXPOSED_COPPER_INGOT.get())
                || stack.is(ModItems.WAXED_WEATHERED_COPPER_INGOT.get())
                || stack.is(ModItems.WAXED_OXIDIZED_COPPER_INGOT.get());
    }

    private int getIngotTypeId(ItemStack stack) {
        if (stack.is(Items.COPPER_INGOT)) return 0;
        if (stack.is(ModItems.EXPOSED_COPPER_INGOT.get())) return 1;
        if (stack.is(ModItems.WEATHERED_COPPER_INGOT.get())) return 2;
        if (stack.is(ModItems.OXIDIZED_COPPER_INGOT.get())) return 3;
        if (stack.is(ModItems.WAXED_COPPER_INGOT.get())) return 4;
        if (stack.is(ModItems.WAXED_EXPOSED_COPPER_INGOT.get())) return 5;
        if (stack.is(ModItems.WAXED_WEATHERED_COPPER_INGOT.get())) return 6;
        if (stack.is(ModItems.WAXED_OXIDIZED_COPPER_INGOT.get())) return 7;
        return 0;
    }
}
