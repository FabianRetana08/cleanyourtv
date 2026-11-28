package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DockGlassTest {
    @Test public void matchesPillsAtTheDefaultAndIsMonotonic() {
        for (int pillAlpha : new int[]{0x2e, 0x14}) {
            assertEquals(0, DockGlass.alpha(0, pillAlpha));
            assertEquals(pillAlpha, DockGlass.alpha(DockGlass.DEFAULT_OPACITY, pillAlpha));
            assertEquals(255, DockGlass.alpha(100, pillAlpha));
            for (int opacity = 1; opacity <= 100; opacity++) {
                assertTrue(DockGlass.alpha(opacity, pillAlpha) >= DockGlass.alpha(opacity - 1, pillAlpha));
            }
        }
    }
}
