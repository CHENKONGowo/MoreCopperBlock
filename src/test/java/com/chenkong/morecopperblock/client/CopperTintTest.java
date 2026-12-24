package com.chenkong.morecopperblock.client;

import com.chenkong.morecopperblock.block.AlloyComposition;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CopperTintTest {
    @Test
    void doubleSlabSidesShareOneTextureAcrossTheSeam() {
        // Nonzero atlas offsets make accidental use of the entire atlas visible.
        var face = new BakedQuad(new Vector3f(0, 1, 1), new Vector3f(0, 0, 1),
                new Vector3f(1, 0, 1), new Vector3f(1, 1, 1),
                UVPair.pack(.25f, .5f), UVPair.pack(.25f, .75f),
                UVPair.pack(.375f, .75f), UVPair.pack(.375f, .5f), Direction.SOUTH, null);
        var lower = CopperTint.half(face, false, BakedColors.of(0xff65c8a5));
        var upper = CopperTint.half(face, true, BakedColors.of(0xffed8563));
        assertEquals(face.packedUV0(), upper.packedUV0());
        assertEquals(face.packedUV2(), lower.packedUV2());
        assertEquals(UVPair.pack(.25f, .625f), lower.packedUV0());
        assertEquals(UVPair.pack(.375f, .625f), lower.packedUV3());
        assertEquals(lower.packedUV0(), upper.packedUV1());
        assertEquals(lower.packedUV3(), upper.packedUV2());
        assertEquals(.5f, lower.position0().y());
        assertEquals(.5f, upper.position1().y());
    }

    @Test
    void averageIsContinuousAndWaxIndependent() {
        var builder = new AlloyComposition.Builder(216);
        builder.fill(4, 108);
        builder.fill(3, 108);
        var alloy = builder.build();
        assertEquals(1.5, alloy.averageOxidation());
        assertEquals(0xffed8563, CopperTint.colorOf(null));
        assertEquals(0xffed8563, CopperTint.colorOf(alloy.slice(0, 108)));
        assertEquals(0xffa7ab85, CopperTint.colorOf(alloy));
        assertEquals(0xff65c8a5, CopperTint.colorOf(alloy.slice(108, 108)));
    }
}
