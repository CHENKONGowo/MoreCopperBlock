package com.chenkong.morecopperblock;

import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.chenkong.morecopperblock.item.ModItems;
import com.chenkong.morecopperblock.block.AlloyBlock;
import com.chenkong.morecopperblock.block.AlloyBlockEntity;
import com.chenkong.morecopperblock.block.AlloyCopperBlockItem;
import com.chenkong.morecopperblock.block.AlloyName;
import com.chenkong.morecopperblock.encoder.EncoderBlock;
import com.chenkong.morecopperblock.encoder.EncoderMenu;
import com.chenkong.morecopperblock.encoder.EncoderTextPayload;
import com.chenkong.morecopperblock.recipe.ModRecipeSerializers;

@Mod(MoreCopperBlock.MODID)
public class MoreCopperBlock {
    public static final String MODID = "morecopperblock";
    public static final Logger LOGGER = LogUtils.getLogger();

    // ---- Blocks ----

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);

    private static BlockBehaviour.Properties copper(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F)
                .sound(BlockSoundSets.COPPER).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<Block> ALLOY_COPPER_BLOCK =
            BLOCKS.registerBlock("alloy_copper_block", AlloyBlock.Solid::new, MoreCopperBlock::copper);
    public static final DeferredBlock<Block> CUT_ALLOY_COPPER_BLOCK =
            BLOCKS.registerBlock("cut_alloy_copper_block", AlloyBlock.Solid::new, MoreCopperBlock::copper);
    public static final DeferredBlock<StairBlock> CUT_ALLOY_COPPER_STAIRS =
            BLOCKS.registerBlock("cut_alloy_copper_stairs",
                    props -> new AlloyBlock.Stairs(CUT_ALLOY_COPPER_BLOCK.get().defaultBlockState(), props), MoreCopperBlock::copper);
    public static final DeferredBlock<SlabBlock> CUT_ALLOY_COPPER_SLAB =
            BLOCKS.registerBlock("cut_alloy_copper_slab", AlloyBlock.Slab::new, MoreCopperBlock::copper);
    public static final DeferredBlock<Block> CHISELED_ALLOY_COPPER_BLOCK =
            BLOCKS.registerBlock("chiseled_alloy_copper_block", AlloyBlock.Solid::new, MoreCopperBlock::copper);

    public static final List<DeferredBlock<? extends Block>> ALLOYS = List.of(ALLOY_COPPER_BLOCK,
            CUT_ALLOY_COPPER_BLOCK, CUT_ALLOY_COPPER_STAIRS, CUT_ALLOY_COPPER_SLAB, CHISELED_ALLOY_COPPER_BLOCK);

    public static final DeferredBlock<EncoderBlock> ENCODER =
            BLOCKS.registerBlock("encoder", EncoderBlock::new, MoreCopperBlock::copper);

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<EncoderMenu>> ENCODER_MENU =
            MENUS.register("encoder", () -> new MenuType<>(EncoderMenu::new, FeatureFlags.VANILLA_SET));

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloyBlockEntity>> ALLOY_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("alloy_copper", () -> new BlockEntityType<>(AlloyBlockEntity::new,
                    ALLOYS.stream().map(entry -> entry.get()).toArray(Block[]::new)));

    // ---- Items ----

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    private static DeferredItem<BlockItem> registerAlloyItem(DeferredBlock<?> block, AlloyName format) {
        // Keep pre-1.1 worlds and inventories readable without registering duplicate variants.
        Identifier id = block.getId();
        for (String prefix : new String[]{"exposed_", "weathered_", "oxidized_"}) {
            BLOCKS.addAlias(id.withPrefix(prefix), id);
            ITEMS.addAlias(id.withPrefix(prefix), id);
        }
        return ITEMS.registerItem(id.getPath(),
                props -> new AlloyCopperBlockItem(block.get(), props, format),
                props -> props.useBlockDescriptionPrefix());
    }

    public static final DeferredItem<BlockItem> ALLOY_COPPER_BLOCK_ITEM =
            registerAlloyItem(ALLOY_COPPER_BLOCK, AlloyName.BLOCK);

    public static final DeferredItem<BlockItem> CUT_ALLOY_COPPER_BLOCK_ITEM =
            registerAlloyItem(CUT_ALLOY_COPPER_BLOCK, AlloyName.CUT);

    // ---- Cut alloy stairs items ----

    public static final DeferredItem<BlockItem> CUT_ALLOY_COPPER_STAIRS_ITEM =
            registerAlloyItem(CUT_ALLOY_COPPER_STAIRS, AlloyName.STAIRS);

    // ---- Cut alloy slab items ----

    public static final DeferredItem<BlockItem> CUT_ALLOY_COPPER_SLAB_ITEM =
            registerAlloyItem(CUT_ALLOY_COPPER_SLAB, AlloyName.SLAB);

    // ---- Chiseled alloy block items ----

    public static final DeferredItem<BlockItem> CHISELED_ALLOY_COPPER_BLOCK_ITEM =
            registerAlloyItem(CHISELED_ALLOY_COPPER_BLOCK, AlloyName.CHISELED);

    public static final DeferredItem<BlockItem> ENCODER_ITEM = ITEMS.registerSimpleBlockItem(ENCODER);

    // ---- Creative Tab ----

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COPPER_TAB =
            CREATIVE_MODE_TABS.register("copper_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.morecopperblock"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.EXPOSED_COPPER_INGOT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.EXPOSED_COPPER_INGOT.get());
                        output.accept(ModItems.WEATHERED_COPPER_INGOT.get());
                        output.accept(ModItems.OXIDIZED_COPPER_INGOT.get());
                        output.accept(ModItems.WAXED_COPPER_INGOT.get());
                        output.accept(ModItems.WAXED_EXPOSED_COPPER_INGOT.get());
                        output.accept(ModItems.WAXED_WEATHERED_COPPER_INGOT.get());
                        output.accept(ModItems.WAXED_OXIDIZED_COPPER_INGOT.get());
                        output.accept(ALLOY_COPPER_BLOCK_ITEM.get());
                        output.accept(CUT_ALLOY_COPPER_BLOCK_ITEM.get());
                        output.accept(CUT_ALLOY_COPPER_STAIRS_ITEM.get());
                        output.accept(CUT_ALLOY_COPPER_SLAB_ITEM.get());
                        output.accept(CHISELED_ALLOY_COPPER_BLOCK_ITEM.get());
                        output.accept(ModItems.HOLOGRAPHIC_GLASSES.get());
                        output.accept(ENCODER_ITEM.get());
                    }).build());

    // ---- Init ----

    public MoreCopperBlock(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(EncoderTextPayload::register);
        ITEMS.register(modEventBus);
        AlloyCopperBlockItem.DATA_COMPONENTS.register(modEventBus);
        ModItems.register(ITEMS);
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        // Keep the existing config file when upgrading from 26.2.
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC, MODID + "-common.toml");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");
        if (Config.LOG_DIRT_BLOCK.getAsBoolean())
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());
        Config.ITEM_STRINGS.get().forEach(item -> LOGGER.info("ITEM >> {}", item));
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
