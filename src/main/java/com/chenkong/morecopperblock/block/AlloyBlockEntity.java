package com.chenkong.morecopperblock.block;

import com.chenkong.morecopperblock.MoreCopperBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class AlloyBlockEntity extends BlockEntity {
    public record Surface(@Nullable AlloyComposition bottom, @Nullable AlloyComposition top) {
        public Surface(AlloyComposition composition) {
            this(composition, composition);
        }
    }

    public static final ModelProperty<Surface> SURFACE = new ModelProperty<>();
    private boolean firstOnTop;
    private DataComponentMap firstSlab = DataComponentMap.EMPTY;

    public AlloyBlockEntity(BlockPos pos, BlockState state) {
        super(MoreCopperBlock.ALLOY_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        if (isDouble(state) && !isDouble(getBlockState())) {
            firstOnTop = getBlockState().getValue(SlabBlock.TYPE) == SlabType.TOP;
        }
        super.setBlockState(state);
    }

    private static boolean isDouble(BlockState state) {
        return state.getValueOrElse(SlabBlock.TYPE, SlabType.BOTTOM) == SlabType.DOUBLE;
    }

    @Override
    public ModelData getModelData() {
        AlloyCopperBlockItem item = (AlloyCopperBlockItem) getBlockState().getBlock().asItem();
        AlloyComposition current = item.format().composition(components());
        if (!isDouble(getBlockState())) {
            return current == null ? ModelData.EMPTY : ModelData.of(SURFACE, new Surface(current));
        }
        AlloyComposition first = AlloyName.SLAB.composition(firstSlab);
        if (current == null && first == null) return ModelData.EMPTY;
        return ModelData.of(SURFACE, firstOnTop ? new Surface(current, first) : new Surface(first, current));
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        loadWithComponents(input);
        refreshModel();
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        handleUpdateTag(input);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level == null) return;
        if (level.isClientSide()) refreshModel();
        else level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    private void refreshModel() {
        requestModelDataUpdate();
        if (level != null && level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter incoming) {
        super.applyImplicitComponents(incoming);
        // BlockItem updates the state to DOUBLE before replacing this entity's components.
        // Save the previous slab here. Vanilla persists the incoming stack's components.
        if (isDouble(getBlockState())) {
            firstSlab = components().filter(type -> type == AlloyCopperBlockItem.SLAB_COMPOSITION.get()
                    || type == DataComponents.CUSTOM_NAME);
        }
    }

    DataComponentMap firstSlab() {
        return firstSlab;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (firstOnTop) output.putBoolean("first_on_top", true);
        if (!firstSlab.isEmpty()) output.store("first_slab", DataComponentMap.CODEC, firstSlab);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        firstOnTop = input.getBooleanOr("first_on_top", false);
        firstSlab = input.read("first_slab", DataComponentMap.CODEC).orElse(DataComponentMap.EMPTY);
    }
}
