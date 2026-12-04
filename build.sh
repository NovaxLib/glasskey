#!/usr/bin/env bash
# Usage:  bash build.sh patches-4_7_0.mpp
# Output: patches-4_7_0-glasskeys.mpp   (same patch, with glass-rim keys)
set -euo pipefail

MPP="${1:?usage: bash build.sh <patches.mpp>}"
HERE="$(cd "$(dirname "$0")" && pwd)"
MPP="$(cd "$(dirname "$MPP")" && pwd)/$(basename "$MPP")"
OUT="${MPP%.mpp}-glasskeys.mpp"
W="$HERE/work"
PKG=dev/jason/gboardpatches/extension/frostedglass

rm -rf "$W" && mkdir -p "$W"/{tools,stubs/$PKG,stubs/dev/jason/gboardpatches/extension/flagsettings,classes,mppx}

echo "[1/7] tools"
if ! command -v baksmali >/dev/null || ! command -v smali >/dev/null || ! command -v javac >/dev/null || ! command -v zip >/dev/null; then
  sudo apt-get update -qq
  sudo apt-get install -y -qq smali default-jdk-headless zip unzip wget
fi
cd "$W/tools"
wget -q -O android.jar "https://repo1.maven.org/maven2/org/robolectric/android-all/14-robolectric-10818077/android-all-14-robolectric-10818077.jar"
wget -q -O r8.jar "https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.5.35/r8-8.5.35.jar"

echo "[2/7] stubs (compile-time only, NOT shipped)"
cat > "$W/stubs/dev/jason/gboardpatches/extension/flagsettings/GboardFlagRuntimeContext.java" <<'J'
package dev.jason.gboardpatches.extension.flagsettings;
public final class GboardFlagRuntimeContext {
    public static android.content.SharedPreferences preferencesOrNull() { return null; }
}
J
cat > "$W/stubs/$PKG/GboardFrostedGlassSettings.java" <<'J'
package dev.jason.gboardpatches.extension.frostedglass;
import android.content.SharedPreferences;
public final class GboardFrostedGlassSettings {
    public static int blurStrengthToRadiusPx(int i) { return 0; }
    public static int readBlurStrength(SharedPreferences p) { return 0; }
    public static int readCustomOpacity(SharedPreferences p) { return 0; }
    public static boolean readEnabled(SharedPreferences p) { return false; }
    public static int readKeyCustomOpacity(SharedPreferences p) { return 0; }
    public static String readKeyTransparencyMode(SharedPreferences p) { return null; }
    public static boolean readSeamlessNavBarEnabled(SharedPreferences p) { return false; }
    public static String readTransparencyMode(SharedPreferences p) { return null; }
}
J

echo "[3/7] compile"
javac --release 8 -nowarn -cp "$W/tools/android.jar" -d "$W/classes" \
  "$HERE"/GboardKeyGlass.java "$HERE"/GboardFrostedGlassShape.java "$HERE"/GboardFrostedGlassSettingsRuntime.java \
  $(find "$W/stubs" -name '*.java')

echo "[4/7] to dex (only our 4 classes)"
mkdir -p "$W/ship/$PKG"
cp "$W/classes/$PKG"/GboardKeyGlass*.class "$W/classes/$PKG"/GboardFrostedGlassShape.class \
   "$W/classes/$PKG"/GboardFrostedGlassSettingsRuntime.class "$W/ship/$PKG/"
java -cp "$W/tools/r8.jar" com.android.tools.r8.D8 --release --min-api 26 \
  --lib "$W/tools/android.jar" --output "$W/newdex" $(find "$W/ship" -name '*.class')

echo "[5/7] merge into the extension"
cd "$W/mppx" && unzip -q "$MPP"
cp extensions/gboard-patches.rve "$W/orig.dex"
baksmali d -a 33 "$W/orig.dex" -o "$W/smali_orig"
baksmali d -a 33 "$W/newdex/classes.dex" -o "$W/smali_new"
cp -r "$W/smali_new"/. "$W/smali_orig"/          # overwrites Shape + SettingsRuntime, adds GboardKeyGlass
smali a -a 33 "$W/smali_orig" -o "$W/new.dex"
cp "$W/new.dex" extensions/gboard-patches.rve

echo "[6/7] repack mpp"
rm -f "$OUT"
zip -q -X "$OUT" META-INF/MANIFEST.MF
zip -q -X -r "$OUT" . -x META-INF/MANIFEST.MF

echo "[7/7] check"
unzip -p "$OUT" extensions/gboard-patches.rve | strings | grep -c "GboardKeyGlass" || true
echo "DONE -> $OUT"
