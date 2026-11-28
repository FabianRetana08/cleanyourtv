package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** D-pad file picker for firmware without a DocumentsUI image handler. */
final class WallpaperFiles {
    private final Activity activity;
    private final Consumer<Uri> selected;

    WallpaperFiles(Activity activity, Consumer<Uri> selected) {
        this.activity = activity;
        this.selected = selected;
    }

    void show() {
        File internal = canonical(Environment.getExternalStorageDirectory());
        Set<File> volumes = new LinkedHashSet<>();
        addVolume(volumes, internal);
        for (File appDir : activity.getExternalFilesDirs(null)) {
            if (appDir == null) continue;
            File android = canonical(new File(appDir, "../../.."));
            if (android != null && "Android".equals(android.getName())) {
                addVolume(volumes, android.getParentFile());
            }
        }
        File[] mounted = new File("/storage").listFiles();
        if (mounted != null) {
            for (File mount : mounted) {
                if (mount.getName().matches("[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4}|udisk[0-9]*")) addVolume(volumes, mount);
            }
        }
        // Older CVTE builds also expose USB media under this public mount.
        addVolume(volumes, new File("/mnt/usb"));
        if (volumes.isEmpty()) {
            Toast.makeText(activity, R.string.wallpaper_no_picker, Toast.LENGTH_LONG).show();
            return;
        }
        File[] roots = volumes.toArray(new File[0]);
        String[] names = new String[roots.length];
        for (int i = 0; i < roots.length; i++) {
            names[i] = roots[i].equals(internal) ? activity.getString(R.string.wallpaper_internal_storage)
                    : roots[i].getName();
        }
        new AlertDialog.Builder(activity).setTitle(R.string.wallpaper_import)
                .setItems(names, (dialog, i) -> browse(roots[i], roots[i]))
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void browse(File root, File folder) {
        File[] entries = folder.listFiles();
        ArrayList<File> visible = new ArrayList<>();
        if (entries != null) {
            String prefix = root.getPath() + File.separator;
            for (File entry : entries) {
                String name = entry.getName();
                if (name.startsWith(".") || name.equals("Android") || !entry.canRead()) continue;
                if (!entry.isDirectory() && !name.toLowerCase(Locale.ROOT).matches(".*\\.(jpe?g|png|webp|bmp|gif|heic)")) continue;
                File target = canonical(entry);
                if (target != null && target.getPath().startsWith(prefix)) visible.add(entry);
            }
        }
        File[] items = visible.toArray(new File[0]);
        Arrays.sort(items, Comparator.<File, Boolean>comparing(file -> !file.isDirectory())
                .thenComparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        String[] labels = new String[items.length];
        for (int i = 0; i < items.length; i++) labels[i] = items[i].getName() + (items[i].isDirectory() ? "/" : "");
        Runnable back = () -> {
            if (folder.equals(root)) show();
            else browse(root, folder.getParentFile());
        };
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity).setTitle(folder.getName())
                .setNegativeButton(R.string.wallpaper_parent_folder, (view, which) -> back.run())
                .setOnCancelListener(view -> back.run());
        if (items.length == 0) {
            dialog.setMessage(R.string.wallpaper_no_files);
        } else {
            dialog.setItems(labels, (view, i) -> {
                File item = items[i];
                if (item.isDirectory()) browse(root, item);
                else selected.accept(Uri.fromFile(item));
            });
        }
        dialog.show();
    }

    private static void addVolume(Set<File> volumes, File path) {
        File volume = path == null ? null : canonical(path);
        if (volume != null && volume.isDirectory() && volume.canRead()) volumes.add(volume);
    }

    private static File canonical(File file) {
        try {
            return file.getCanonicalFile();
        } catch (IOException failure) {
            return null;
        }
    }
}
