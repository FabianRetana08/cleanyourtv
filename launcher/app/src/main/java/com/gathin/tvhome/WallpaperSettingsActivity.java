package com.gathin.tvhome;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.PorterDuff;
import android.net.Uri;
import android.os.Bundle;
import android.system.ErrnoException;
import android.system.Os;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;

public final class WallpaperSettingsActivity extends Activity {
    private static final int PICK_IMAGE = 1;
    private static final int READ_IMAGES = 2;
    private final PersonalWallpaper[] wallpapers = PersonalWallpaper.values();
    private PersonalWallpaper preview;
    private ImageView picture;
    private TextView darknessLabel;
    private SeekBar darkness;
    private SeekBar dockOpacity;
    private Button apply;
    private Button importImage;
    private ListView list;
    private File pendingImage;
    private boolean importing;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_wallpaper_settings);
        picture = findViewById(R.id.wallpaper_preview);
        darknessLabel = findViewById(R.id.wallpaper_darkness_label);
        darkness = findViewById(R.id.wallpaper_darkness);
        dockOpacity = findViewById(R.id.app_bar_opacity);
        apply = findViewById(R.id.wallpaper_apply);
        importImage = findViewById(R.id.wallpaper_import);
        list = findViewById(R.id.wallpaper_options);
        String[] labels = new String[wallpapers.length];
        for (int i = 0; i < labels.length; i++) labels[i] = getString(wallpapers[i].title);
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                preview(wallpapers[position]);
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            preview(wallpapers[position]);
            (apply.isEnabled() ? apply : importImage).requestFocus();
        });
        darkness.setMax(PersonalWallpaper.MAX_DARKNESS);
        darkness.setKeyProgressIncrement(5);
        darkness.setProgress(PersonalWallpaper.darkness(this));
        darkness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                updateDarkness();
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        dockOpacity.setMax(100);
        dockOpacity.setKeyProgressIncrement(1);
        dockOpacity.setProgress(DockGlass.opacity(this));
        dockOpacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                showDockOpacity(progress);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        showDockOpacity(dockOpacity.getProgress());
        apply.setOnClickListener(view -> apply());
        importImage.setOnClickListener(view -> chooseImageSource());
        findViewById(R.id.wallpaper_reset).setOnClickListener(view -> {
            PersonalWallpaper.save(this, PersonalWallpaper.BLACK, PersonalWallpaper.DEFAULT_DARKNESS,
                    DockGlass.opacity(this));
            finish();
        });
        PersonalWallpaper saved = PersonalWallpaper.selected(this);
        preview(saved == null ? PersonalWallpaper.BLACK : saved);
        list.requestFocus();
        list.setSelection(preview.ordinal());
    }

    private File previewFile() {
        return pendingImage != null ? pendingImage : PersonalWallpaper.imported(this);
    }

    private void preview(PersonalWallpaper wallpaper) {
        preview = wallpaper;
        picture.setContentDescription(getString(wallpaper.title));
        picture.setImageBitmap(wallpaper.decode(getResources(), previewFile(), true));
        picture.setForeground(wallpaper.image ? PersonalWallpaper.scrim() : null);
        apply.setEnabled(!importing && (wallpaper != PersonalWallpaper.CUSTOM || previewFile().isFile()));
        updateDarkness();
    }

    private void updateDarkness() {
        int progress = darkness.getProgress();
        String label = getString(R.string.wallpaper_darkness, progress);
        darknessLabel.setText(label);
        darkness.setContentDescription(label);
        picture.setBackground(preview.backdrop(progress));
        picture.setColorFilter(PersonalWallpaper.overlay(progress), PorterDuff.Mode.SRC_ATOP);
    }

    private void showDockOpacity(int opacity) {
        TextView label = findViewById(R.id.app_bar_opacity_label);
        String caption = getString(R.string.app_bar_opacity, opacity);
        label.setText(caption);
        dockOpacity.setContentDescription(caption);
        float density = getResources().getDisplayMetrics().density;
        android.graphics.drawable.GradientDrawable glass = DockGlass.background(opacity, Math.round(density));
        glass.setCornerRadius(16 * density);
        findViewById(R.id.dock_glass_preview).setBackground(glass);
    }

    private void apply() {
        if (preview == PersonalWallpaper.CUSTOM && pendingImage != null) {
            try {
                Os.rename(pendingImage.getPath(), PersonalWallpaper.imported(this).getPath());
                pendingImage = null;
            } catch (ErrnoException failure) {
                showError();
                return;
            }
        }
        PersonalWallpaper.save(this, preview, darkness.getProgress(), dockOpacity.getProgress());
        finish();
    }

    private void chooseImageSource() {
        new AlertDialog.Builder(this).setTitle(R.string.wallpaper_import)
                .setItems(new CharSequence[]{getText(R.string.wallpaper_shared_storage),
                        getText(R.string.wallpaper_android_picker)}, (dialog, which) -> {
                    if (which == 0) openLocalFiles();
                    else openPicker();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openPicker() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("image/*");
        try {
            startActivityForResult(picker, PICK_IMAGE);
        } catch (ActivityNotFoundException noDocumentsApp) {
            try {
                startActivityForResult(picker.setAction(Intent.ACTION_GET_CONTENT), PICK_IMAGE);
            } catch (ActivityNotFoundException noPicker) {
                openLocalFiles();
            }
        }
    }

    private void openLocalFiles() {
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            showFiles();
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, READ_IMAGES);
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        if (request != READ_IMAGES) return;
        if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) showFiles();
        else Toast.makeText(this, R.string.wallpaper_no_picker, Toast.LENGTH_LONG).show();
    }

    private void showFiles() {
        new WallpaperFiles(this, this::importImage).show();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_IMAGE || result != RESULT_OK || data == null || data.getData() == null) return;
        importImage(data.getData());
    }

    private void importImage(Uri uri) {
        importing = true;
        importImage.setEnabled(false);
        apply.setEnabled(false);
        new Thread(() -> {
            File candidate = null;
            try {
                candidate = File.createTempFile("wallpaper-", ".webp", getCacheDir());
                WallpaperImport.copy(getContentResolver(), uri, candidate);
            } catch (IOException | RuntimeException | OutOfMemoryError failure) {
                if (candidate != null) candidate.delete();
                candidate = null;
            }
            File finished = candidate;
            runOnUiThread(() -> finishImport(finished));
        }, "WallpaperImport").start();
    }

    private void finishImport(File candidate) {
        if (isDestroyed() || isFinishing()) {
            if (candidate != null) candidate.delete();
            return;
        }
        importing = false;
        importImage.setEnabled(true);
        if (candidate == null) {
            showError();
            preview(preview);
            return;
        }
        if (pendingImage != null) pendingImage.delete();
        pendingImage = candidate;
        list.requestFocus();
        list.setSelection(PersonalWallpaper.CUSTOM.ordinal());
        preview(PersonalWallpaper.CUSTOM);
    }

    private void showError() {
        Toast.makeText(this, R.string.wallpaper_import_failed, Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (pendingImage != null) pendingImage.delete();
        super.onDestroy();
    }
}
