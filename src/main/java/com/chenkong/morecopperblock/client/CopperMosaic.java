package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.block.AlloyBlockEntity.Surface;
import com.chenkong.morecopperblock.block.AlloyComposition;
import com.chenkong.morecopperblock.block.AlloyName;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/** Reuse the original sprite's UVs, bevels and relief, changing the patina per ingot. */
final class CopperMosaic {
    private static final int[] BLOCK_EDGES = {0, 5, 11, 16};
    private static final int[] CUT_EDGES = {0, 3, 5, 8, 11, 13, 16};
    private static final BakedColors WAX = BakedColors.of(0xffffedca);

    private final AlloyName shape;
    private final TextureAtlasSprite[] sprites;
    private final Direction facing;
    private final boolean doubled;

    CopperMosaic(AlloyName shape, TextureAtlasSprite[] sprites, BlockState state) {
        this.shape = shape;
        this.sprites = sprites;
        facing = state.getValueOrElse(StairBlock.FACING, Direction.EAST);
        doubled = state.getValueOrElse(SlabBlock.TYPE, SlabType.BOTTOM) == SlabType.DOUBLE;
    }

    QuadCollection bake(QuadCollection base, Surface surface) {
        var result = new QuadCollection.Builder();
        for (var quad : base.getQuads(null)) split(quad, null, surface, result);
        for (var side : Direction.values()) {
            for (var quad : base.getQuads(side)) split(quad, side, surface, result);
        }
        return result.build();
    }

    // Six stair ingredients wrap the six face directions, relative to the stair's facing.
    private int panel(Direction face) {
        if (shape == AlloyName.STAIRS) {
            if (face == Direction.UP) return 0;
            if (face == facing.getOpposite()) return 1;
            if (face == facing) return 2;
            if (face == facing.getCounterClockWise()) return 3;
            return face == Direction.DOWN ? 4 : 5;
        }
        if (shape == AlloyName.SLAB || shape == AlloyName.CHISELED) {
            return switch (face.getAxis()) {
                case Y -> 0;
                case Z -> 1;
                case X -> 2;
            };
        }
        return 0;
    }

    // A cut panel is a 2x2 array of 3x3 ingot grids, not a flat row-major 6x6.
    static int cutIndex(int x, int y) {
        return (y / 3 * 2 + x / 3) * 9 + y % 3 * 3 + x % 3;
    }

    private void split(BakedQuad quad, @Nullable Direction cull, Surface surface, QuadCollection.Builder output) {
        Direction face = quad.direction();
        boolean stacked = doubled || shape == AlloyName.CHISELED;
        int width = shape == AlloyName.BLOCK ? 3 : 6;
        int rows = stacked && face.getAxis().isHorizontal() ? width * 2 : width;
        int offset = panel(face) * 36;
        byte[] cells = new byte[width * rows];
        for (int y = 0; y < rows; y++) {
            boolean top = face == Direction.UP || (rows > width && y < width);
            AlloyComposition composition = top ? surface.top() : surface.bottom();
            if (composition == null) continue;
            int start = offset + (shape == AlloyName.CHISELED && !top ? 108 : 0);
            for (int x = 0; x < width; x++) {
                int slot = width == 3 ? y * 3 + x : start + cutIndex(x, y % width);
                cells[y * width + x] = (byte) composition.get(slot);
            }
        }

        // Merge equal neighbouring cells into rectangles. Uniform faces stay a single quad.
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < width; x++) {
                int type = cells[y * width + x];
                if (type < 0) continue;
                int right = x + 1, bottom = y + 1;
                while (right < width && cells[y * width + right] == type) right++;
                outer: while (bottom < rows) {
                    for (int u = x; u < right; u++) {
                        if (cells[bottom * width + u] != type) break outer;
                    }
                    bottom++;
                }
                for (int v = y; v < bottom; v++) Arrays.fill(cells, v * width + x, v * width + right, (byte) -1);
                BakedQuad tile = tile(quad, type, edge(x, width), edge(y, rows), edge(right, width), edge(bottom, rows));
                if (cull == null) output.addUnculledFace(tile);
                else output.addCulledFace(cull, tile);
            }
        }
    }

    private static float edge(int i, int count) {
        if (count == 3) return BLOCK_EDGES[i] / 16f;
        if (count == 6) return CUT_EDGES[i] / 16f;
        return (16 * (i / 6) + CUT_EDGES[i % 6]) / 32f;
    }

    private BakedQuad tile(BakedQuad q, int type, float left, float top, float right, float bottom) {
        if (type == 0 && left == 0 && top == 0 && right == 1 && bottom == 1) return q;
        var old = q.materialInfo();
        var src = old.sprite();
        var dst = sprites[type & 3];
        var info = new BakedQuad.MaterialInfo(dst, old.layer(), old.itemRenderType(), old.itemGlintRenderType(),
                old.itemGlintSpecialRenderType(), old.tintIndex(), old.shadeDirectionOverride(),
                old.lightEmission(), old.ambientOcclusion());

        // Opposite corners provide the UV bounds even on rotated and UV-locked stair faces.
        float u0 = UVPair.unpackU(q.packedUV0()), v0 = UVPair.unpackV(q.packedUV0());
        float du = UVPair.unpackU(q.packedUV2()) - u0, dv = UVPair.unpackV(q.packedUV2()) - v0;
        boolean swapped = Math.abs(UVPair.unpackV(q.packedUV1()) - v0) > Math.abs(UVPair.unpackU(q.packedUV1()) - u0);
        float x0 = du < 0 ? 1 - right : left, x1 = du < 0 ? 1 - left : right;
        float y0 = dv < 0 ? 1 - bottom : top, y1 = dv < 0 ? 1 - top : bottom;
        float a = (u0 - src.getU0()) / (src.getU1() - src.getU0());
        float b = (v0 - src.getV0()) / (src.getV1() - src.getV0());
        float w = du / (src.getU1() - src.getU0()), h = dv / (src.getV1() - src.getV0());
        float u = dst.getU(a + w * x0), v = dst.getV(b + h * y0);
        float r = dst.getU(a + w * x1), t = dst.getV(b + h * y1);
        long uv1 = UVPair.pack(r, v), uv3 = UVPair.pack(u, t);
        Vector3fc origin = q.position0();
        Vector3f dx = new Vector3f(swapped ? q.position3() : q.position1()).sub(origin);
        Vector3f dy = new Vector3f(swapped ? q.position1() : q.position3()).sub(origin);
        Vector3f p0 = new Vector3f(origin).fma(x0, dx).fma(y0, dy);
        Vector3f p1 = new Vector3f(origin).fma(x1, dx).fma(y0, dy);
        Vector3f p2 = new Vector3f(origin).fma(x1, dx).fma(y1, dy);
        Vector3f p3 = new Vector3f(origin).fma(x0, dx).fma(y1, dy);
        return new BakedQuad(p0, swapped ? p3 : p1, p2, swapped ? p1 : p3,
                UVPair.pack(u, v), swapped ? uv3 : uv1, UVPair.pack(r, t), swapped ? uv1 : uv3,
                q.direction(), info, q.bakedNormals(), (type & 4) != 0 ? WAX : q.bakedColors());
    }
}
