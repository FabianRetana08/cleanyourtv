package com.gathin.tvhome;

/** Finds content inside a clearly uniform matte or transparent border. */
final class LogoBounds {
    private LogoBounds() {}

    static int[] paddedContent(int[] pixels, int width, int height) {
        if (width < 2 || height < 2) return null;
        int matte = pixels[0];
        if (!matches(pixels[width - 1], matte)
                || !matches(pixels[(height - 1) * width], matte)
                || !matches(pixels[pixels.length - 1], matte)) return null;
        int left = width, right = 0, top = height, bottom = 0, content = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (matches(pixels[y * width + x], matte)) continue;
                left = Math.min(left, x);
                right = Math.max(right, x + 1);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y + 1);
                content++;
            }
        }
        int horizontal = Math.max(1, width / 10), vertical = Math.max(1, height / 10);
        if (content < width * height / 100 || left < horizontal || width - right < horizontal
                || top < vertical || height - bottom < vertical) return null;
        return new int[]{Math.max(0, left - 1), Math.max(0, top - 1),
                Math.min(width, right + 1), Math.min(height, bottom + 1)};
    }

    private static boolean matches(int color, int matte) {
        if ((matte >>> 24) < 16) return (color >>> 24) < 16;
        if (Math.abs((color >>> 24) - (matte >>> 24)) > 12) return false;
        for (int shift = 0; shift <= 16; shift += 8) {
            if (Math.abs(((color >> shift) & 255) - ((matte >> shift) & 255)) > 16) return false;
        }
        return true;
    }
}
