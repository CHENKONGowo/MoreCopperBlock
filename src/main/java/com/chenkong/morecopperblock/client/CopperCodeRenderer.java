package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.MoreCopperBlock;
import com.chenkong.morecopperblock.block.AlloyBlockEntity;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyName;
import com.chenkong.morecopperblock.code.CopperCode;
import com.chenkong.morecopperblock.item.ModItems;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.ConcurrentMap;

/** The overlay is local to the wearer. No world mutation or chunk rebuild when the selected face changes. */
@EventBusSubscriber(modid = MoreCopperBlock.MODID, value = Dist.CLIENT)
public final class CopperCodeRenderer implements BlockEntityRenderer<AlloyBlockEntity, CopperCodeRenderer.State> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath(MoreCopperBlock.MODID, "textures/copper_code.png");
    private static final int[] EMPTY = CopperCode.encode(i -> 0);
    private final ConcurrentMap<AlloyComposition, int[]> codes =
            CacheBuilder.newBuilder().maximumSize(256).<AlloyComposition, int[]>build().asMap();

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, MoreCopperBlock.ALLOY_BLOCK_ENTITY.getId(),
                () -> (BlockEntityRendererProvider<AlloyBlockEntity, State>) context -> new CopperCodeRenderer());
    }

    public static final class State extends BlockEntityRenderState {
        Direction face;
        int @Nullable [] cells;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(AlloyBlockEntity entity, Vec3 camera) {
        if (!entity.getBlockState().is(MoreCopperBlock.CHISELED_ALLOY_COPPER_BLOCK.get())) return false;
        var player = Minecraft.getInstance().player;
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.HOLOGRAPHIC_GLASSES.get())
                && BlockEntityRenderer.super.shouldRender(entity, camera);
    }

    @Override
    public void extractRenderState(AlloyBlockEntity entity, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay damage) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, camera, damage);
        var player = Minecraft.getInstance().player;
        Vec3 eye = player == null ? camera : player.getEyePosition(partialTick);
        state.face = Direction.getApproximateNearest(eye.subtract(Vec3.atCenterOf(state.blockPos)));
        var level = entity.getLevel();
        if (level == null || !Block.shouldRenderFace(level, state.blockPos, entity.getBlockState(),
                level.getBlockState(state.blockPos.relative(state.face)), state.face)) return;
        var composition = AlloyName.CHISELED.composition(entity.components());
        state.cells = composition == null ? EMPTY : codes.computeIfAbsent(composition, data -> CopperCode.encode(data::get));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var cells = state.cells;
        if (cells == null) return;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        switch (state.face) {
            case SOUTH -> {}
            case NORTH -> pose.rotateDegrees(Axis.YP, 180);
            case WEST -> pose.rotateDegrees(Axis.YP, -90);
            case EAST -> pose.rotateDegrees(Axis.YP, 90);
            case UP -> pose.rotateDegrees(Axis.XP, -90);
            case DOWN -> pose.rotateDegrees(Axis.XP, 90);
        }
        // Opaque, depth-tested, unlit color. Flat module interiors have no mip or atlas bleed.
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(WHITE, false),
                (transform, buffer) -> draw(transform, buffer, cells));
        pose.popPose();
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, int[] cells) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16;) {
                int symbol = cells[y * 16 + x];
                int end = x + 1;
                while (end < 16 && cells[y * 16 + end] == symbol) end++;
                int color = CopperCode.color(symbol);
                float left = x / 16f - 0.5f, right = end / 16f - 0.5f;
                float top = 0.5f - y / 16f, bottom = top - 1 / 16f;
                vertex(pose, buffer, left, top, color);
                vertex(pose, buffer, left, bottom, color);
                vertex(pose, buffer, right, bottom, color);
                vertex(pose, buffer, right, top, color);
                x = end;
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, int color) {
        out.addVertex(pose, x, y, 0.501f).setColor(color).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880).setNormal(pose, 0, 0, 1);
    }
}
