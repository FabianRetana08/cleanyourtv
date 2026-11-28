package com.gathin.tvhome;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Copies a document into an app-private, bounded WebP without retaining a USB URI. */
final class WallpaperImport {
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;

    private WallpaperImport() {}

    static void copy(ContentResolver resolver, Uri uri, File destination) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream stream = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(stream, null, options);
        }
        if (options.outWidth < 1 || options.outHeight < 1) throw new IOException("Invalid image");
        Matrix orientation = orientation(resolver, uri);
        boolean quarterTurn = swapsAxes(orientation);
        int maxWidth = quarterTurn ? HEIGHT : WIDTH;
        int maxHeight = quarterTurn ? WIDTH : HEIGHT;
        options.inSampleSize = WallpaperSize.importSampleSize(options.outWidth, options.outHeight, maxWidth, maxHeight);
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded;
        try (InputStream stream = resolver.openInputStream(uri)) {
            decoded = BitmapFactory.decodeStream(stream, null, options);
        }
        if (decoded == null) throw new IOException("Unreadable image");
        Bitmap normalized = decoded;
        try {
            float scale = WallpaperSize.fitScale(decoded.getWidth(), decoded.getHeight(), maxWidth, maxHeight);
            orientation.postScale(scale, scale);
            normalized = Bitmap.createBitmap(decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), orientation, true);
            try (FileOutputStream output = new FileOutputStream(destination)) {
                if (!normalized.compress(Bitmap.CompressFormat.WEBP, 93, output))
                    throw new IOException("Image could not be saved");
            }
        } finally {
            if (normalized != decoded) normalized.recycle();
            decoded.recycle();
        }
    }

    private static boolean swapsAxes(Matrix matrix) {
        float[] axes = {1, 0};
        matrix.mapVectors(axes);
        return Math.abs(axes[1]) > 0.5f;
    }

    private static Matrix orientation(ContentResolver resolver, Uri uri) {
        Matrix matrix = new Matrix();
        try (InputStream stream = resolver.openInputStream(uri)) {
            if (stream == null) return matrix;
            int value = new ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (value) {
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrix.setScale(-1, 1); break;
                case ExifInterface.ORIENTATION_ROTATE_180: matrix.setRotate(180); break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrix.setScale(1, -1); break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    matrix.setRotate(90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_90: matrix.setRotate(90); break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    matrix.setRotate(-90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270: matrix.setRotate(-90); break;
                default: break;
            }
        } catch (IOException | RuntimeException ignored) {
            // Some supported image formats have no EXIF metadata.
        }
        return matrix;
    }
}
