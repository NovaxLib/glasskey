package dev.jason.gboardpatches.extension.frostedglass;

import android.content.SharedPreferences;
import dev.jason.gboardpatches.extension.flagsettings.GboardFlagRuntimeContext;

/* JADX INFO: loaded from: /workspaces/liquidboard/jd-work/runtime.dex */
public final class GboardFrostedGlassSettingsRuntime {
    private GboardFrostedGlassSettingsRuntime() {
    }

    public static int blurRadiusPx() {
        try {
            return GboardFrostedGlassSettings.blurStrengthToRadiusPx(GboardFrostedGlassSettings.readBlurStrength(prefs()));
        } catch (Throwable unused) {
            return GboardFrostedGlassSettings.blurStrengthToRadiusPx(20);
        }
    }

    public static int customKeyOpacity() {
        try {
            SharedPreferences sharedPreferencesPrefs = prefs();
            if ("custom".equals(GboardFrostedGlassSettings.readKeyTransparencyMode(sharedPreferencesPrefs))) {
                return Math.round(((100 - GboardFrostedGlassSettings.readKeyCustomOpacity(sharedPreferencesPrefs)) * 255.0f) / 100.0f);
            }
            return -1;
        } catch (Throwable unused) {
            return -1;
        }
    }

    public static int customOpacityPercent() {
        try {
            SharedPreferences sharedPreferencesPrefs = prefs();
            if ("custom".equals(GboardFrostedGlassSettings.readTransparencyMode(sharedPreferencesPrefs))) {
                return Math.round(((100 - GboardFrostedGlassSettings.readCustomOpacity(sharedPreferencesPrefs)) * 255.0f) / 100.0f);
            }
            return -1;
        } catch (Throwable unused) {
            return -1;
        }
    }

    public static boolean isEnabled() {
        boolean enabled;
        try {
            enabled = GboardFrostedGlassSettings.readEnabled(prefs());
        } catch (Throwable unused) {
            enabled = false;
        }
        if (!enabled) {
            GboardKeyGlass.clear();
        }
        return enabled;
    }

    public static boolean isSeamlessNavBarEnabled() {
        try {
            SharedPreferences sharedPreferencesPrefs = prefs();
            return sharedPreferencesPrefs != null && GboardFrostedGlassSettings.readSeamlessNavBarEnabled(sharedPreferencesPrefs);
        } catch (Throwable unused) {
            return false;
        }
    }

    private static SharedPreferences prefs() {
        try {
            return GboardFlagRuntimeContext.preferencesOrNull();
        } catch (Throwable unused) {
            return null;
        }
    }
}
