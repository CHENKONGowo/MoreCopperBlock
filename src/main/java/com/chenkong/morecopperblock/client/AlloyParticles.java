package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.List;

@EventBusSubscriber(modid = MoreCopperBlock.MODID, value = Dist.CLIENT)
public final class AlloyParticles implements BlockTintSource, IClientBlockExtensions {
    private static final AlloyParticles INSTANCE = new AlloyParticles();

    @SubscribeEvent
    static void registerTints(RegisterColorHandlersEvent.BlockTintSources event) {
        Block[] blocks = MoreCopperBlock.ALLOYS.stream().map(entry -> entry.get()).toArray(Block[]::new);
        event.register(List.of(INSTANCE), blocks);
    }

    @SubscribeEvent
    static void registerSlabEffects(RegisterClientExtensionsEvent event) {
        event.registerBlock(INSTANCE, MoreCopperBlock.CUT_ALLOY_COPPER_SLAB.get());
    }

    @Override
    public int color(BlockState state) {
        // The normal model already has its tint baked into its vertices.
        return 0xffffffff;
    }

    @Override
    public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        var surface = level.getModelData(pos).get(AlloyBlockEntity.SURFACE);
        if (surface == null) return CopperTint.colorOf(null);
        boolean top = switch (state.getValueOrElse(SlabBlock.TYPE, SlabType.BOTTOM)) {
            case TOP -> true;
            case BOTTOM -> false;
            case DOUBLE -> Minecraft.getInstance().hitResult instanceof BlockHitResult hit
                    && hit.getBlockPos().equals(pos) && hit.getLocation().y - pos.getY() >= 0.5;
        };
        return CopperTint.colorOf(top ? surface.top() : surface.bottom());
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine particles) {
        if (state.getValue(SlabBlock.TYPE) != SlabType.DOUBLE) return false;
        // Vanilla passes only the block position to the tint source. Emit each half using its
        // own shape and state so that the two sets of fragments keep their original colors.
        level.addDestroyBlockEffect(pos, state.setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        level.addDestroyBlockEffect(pos, state.setValue(SlabBlock.TYPE, SlabType.TOP));
        return true;
    }
}
