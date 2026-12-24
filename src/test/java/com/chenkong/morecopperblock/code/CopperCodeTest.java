package com.chenkong.morecopperblock.code;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class CopperCodeTest {
    @Test
    void layoutAndSharedTestVector() {
        int[] cells = CopperCode.encode(i -> i % 8);
        assertEquals(256, cells.length);
        int index = 0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int cell = cells[y * 16 + x];
                if ((y < 3 && (x < 3 || x >= 13)) || (y >= 13 && x < 3)) {
                    assertEquals((x == 1 || x == 14) && (y == 1 || y == 14) ? 9 : 8, cell);
                } else if (y < 15) {
                    assertEquals(index++ % 8, cell);
                }
            }
        }
        assertEquals(CopperCode.SLOTS, index);
        assertArrayEquals(new int[]{1, 1, 1, 5, 6, 7, 2, 2, 2, 6, 5, 4}, Arrays.copyOfRange(cells, 243, 255));
        assertEquals(10, cells[255]);
    }

    @Test
    void everySlotAndStateAffectsParity() {
        int[] empty = CopperCode.encode(i -> 0);
        for (int i = 0; i < 216; i++) {
            final int slot = i;
            for (int j = 1; j <= 7; j++) {
                final int value = j;
                int[] changed = CopperCode.encode(k -> k == slot ? value : 0);
                for (int word = 0; word < 4; word++) {
                    int start = 243 + word * 3;
                    assertFalse(Arrays.equals(empty, start, start + 3, changed, start, start + 3));
                }
            }
        }
        assertThrows(IllegalArgumentException.class, () -> CopperCode.encode(i -> 8));
    }
}
