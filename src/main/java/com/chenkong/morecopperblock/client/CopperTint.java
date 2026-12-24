package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.block.AlloyBlockEntity.Surface;
import com.chenkong.morecopperblock.block.AlloyComposition;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Multipliers for the shared grayscale relief maps. Wax never changes oxidation. */
final class CopperTint {
    private static final int[] STAGES = {0xffed8563, 0xffc79c82, 0xff86ba87, 0xff65c8a5};

    static int interpolate(double oxidation) {
        int lo = Math.min(2, (int) oxidation);
        double f = oxidation - lo;
        int rgb = 0xff000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int a = STAGES[lo] >> shift & 255;
            int b = STAGES[lo + 1] >> shift & 255;
            rgb |= (int) Math.round(a + (b - a) * f) << shift;
        }
        return rgb;
    }

    static int colorOf(@Nullable AlloyComposition data) {
        return data == null ? STAGES[0] : interpolate(data.averageOxidation());
    }

    static QuadCollection bake(QuadCollection base, Surface surface, BlockState state) {
        var lower = BakedColors.of(colorOf(surface.bottom()));
        var upper = surface.top() == surface.bottom() ? lower : BakedColors.of(colorOf(surface.top()));
        boolean split = state.getValueOrElse(SlabBlock.TYPE, SlabType.BOTTOM) == SlabType.DOUBLE
                && !lower.equals(upper);
        var result = new QuadCollection.Builder();
        for (var quad : base.getQuads(null)) add(result, quad, null, lower, upper, split);
        for (var side : Direction.values()) {
            for (var quad : base.getQuads(side)) add(result, quad, side, lower, upper, split);
        }
        return result.build();
    }

    private static void add(QuadCollection.Builder out, BakedQuad q, @Nullable Direction cull,
                            BakedColors lower, BakedColors upper, boolean split) {
        if (split && q.direction().getAxis().isHorizontal()) {
            emit(out, cull, half(q, false, lower));
            emit(out, cull, half(q, true, upper));
        } else {
            emit(out, cull, new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(),
                    q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(),
                    q.direction(), q.materialInfo(), q.bakedNormals(), q.direction() == Direction.UP ? upper : lower));
        }
    }

    static BakedQuad half(BakedQuad q, boolean upper, BakedColors color) {
        float offset = upper ? 0.5f : 0;
        return new BakedQuad(half(q.position0(), offset), half(q.position1(), offset),
                half(q.position2(), offset), half(q.position3(), offset),
                halfUV(q, 0, upper), halfUV(q, 1, upper), halfUV(q, 2, upper), halfUV(q, 3, upper),
                q.direction(), q.materialInfo(), q.bakedNormals(), color);
    }

    private static long halfUV(BakedQuad q, int vertex, boolean upper) {
        long uv = q.packedUV(vertex);
        float y = q.position(vertex).y();
        if ((y > 0.5f) == upper) return uv;

        // A vertex moved to the seam needs the midpoint of its vertical edge in atlas space.
        // Interpolate both coordinates so rotated or mirrored faces work too.
        int next = (vertex + 1) % 4;
        int other = q.position(next).y() != y ? next : (vertex + 3) % 4;
        long end = q.packedUV(other);
        return UVPair.pack((UVPair.unpackU(uv) + UVPair.unpackU(end)) * 0.5f,
                (UVPair.unpackV(uv) + UVPair.unpackV(end)) * 0.5f);
    }

    private static Vector3f half(Vector3fc v, float offset) {
        return new Vector3f(v.x(), v.y() * 0.5f + offset, v.z());
    }

    private static void emit(QuadCollection.Builder out, @Nullable Direction cull, BakedQuad q) {
        if (cull == null) out.addUnculledFace(q);
        else out.addCulledFace(cull, q);
    }
}
