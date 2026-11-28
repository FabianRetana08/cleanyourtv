package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Home shortcut preference. People can explicitly select stores without a market intent. */
final class PreferredStore {
    static final String KEY = "preferred_store_shortcut";
    static final String PLAY = "com.android.vending";

    private PreferredStore() {}

    static String current(Context context) {
        return PersonalWallpaper.settings(context).getString(KEY, "");
    }

    static void choose(Activity activity) {
        PackageManager pm = activity.getPackageManager();
        Map<String, String> labels = new LinkedHashMap<>();
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            for (ResolveInfo app : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0)) {
                if (app.activityInfo == null || !app.activityInfo.exported) continue;
                String pkg = app.activityInfo.packageName;
                if (pkg.equals(activity.getPackageName())) continue;
                if (!labels.containsKey(pkg)) labels.put(pkg, Cards.cleanLabel(String.valueOf(app.loadLabel(pm)), pkg));
            }
        }
        Set<String> market = new HashSet<>();
        Intent marketIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=android"));
        for (ResolveInfo app : pm.queryIntentActivities(marketIntent, 0)) {
            if (app.activityInfo != null && app.activityInfo.exported) market.add(app.activityInfo.packageName);
        }
        List<String> packages = new ArrayList<>(labels.keySet());
        packages.sort((a, b) -> {
            int storesFirst = Boolean.compare(market.contains(b), market.contains(a));
            if (storesFirst != 0) return storesFirst;
            int name = labels.get(a).compareToIgnoreCase(labels.get(b));
            return name != 0 ? name : a.compareTo(b);
        });
        packages.add(0, "");
        String[] options = new String[packages.size()];
        options[0] = activity.getString(R.string.preferred_store_default);
        for (int i = 1; i < options.length; i++) options[i] = labels.get(packages.get(i));
        new AlertDialog.Builder(activity).setTitle(R.string.preferred_store)
                .setSingleChoiceItems(options, packages.indexOf(current(activity)), (dialog, index) -> {
                    SharedPreferences choices = PersonalWallpaper.settings(activity);
                    choices.edit().putString(KEY, packages.get(index))
                            .putLong(Config.SETTINGS_REVISION_KEY, choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1)
                            .apply();
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null).show();
    }
}
