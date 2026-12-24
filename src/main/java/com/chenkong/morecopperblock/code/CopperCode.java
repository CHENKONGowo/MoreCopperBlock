package com.chenkong.morecopperblock.code;

import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/** CopperCode v1. Coordinates and slots are zero-based, in reading order. */
public final class CopperCode {
    public static final int SIDE = 16;
    public static final int SLOTS = 216;
    private static final int PARITY = 15 * SIDE + 3;
    private static final int LIGHT = 8;
    private static final int DARK = 9;
    private static final int ANCHOR = 10;
    private static final int[] COLORS = {
            0xffb65332, 0xff916348, 0xff628343, 0xff227d71,
            0xffffa36a, 0xffdbbd88, 0xff9bd17e, 0xff55d5bf,
            0xffe7eaf3, 0xff25273b, 0xff9985bc
    };
    private static final int[] TEMPLATE = template();
    private static final int[] GENERATOR = generator();

    private CopperCode() {}

    public static int color(int symbol) {
        return COLORS[symbol];
    }

    private static int[] template() {
        int[] cells = new int[SIDE * SIDE];
        Arrays.fill(cells, -1);
        for (int origin : new int[]{0, 13, 13 * SIDE}) {
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    cells[origin + y * SIDE + x] = x == 1 && y == 1 ? DARK : LIGHT;
                }
            }
        }
        cells[255] = ANCHOR;
        return cells;
    }

    /** The input includes all three bits, even when the wax bit is visually subtle in normal play. */
    public static int[] encode(IntUnaryOperator slot) {
        int[] cells = TEMPLATE.clone();
        int[] words = new int[76];
        int n = 0;
        for (int i = 0; i < PARITY; i++) {
            if (cells[i] != -1) continue;
            int value = slot.applyAsInt(n);
            if ((value & ~7) != 0) throw new IllegalArgumentException("Expected an octal digit");
            cells[i] = value;
            words[n / 3] = words[n / 3] << 3 | value;
            n++;
        }
        // Systematic shortened RS(76,72). Polynomial division, high coefficients first.
        for (int i = 0; i < 72; i++) {
            int lead = words[i];
            for (int j = 1; j <= 4; j++) words[i + j] ^= multiply(lead, GENERATOR[j]);
        }
        for (int i = 0; i < 12; i++) {
            cells[PARITY + i] = words[72 + i / 3] >> (6 - i % 3 * 3) & 7;
        }
        return cells;
    }

    // GF(512), primitive polynomial x^9 + x^4 + 1. Roots alpha^0 through alpha^3.
    private static int[] generator() {
        int[] coefficients = {1, 0, 0, 0, 0};
        for (int i = 0; i < 4; i++) {
            for (int j = i + 1; j > 0; j--) coefficients[j] ^= multiply(coefficients[j - 1], 1 << i);
        }
        return coefficients;
    }

    private static int multiply(int a, int b) {
        int p = 0;
        while (b != 0) {
            if ((b & 1) != 0) p ^= a;
            b >>= 1;
            a <<= 1;
            if ((a & 512) != 0) a ^= 0x211;
        }
        return p;
    }
}
