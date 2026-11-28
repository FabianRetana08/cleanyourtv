package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import java.io.File;

/** On-TV wallpaper choices, independent of a theme's wallpaper collection. */
enum PersonalWallpaper {
    BLACK(R.string.wallpaper_black, Color.BLACK, Color.BLACK),
    GRAPHITE(R.string.wallpaper_graphite, 0xff252831, 0xff252831),
    NIGHT(R.string.wallpaper_night, 0xff142b53, 0xff080d19),
    MINIMAL(R.string.wallpaper_minimal, 0xff303038, 0xff09090c),
    CUSTOM(R.string.wallpaper_custom, 0, 0, true);

    private static final String CHOICE = "personal_wallpaper";
    private static final String DARKNESS = "personal_wallpaper_darkness";
    static final int MAX_DARKNESS = 80;
    static final int DEFAULT_DARKNESS = 25;
    final int title;
    final boolean image;
    private final int first;
    private final int second;

    PersonalWallpaper(int title, int first, int second) {
        this(title, first, second, false);
    }

    PersonalWallpaper(int title, int first, int second, boolean image) {
        this.title = title;
        this.first = first;
        this.second = second;
        this.image = image;
    }

    static SharedPreferences settings(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
    }

    static PersonalWallpaper selected(Context context) {
        if (!context.getResources().getBoolean(R.bool.wallpaper_personalization)) return null;
        String name = settings(context).getString(CHOICE, "");
        for (PersonalWallpaper wallpaper : values()) {
            if (wallpaper.name().equals(name)) return wallpaper;
        }
        return null;
    }

    static int darkness(Context context) {
        return clamp(settings(context).getInt(DARKNESS, DEFAULT_DARKNESS));
    }

    static void save(Context context, PersonalWallpaper wallpaper, int darkness, int dockOpacity) {
        SharedPreferences settings = settings(context);
        settings.edit().putString(CHOICE, wallpaper.name()).putInt(DARKNESS, clamp(darkness))
                .putInt(DockGlass.KEY, dockOpacity)
                .putLong(Config.SETTINGS_REVISION_KEY, settings.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1)
                .apply();
    }

    static SharedPreferences.Editor followTheme(SharedPreferences.Editor editor) {
        return editor.remove(CHOICE);
    }

    static File imported(Context context) {
        return new File(context.getFilesDir(), "personal-wallpaper.webp");
    }

    Drawable backdrop(int darkness) {
        if (image) return new android.graphics.drawable.ColorDrawable(Color.BLACK);
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{dim(first, darkness), dim(second, darkness)});
    }

    static Drawable scrim() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xb3000000, 0x30000000, 0xb3000000});
    }

    Bitmap decode(Resources resources, File file, boolean thumbnail) {
        if (!image) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = thumbnail ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
        options.inScaled = false;
        options.inSampleSize = thumbnail ? 8 : 1;
        return BitmapFactory.decodeFile(file.getPath(), options);
    }

    static int overlay(int darkness) {
        return (clamp(darkness) * 255 / 100) << 24;
    }

    private static int clamp(int darkness) {
        return Math.max(0, Math.min(MAX_DARKNESS, darkness));
    }

    private static int dim(int color, int darkness) {
        int brightness = 100 - clamp(darkness);
        return Color.rgb(Color.red(color) * brightness / 100, Color.green(color) * brightness / 100,
                Color.blue(color) * brightness / 100);
    }
}
