package com.chenkong.morecopperblock.code;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CopperTextTest {
    @Test
    void acceptsCompleteMessagesOnly() {
        assertNull(CopperText.encode(""));
        assertNotNull(CopperText.encode("x".repeat(78)));
        assertNull(CopperText.encode("x".repeat(79)));
        assertNotNull(CopperText.encode("铜".repeat(26)));
        assertNull(CopperText.encode("铜".repeat(27)));
        assertNotNull(CopperText.encode("🌍".repeat(19) + "AB"));
        assertNull(CopperText.encode("🌍".repeat(19) + "铜"));
        assertNull(CopperText.encode("\ud83c"));
    }

    @Test
    void matchesScannerVectorAndPadsWithZeros() {
        var data = CopperText.encode("你好，世界！\nCopperCode 2.1");
        assertNotNull(data);
        String prefix = "206414417113664071322675737362147113422671712614737362010244155734070145344415573106244014427061";
        assertEquals(216, data.size());
        for (int i = 0; i < data.size(); i++) {
            assertEquals(i < prefix.length() ? prefix.charAt(i) - '0' : 0, data.get(i), "slot " + i);
        }
    }
}
