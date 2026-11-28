package com.gathin.tvhome;

import java.util.Arrays;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;

public class LogoBoundsTest {
    @Test public void detectsSubstantialMatteAndTransparentPadding() {
        for (int matte : new int[]{0, 0xffffffff}) {
            int[] pixels = new int[100 * 100];
            Arrays.fill(pixels, matte);
            for (int y = 40; y < 60; y++) Arrays.fill(pixels, 100*y+20, 100*y+80, 0xff123456);
            assertArrayEquals(new int[]{19,39,81,61}, LogoBounds.paddedContent(pixels, 100, 100));
        }
    }

    @Test public void retainsFullBleedAndSkipsBlankArtwork() {
        int[] pixels = new int[100 * 100];
        assertNull(LogoBounds.paddedContent(pixels, 100, 100));
        for (int y = 2; y < 98; y++) Arrays.fill(pixels, 100*y+2, 100*y+98, 0xff123456);
        assertNull(LogoBounds.paddedContent(pixels, 100, 100));
    }
}
