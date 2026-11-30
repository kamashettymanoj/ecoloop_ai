package com.ecoloop.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextUtilTest {

    @Test
    void normalizesCaseAndPunctuation() {
        assertEquals("fine brown powder", TextUtil.normalize("Fine brown powder!"));
        assertEquals("", TextUtil.normalize("!!!"));
    }

    @Test
    void tokensSplitOnWhitespace() {
        assertEquals(4, TextUtil.tokens("wood saw dust fine").size());
        assertTrue(TextUtil.tokens("").isEmpty());
    }
}
