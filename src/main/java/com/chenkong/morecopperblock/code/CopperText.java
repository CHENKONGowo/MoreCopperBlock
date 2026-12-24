package com.chenkong.morecopperblock.code;

import com.chenkong.morecopperblock.block.AlloyComposition;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;

/** Text frame: ASCII "CC", one unsigned UTF-8 byte count, content and zero padding. */
public final class CopperText {
    private static final int FRAME_BYTES = CopperCode.SLOTS * 3 / 8;
    public static final int MAX_BYTES = FRAME_BYTES - 3;

    private CopperText() {}

    public static int byteLength(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    public static @Nullable AlloyComposition encode(String text) {
        if (text.isEmpty() || text.length() > MAX_BYTES) return null;
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES || !text.equals(new String(bytes, StandardCharsets.UTF_8))) return null;
        byte[] frame = new byte[FRAME_BYTES];
        frame[0] = 'C';
        frame[1] = 'C';
        frame[2] = (byte) bytes.length;
        System.arraycopy(bytes, 0, frame, 3, bytes.length);
        return AlloyComposition.fromPacked(frame);
    }
}
