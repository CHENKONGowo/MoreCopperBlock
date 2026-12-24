package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyBlockEntity;
import com.chenkong.morecopperblock.block.AlloyBlockEntity.Surface;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import com.chenkong.morecopperblock.block.AlloyName;
import com.google.common.cache.CacheBuilder;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

@EventBusSubscriber(modid = MoreCopperBlock.MODID, value = Dist.CLIENT)
public final class AlloyModels {
    private record ItemBase(QuadCollection quads, ModelRenderProperties properties) {}
    private record PartKey(SimpleModelWrapper source, Surface surface, BlockState state) {}

    private static final Map<AlloyName, StandaloneModelKey<ItemBase>> KEYS = new EnumMap<>(AlloyName.class);
    static {
        for (var shape : AlloyName.values()) KEYS.put(shape, new StandaloneModelKey<>(shape::name));
    }

    @SubscribeEvent
    static void registerBases(ModelEvent.RegisterStandalone event) {
        for (var entry : MoreCopperBlock.ALLOYS) {
            var item = (AlloyCopperBlockItem) entry.get().asItem();
            event.register(KEYS.get(item.format()), new SimpleUnbakedStandaloneModel<>(entry.getId().withPrefix("block/"),
                    (model, baker, name) -> {
                        var slots = model.getTopTextureSlots();
                        return new ItemBase(model.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY),
                                ModelRenderProperties.fromResolvedModel(baker, model, slots));
                    }));
        }
    }

    private static final Surface FRESH = new Surface(null, null);

    @SubscribeEvent
    static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult();
        // Resource reloads replace these caches together with the atlas and its UV coordinates.
        ConcurrentMap<PartKey, BlockStateModelPart> parts = CacheBuilder.newBuilder().maximumSize(128)
                .<PartKey, BlockStateModelPart>build().asMap();
        for (var entry : MoreCopperBlock.ALLOYS) {
            var block = entry.get();
            var shape = ((AlloyCopperBlockItem) block.asItem()).format();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                models.blockStateModels().computeIfPresent(state, (key, original) -> new WorldModel(original, parts));
            }
            ItemBase base = models.standaloneModels().get(KEYS.get(shape));
            if (base != null) {
                models.itemStackModels().computeIfPresent(entry.getId(), (id, original) -> itemModel(base, shape, block.defaultBlockState()));
            }
        }
    }

    private static ItemModel itemModel(ItemBase base, AlloyName shape, BlockState state) {
        ConcurrentMap<AlloyComposition, ItemModel> items = CacheBuilder.newBuilder().maximumSize(24)
                .<AlloyComposition, ItemModel>build().asMap();
        var fresh = new CuboidItemModelWrapper(List.of(), CopperTint.bake(base.quads(), FRESH, state),
                base.properties(), new Matrix4f());
        return (output, stack, resolver, context, level, owner, seed) -> {
            var composition = shape.composition(stack);
            ItemModel model = composition == null ? fresh : items.computeIfAbsent(composition,
                    data -> new CuboidItemModelWrapper(List.of(), CopperTint.bake(base.quads(), new Surface(data), state),
                            base.properties(), new Matrix4f()));
            model.update(output, stack, resolver, context, level, owner, seed);
        };
    }

    private static final class WorldModel extends DelegateBlockStateModel {
        private final ConcurrentMap<PartKey, BlockStateModelPart> parts;

        WorldModel(BlockStateModel original, ConcurrentMap<PartKey, BlockStateModelPart> parts) {
            super(original);
            this.parts = parts;
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                                 List<BlockStateModelPart> output) {
            int first = output.size();
            delegate.collectParts(level, pos, state, random, output);
            var data = level.getModelData(pos).get(AlloyBlockEntity.SURFACE);
            Surface surface = data == null ? FRESH : data;
            for (int i = first; i < output.size(); i++) {
                if (output.get(i) instanceof SimpleModelWrapper source) {
                    var key = new PartKey(source, surface, state);
                    output.set(i, parts.computeIfAbsent(key, k -> new SimpleModelWrapper(
                            CopperTint.bake(source.quads(), surface, state), source.useAmbientOcclusion(), source.particleMaterial())));
                }
            }
        }
    }
}
