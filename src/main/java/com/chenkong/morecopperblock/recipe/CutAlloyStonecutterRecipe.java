package com.chenkong.morecopperblock.recipe;

import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;

public final class CutAlloyStonecutterRecipe extends StonecutterRecipe {
    private final boolean stairs;

    private CutAlloyStonecutterRecipe(CommonInfo info, Ingredient input, ItemStackTemplate result, boolean stairs) {
        super(info, input, result);
        this.stairs = stairs;
    }

    public static RecipeSerializer<StonecutterRecipe> serializer(boolean stairs) {
        Factory<StonecutterRecipe> factory = (info, input, result) ->
                new CutAlloyStonecutterRecipe(info, input, result, stairs);
        return new RecipeSerializer<>(simpleMapCodec(factory), simpleStreamCodec(factory));
    }

    @Override
    public RecipeSerializer<StonecutterRecipe> getSerializer() {
        return stairs ? ModRecipeSerializers.CUT_ALLOY_STAIRS_STONECUTTING.get()
                : ModRecipeSerializers.CUT_ALLOY_SLAB_STONECUTTING.get();
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        ItemStack result = super.assemble(input);
        AlloyComposition composition = input.item().get(AlloyCopperBlockItem.CUT_COMPOSITION.get());
        if (composition != null && composition.size() == 36) {
            // Match the component lengths used by the crafting table recipes.
            int copies = stairs ? 6 : 3;
            var expanded = new AlloyComposition.Builder(copies * composition.size());
            for (int i = 0; i < copies; i++) {
                expanded.append(composition);
            }
            result.set(stairs ? AlloyCopperBlockItem.STAIRS_COMPOSITION.get()
                    : AlloyCopperBlockItem.SLAB_COMPOSITION.get(), expanded.build());
        }
        return result;
    }
}
