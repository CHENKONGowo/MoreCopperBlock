package com.chenkong.morecopperblock.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Collections;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class AlloyCompositionTest {
    @Test
    void packsMostSignificantBitsFirst() {
        var builder = new AlloyComposition.Builder(9);
        for (int i = 0; i < 9; i++) builder.add(i % 8);
        var value = builder.build();
        var saved = AlloyComposition.codec(9).encodeStart(NbtOps.INSTANCE, value).getOrThrow();
        assertArrayEquals(new byte[]{0x05, 0x39, 0x77, 0}, ((ByteArrayTag) saved).getAsByteArray());
        assertThrows(IllegalStateException.class, () -> builder.add(0));
        assertThrows(IndexOutOfBoundsException.class, () -> value.get(9));
        assertThrows(IndexOutOfBoundsException.class, () -> value.get(-1));
    }

    @ParameterizedTest
    @CsvSource({"9,4", "36,14", "108,41", "216,81"})
    void migratesLegacyAndRoundTripsEverySlot(int slots, int bytes) {
        var codec = AlloyComposition.codec(slots);
        var network = AlloyComposition.streamCodec(slots);
        var legacy = Codec.INT.listOf(0, slots);
        var random = new Random(651 + slots);
        var buf = Unpooled.buffer();
        try {
            for (int run = 0; run < 64; run++) {
                var types = random.ints(slots, 0, 8).boxed().toList();
                var oldTag = legacy.encodeStart(NbtOps.INSTANCE, types).getOrThrow();
                var value = codec.parse(NbtOps.INSTANCE, oldTag).getOrThrow();
                var packed = assertInstanceOf(ByteArrayTag.class, codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow());
                assertEquals(bytes, packed.size());
                assertEquals(value, codec.parse(NbtOps.INSTANCE, packed).getOrThrow());
                assertEquals(value, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow()).getOrThrow());
                assertEquals(value, codec.parse(JsonOps.INSTANCE, legacy.encodeStart(JsonOps.INSTANCE, types).getOrThrow()).getOrThrow());

                network.encode(buf.clear(), value);
                assertEquals(bytes, buf.readableBytes());
                buf.writeByte(42);
                var decoded = network.decode(buf);
                assertEquals(42, buf.readByte());
                assertEquals(value, decoded);
                assertEquals(value.hashCode(), decoded.hashCode());
                for (int i = 0; i < slots; i++) {
                    int type = types.get(i);
                    assertEquals(type, decoded.get(i));
                    assertEquals(type % 4, decoded.getOxidation(i));
                    assertEquals(type >= 4, decoded.isWaxed(i));
                }
                int split = slots / 2;
                var joined = new AlloyComposition.Builder(slots);
                joined.append(value.slice(0, split));
                joined.append(value.slice(split, slots - split));
                assertEquals(value, joined.build());
            }
        } finally {
            buf.release();
        }
    }

    @Test
    void distinguishesSlotOrderAndRejectsInvalidInput() {
        var builder = new AlloyComposition.Builder(9);
        assertThrows(IllegalArgumentException.class, () -> builder.add(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.add(8));
        assertThrows(IllegalStateException.class, builder::build);
        builder.fill(3, 8);
        builder.add(7);
        var reversed = new AlloyComposition.Builder(9);
        reversed.add(7);
        reversed.fill(3, 8);
        assertNotEquals(builder.build(), reversed.build());
        assertEquals(3.0, builder.build().averageOxidation());

        var codec = AlloyComposition.codec(9);
        var ops = NbtOps.INSTANCE;
        for (int length : new int[]{0, 4, 8, 10}) {
            var bad = Codec.INT.listOf().encodeStart(ops, Collections.nCopies(length, 0)).getOrThrow();
            assertFalse(codec.parse(ops, bad).isSuccess());
        }
        for (int type : new int[]{-1, 8, 256}) {
            var bad = Codec.INT.listOf().encodeStart(ops, Collections.nCopies(9, type)).getOrThrow();
            assertFalse(codec.parse(ops, bad).isSuccess());
        }
        assertFalse(codec.parse(ops, new ByteArrayTag(new byte[3])).isSuccess());
        assertFalse(codec.parse(ops, new ByteArrayTag(new byte[9])).isSuccess());
        assertFalse(codec.parse(ops, new ByteArrayTag(new byte[]{0, 0, 0, 1})).isSuccess());
        assertFalse(AlloyComposition.codec(36).encodeStart(ops, builder.build()).isSuccess());
        var buf = Unpooled.buffer();
        try {
            var network = AlloyComposition.streamCodec(9);
            assertThrows(DecoderException.class, () -> network.decode(buf.writeZero(3)));
            assertThrows(DecoderException.class, () -> network.decode(buf.clear().writeInt(1)));
            assertThrows(EncoderException.class, () -> AlloyComposition.streamCodec(36).encode(buf, builder.build()));
        } finally {
            buf.release();
        }
    }
}
