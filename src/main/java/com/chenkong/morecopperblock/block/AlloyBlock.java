package com.chenkong.morecopperblock.block;

import com.chenkong.morecopperblock.MoreCopperBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/** All alloy shapes use the same non-ticking component storage. */
public interface AlloyBlock extends EntityBlock {
    @Override
    default AlloyBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlloyBlockEntity(pos, state);
    }

    final class Solid extends Block implements AlloyBlock {
        public Solid(Properties properties) {
            super(properties);
        }
    }

    final class Stairs extends StairBlock implements AlloyBlock {
        public Stairs(BlockState base, Properties properties) {
            super(base, properties);
        }
    }

    final class Slab extends SlabBlock implements AlloyBlock {
        private static final Identifier FIRST_SLAB = Identifier.fromNamespaceAndPath(MoreCopperBlock.MODID, "first_slab");

        public Slab(Properties properties) {
            super(properties);
        }

        @Override
        protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
            if (state.getValue(TYPE) == SlabType.DOUBLE) {
                var entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
                params.withDynamicDrop(FIRST_SLAB, output -> {
                    ItemStack first = new ItemStack(this);
                    if (entity instanceof AlloyBlockEntity alloy) first.applyComponents(alloy.firstSlab());
                    output.accept(first);
                });
            }
            return super.getDrops(state, params);
        }
    }
}
