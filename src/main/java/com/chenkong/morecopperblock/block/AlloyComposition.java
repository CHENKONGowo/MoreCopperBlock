package com.chenkong.morecopperblock.block;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.StreamCodec;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/** Immutable, ordered ingots. Bit 2 is wax, bits 1..0 are oxidation. */
public final class AlloyComposition {
    private final int size;
    private final byte[] data;
    private final int hash;

    // Only accept owned storage. Unused low bits in the last byte must be zero.
    private AlloyComposition(int size, byte[] data) {
        this.size = size;
        this.data = data;
        this.hash = 31 * size + Arrays.hashCode(data);
    }

    /** Import whole bytes in the same MSB-first order as disk and network data. */
    public static AlloyComposition fromPacked(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > 81 || bytes.length % 3 != 0) {
            throw new IllegalArgumentException("Expected complete groups of eight copper slots");
        }
        return new AlloyComposition(bytes.length / 3 * 8, bytes.clone());
    }

    private static int byteCount(int size) {
        if (size < 1 || size > 216) throw new IllegalArgumentException("Invalid slot count: " + size);
        return (size * 3 + 7) / 8;
    }

    private static boolean validPadding(int size, byte[] data) {
        int unused = data.length * 8 - size * 3;
        return (data[data.length - 1] & ((1 << unused) - 1)) == 0;
    }

    public int size() {
        return size;
    }

    public int get(int index) {
        Objects.checkIndex(index, size);
        int bit = 3 * index;
        int pos = bit >>> 3;
        // Read MSB first through a two-byte window. Only offsets 6 and 7 cross a byte.
        int shift = 13 - (bit & 7);
        int window = data[pos] << 8;
        if (shift < 8) window |= data[pos + 1] & 0xff;
        return (window >>> shift) & 7;
    }

    public int getOxidation(int index) {
        return get(index) & 3;
    }

    public boolean isWaxed(int index) {
        return (get(index) & 4) != 0;
    }

    public double averageOxidation() {
        int sum = 0;
        for (int i = 0; i < size; i++) sum += getOxidation(i);
        return (double) sum / size;
    }

    public AlloyComposition slice(int start, int length) {
        Objects.checkFromIndexSize(start, length, size);
        Builder result = new Builder(length);
        for (int i = 0; i < length; i++) result.add(get(start + i));
        return result.build();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof AlloyComposition other
                && size == other.size && Arrays.equals(data, other.data));
    }

    @Override
    public int hashCode() {
        return hash;
    }

    /** Append slots directly into their final storage, without padding between ingredients. */
    public static final class Builder {
        private final int size;
        private final byte[] data;
        private int written;

        public Builder(int size) {
            this.size = size;
            this.data = new byte[byteCount(size)];
        }

        public void add(int type) {
            if (type < 0 || type > 7) throw new IllegalArgumentException("Invalid copper type: " + type);
            if (written == size) throw new IllegalStateException("Composition is full");
            int bit = 3 * written++;
            int pos = bit >>> 3;
            int shift = 13 - (bit & 7);
            int window = type << shift;
            data[pos] |= (byte) (window >>> 8);
            if (shift < 8) data[pos + 1] |= (byte) window;
        }

        public void fill(int type, int count) {
            Objects.checkFromIndexSize(written, count, size);
            for (int i = 0; i < count; i++) add(type);
        }

        public void append(AlloyComposition part) {
            Objects.checkFromIndexSize(written, part.size, size);
            for (int i = 0; i < part.size; i++) add(part.get(i));
        }

        public AlloyComposition build() {
            if (written != size) throw new IllegalStateException("Incomplete composition: " + written + "/" + size);
            // A full builder cannot write again, so no defensive copy is needed.
            return new AlloyComposition(size, data);
        }
    }

    public static Codec<AlloyComposition> codec(int slots) {
        int bytes = byteCount(slots);
        Codec<AlloyComposition> packed = Codec.BYTE_BUFFER.flatXmap(buffer -> {
            if (buffer.remaining() != bytes) return DataResult.error(() -> "Expected " + bytes + " packed bytes");
            byte[] data = new byte[bytes];
            buffer.duplicate().get(data);
            if (!validPadding(slots, data)) return DataResult.error(() -> "Nonzero composition padding");
            return DataResult.success(new AlloyComposition(slots, data));
        }, value -> value.size == slots
                ? DataResult.success(ByteBuffer.wrap(value.data).asReadOnlyBuffer())
                : DataResult.error(() -> "Expected " + slots + " copper slots"));

        // Before 1.0.2 the same component IDs held lists of integer type IDs.
        Decoder<AlloyComposition> legacy = Codec.intRange(0, 7).listOf(slots, slots).map(types -> {
            Builder builder = new Builder(slots);
            types.forEach(builder::add);
            return builder.build();
        });
        return Codec.of(packed, new Decoder<>() {
            @Override
            public <T> DataResult<Pair<AlloyComposition, T>> decode(DynamicOps<T> ops, T input) {
                // NbtOps also coerces numeric lists to bytes. Never reinterpret a damaged list as packed data.
                if (input instanceof ByteArrayTag) return packed.decode(ops, input);
                if (input instanceof Tag) return legacy.decode(ops, input);
                // Formats such as JSON represent both encodings as arrays of numbers.
                var result = packed.decode(ops, input);
                return result.isSuccess() ? result : legacy.decode(ops, input);
            }
        });
    }

    public static StreamCodec<ByteBuf, AlloyComposition> streamCodec(int slots) {
        int bytes = byteCount(slots);
        return new StreamCodec<>() {
            @Override
            public void encode(ByteBuf buf, AlloyComposition value) {
                if (value.size != slots) throw new EncoderException("Expected " + slots + " copper slots");
                buf.writeBytes(value.data);
            }

            @Override
            public AlloyComposition decode(ByteBuf buf) {
                if (buf.readableBytes() < bytes) throw new DecoderException("Truncated copper composition");
                byte[] data = new byte[bytes];
                buf.readBytes(data);
                if (!validPadding(slots, data)) throw new DecoderException("Nonzero composition padding");
                return new AlloyComposition(slots, data);
            }
        };
    }
}
