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
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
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
        for (var entry : MoreCopperBlock.BLOCKS.getEntries()) {
            var item = (AlloyCopperBlockItem) entry.get().asItem();
            event.register(KEYS.get(item.format()), new SimpleUnbakedStandaloneModel<>(entry.getId().withPrefix("block/"),
                    (model, baker, name) -> {
                        var slots = model.getTopTextureSlots();
                        return new ItemBase(model.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY),
                                ModelRenderProperties.fromResolvedModel(baker, model, slots));
                    }));
        }
    }

    private static TextureAtlasSprite[] palette(ModelEvent.ModifyBakingResult event, AlloyName shape) {
        String texture = switch (shape) {
            case BLOCK -> "alloy_copper";
            case CHISELED -> "chiseled_alloy_copper";
            default -> "cut_alloy_copper";
        };
        String[] prefixes = {"", "exposed_", "weathered_", "oxidized_"};
        var atlas = event.getBlockAtlasPreparations();
        var sprites = new TextureAtlasSprite[4];
        for (int i = 0; i < sprites.length; i++) {
            String path = "block/" + prefixes[i] + texture + (i == 0 && shape == AlloyName.BLOCK ? "_block" : "");
            var id = Identifier.fromNamespaceAndPath(MoreCopperBlock.MODID, path);
            sprites[i] = atlas.regions().getOrDefault(id, atlas.missing());
        }
        return sprites;
    }

    @SubscribeEvent
    static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getBakingResult();
        // Resource reloads replace these caches together with the atlas and its UV coordinates.
        ConcurrentMap<PartKey, BlockStateModelPart> parts = CacheBuilder.newBuilder().maximumSize(128)
                .<PartKey, BlockStateModelPart>build().asMap();
        for (var entry : MoreCopperBlock.BLOCKS.getEntries()) {
            var block = entry.get();
            var shape = ((AlloyCopperBlockItem) block.asItem()).format();
            var sprites = palette(event, shape);
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var mosaic = new CopperMosaic(shape, sprites, state);
                models.blockStateModels().computeIfPresent(state, (key, original) -> new WorldModel(original, mosaic, parts));
            }
            ItemBase base = models.standaloneModels().get(KEYS.get(shape));
            if (base != null) {
                var mosaic = new CopperMosaic(shape, sprites, block.defaultBlockState());
                models.itemStackModels().computeIfPresent(entry.getId(), (id, original) -> itemModel(original, base, shape, mosaic));
            }
        }
    }

    private static ItemModel itemModel(ItemModel original, ItemBase base, AlloyName shape, CopperMosaic mosaic) {
        ConcurrentMap<AlloyComposition, ItemModel> items = CacheBuilder.newBuilder().maximumSize(24)
                .<AlloyComposition, ItemModel>build().asMap();
        return (output, stack, resolver, context, level, owner, seed) -> {
            var composition = shape.composition(stack);
            ItemModel model = composition == null ? original : items.computeIfAbsent(composition,
                    data -> new CuboidItemModelWrapper(List.of(), mosaic.bake(base.quads(), new Surface(data)),
                            base.properties(), new Matrix4f()));
            model.update(output, stack, resolver, context, level, owner, seed);
        };
    }

    private static final class WorldModel extends DelegateBlockStateModel {
        private final CopperMosaic mosaic;
        private final ConcurrentMap<PartKey, BlockStateModelPart> parts;

        WorldModel(BlockStateModel original, CopperMosaic mosaic, ConcurrentMap<PartKey, BlockStateModelPart> parts) {
            super(original);
            this.mosaic = mosaic;
            this.parts = parts;
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                                 List<BlockStateModelPart> output) {
            int first = output.size();
            delegate.collectParts(level, pos, state, random, output);
            Surface surface = level.getModelData(pos).get(AlloyBlockEntity.SURFACE);
            if (surface == null) return;
            for (int i = first; i < output.size(); i++) {
                if (output.get(i) instanceof SimpleModelWrapper source) {
                    var key = new PartKey(source, surface, state);
                    output.set(i, parts.computeIfAbsent(key, k -> new SimpleModelWrapper(
                            mosaic.bake(source.quads(), surface), source.useAmbientOcclusion(), source.particleMaterial())));
                }
            }
        }
    }
}
