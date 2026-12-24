package com.chenkong.morecopperblock.block;

import com.chenkong.morecopperblock.MoreCopperBlock;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AlloyCopperBlockItem extends BlockItem {
    private final AlloyName format;

    public AlloyCopperBlockItem(Block block, Properties properties, AlloyName format) {
        super(block, properties);
        this.format = format;
    }

    public AlloyName format() {
        return format;
    }

    @Override
    public Component getName(ItemStack stack) {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            Component name = format.nameFor(stack);
            if (name != null) return name;
        }
        return super.getName(stack);
    }

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MoreCopperBlock.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> COMPOSITION =
            register("alloy_composition", 9);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> CUT_COMPOSITION =
            register("cut_alloy_composition", 36);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> STAIRS_COMPOSITION =
            register("stairs_alloy_composition", 216);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> SLAB_COMPOSITION =
            register("slab_alloy_composition", 108);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> CHISELED_COMPOSITION =
            register("chiseled_alloy_composition", 216);

    private static DeferredHolder<DataComponentType<?>, DataComponentType<AlloyComposition>> register(String id, int slots) {
        return DATA_COMPONENTS.register(id, () -> DataComponentType.<AlloyComposition>builder()
                .persistent(AlloyComposition.codec(slots))
                .networkSynchronized(AlloyComposition.streamCodec(slots))
                .build());
    }
}
