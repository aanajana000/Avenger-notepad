package com.cartooninc.avengersnotepad.util;

import android.app.Activity;
import android.view.WindowManager;
import androidx.appcompat.app.AppCompatDelegate;
import com.cartooninc.avengersnotepad.data.SettingsManager;

public final class ThemeHelper {
    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private ThemeHelper() {}

    public static void applyTheme(String mode) {
        if (THEME_LIGHT.equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (THEME_DARK.equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public static void applyScreenSecurity(Activity activity, SettingsManager settings) {
        if (settings.isFlagSecureEnabled()) {
            activity.getWindow().setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
            );
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }
}
