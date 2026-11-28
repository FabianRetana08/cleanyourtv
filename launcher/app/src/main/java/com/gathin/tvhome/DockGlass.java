package com.gathin.tvhome;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

/** The unfocused pill's white tint and stroke, with adjustable fill opacity. */
final class DockGlass {
    static final String KEY = "personal_dock_opacity";
    static final int DEFAULT_OPACITY = 13;

    private DockGlass() {}

    static int opacity(Context context) {
        return PersonalWallpaper.settings(context).getInt(KEY, DEFAULT_OPACITY);
    }

    static int alpha(int opacity, int pillAlpha) {
        int value = Math.max(0, Math.min(100, opacity));
        return Math.round(value <= DEFAULT_OPACITY
                ? pillAlpha * value / (float) DEFAULT_OPACITY
                : pillAlpha + (255 - pillAlpha) * (value - DEFAULT_OPACITY) / (100f - DEFAULT_OPACITY));
    }

    static GradientDrawable background(int opacity, int strokeWidth) {
        int top = (alpha(opacity, 0x2e) << 24) | 0xffffff;
        int bottom = (alpha(opacity, 0x14) << 24) | 0xffffff;
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        drawable.setStroke(strokeWidth, 0x38ffffff);
        return drawable;
    }
}
