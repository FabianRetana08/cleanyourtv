package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

final class TileArtwork {
    private TileArtwork() {}

    static Drawable expandedIcon(Context context, Drawable icon, int width, int height) {
        if (icon == null || icon.getIntrinsicWidth() < 24 || icon.getIntrinsicHeight() < 24) return null;
        float sampling = WallpaperSize.fitScale(icon.getIntrinsicWidth(), icon.getIntrinsicHeight(), 256, 256);
        int iw = Math.max(1, Math.round(icon.getIntrinsicWidth() * sampling));
        int ih = Math.max(1, Math.round(icon.getIntrinsicHeight() * sampling));
        Bitmap original = Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888);
        Rect previous = new Rect(icon.getBounds());
        try {
            icon.setBounds(0, 0, iw, ih);
            icon.draw(new Canvas(original));
            int[] pixels = new int[iw * ih];
            original.getPixels(pixels, 0, iw, 0, 0, iw, ih);
            int[] box = LogoBounds.paddedContent(pixels, iw, ih);
            if (box == null) return null;
            Rect source = new Rect(box[0], box[1], box[2], box[3]);
            float scale = Math.min(width * .74f / source.width(), height * .72f / source.height());
            // Treat drawable density as logical size, and cap enlargement of small bitmap content.
            if (icon instanceof BitmapDrawable) {
                Bitmap bitmap = ((BitmapDrawable) icon).getBitmap();
                float nativeScale = Math.min(bitmap.getWidth() / (float) iw, bitmap.getHeight() / (float) ih);
                if (Math.min(source.width(), source.height()) * nativeScale < 12) return null;
                scale = Math.min(scale, nativeScale);
            }
            float w = source.width() * scale, h = source.height() * scale;
            Bitmap banner = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(banner);
            canvas.drawColor((pixels[0] >>> 24) > 240 ? pixels[0] : 0xff15202b);
            canvas.drawBitmap(original, source, new RectF((width - w) / 2, (height - h) / 2,
                    (width + w) / 2, (height + h) / 2), new Paint(Paint.FILTER_BITMAP_FLAG));
            banner.setDensity(context.getResources().getDisplayMetrics().densityDpi);
            return new BitmapDrawable(context.getResources(), banner);
        } finally {
            icon.setBounds(previous);
            original.recycle();
        }
    }
}
