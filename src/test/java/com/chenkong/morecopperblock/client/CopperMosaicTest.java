package com.chenkong.morecopperblock.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CopperMosaicTest {
    @Test
    void cutPanelsKeepCraftingOrderAndEachIngotsPosition() {
        int[][] expected = {
                { 0,  1,  2,  9, 10, 11},
                { 3,  4,  5, 12, 13, 14},
                { 6,  7,  8, 15, 16, 17},
                {18, 19, 20, 27, 28, 29},
                {21, 22, 23, 30, 31, 32},
                {24, 25, 26, 33, 34, 35}
        };
        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 6; x++) {
                assertEquals(expected[y][x], CopperMosaic.cutIndex(x, y));
            }
        }
    }
}
