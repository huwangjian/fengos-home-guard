#!/usr/bin/env bash
# Build fengos-home.apk without Android Studio / Gradle.
# Needs only a JDK 11+ (javac/keytool) and platform build tools,
# which this script downloads automatically on first run.
#
#   ./build.sh          -> build/fengos-home.apk
#
# Tested on macOS arm64/x86_64 (aapt2/zipalign run via Rosetta on arm64)
# and Linux x86_64.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="$ROOT/build"
TOOLS="$ROOT/.build-tools"
BT="$TOOLS/build-tools/android-14"
AJ="$TOOLS/platform/android-9/android.jar"

# ---------- java ----------
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVA_HOME="$JAVA_HOME"
elif [ -x /opt/homebrew/opt/openjdk@17/bin/java ]; then
    JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
elif command -v /usr/libexec/java_home >/dev/null 2>&1; then
    JAVA_HOME="$(/usr/libexec/java_home)"
else
    echo "ERROR: no JDK found (need javac + keytool). Install e.g. brew install openjdk@17" >&2
    exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"

# ---------- platform tools ----------
os="$(uname -s)"
case "$os" in
    Darwin) BT_ZIP="build-tools_r34-macosx.zip" ;;
    Linux)  BT_ZIP="build-tools_r34-linux.zip" ;;
    *) echo "ERROR: unsupported OS $os" >&2; exit 1 ;;
esac

fetch() { # fetch <url> <out>
    if command -v curl >/dev/null 2>&1; then curl -sL --max-time 600 -o "$2" "$1"
    else wget -q -O "$2" "$1"; fi
}

if [ ! -x "$BT/aapt2" ]; then
    echo "==> downloading Android build-tools (one-time, ~70MB)"
    mkdir -p "$TOOLS/dl" "$TOOLS/build-tools"
    fetch "https://dl.google.com/android/repository/$BT_ZIP" "$TOOLS/dl/bt.zip"
    unzip -qo "$TOOLS/dl/bt.zip" -d "$TOOLS/build-tools"
fi
if [ ! -f "$AJ" ]; then
    echo "==> downloading Android platform 28 (one-time, ~60MB)"
    mkdir -p "$TOOLS/platform"
    fetch "https://dl.google.com/android/repository/platform-28_r06.zip" "$TOOLS/dl/pf.zip"
    unzip -qo "$TOOLS/dl/pf.zip" -d "$TOOLS/platform"
fi

# ---------- compile ----------
rm -rf "$OUT/classes" "$OUT/dex" "$OUT/res.zip" "$OUT"/*.apk
mkdir -p "$OUT/classes" "$OUT/dex"

echo "==> javac"
# NB: no lambdas — android.jar as bootclasspath has no LambdaMetafactory.
javac -source 8 -target 8 -bootclasspath "$AJ" -d "$OUT/classes" \
    $(find "$ROOT/java" -name "*.java") 2>&1 | grep -viE "warning|bootstrap" || true

echo "==> d8"
"$BT/d8" --release --min-api 21 --output "$OUT/dex" $(find "$OUT/classes" -name "*.class") 2>/dev/null

echo "==> aapt2"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/shim-unsigned.apk" -I "$AJ" \
    --manifest "$ROOT/AndroidManifest.xml" "$OUT/res.zip" \
    --min-sdk-version 21 --target-sdk-version 28
(cd "$OUT/dex" && zip -qj ../shim-unsigned.apk classes.dex)

echo "==> zipalign + sign"
"$BT/zipalign" -f 4 "$OUT/shim-unsigned.apk" "$OUT/shim-aligned.apk"
KS="$ROOT/debug.keystore"
if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -alias d -storepass android -keypass android \
        -dname "CN=fengos-home" -keyalg RSA -keysize 2048 -validity 10000 2>/dev/null
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/fengos-home.apk" "$OUT/shim-aligned.apk"
"$BT/apksigner" verify "$OUT/fengos-home.apk"

echo "OK -> $OUT/fengos-home.apk"
echo
echo "install:"
echo "  adb install -r $OUT/fengos-home.apk"
echo "  adb shell settings put secure enabled_accessibility_services \"tv.fengos.home/tv.fengos.home.HomeGuardService\""
echo "  adb shell settings put secure accessibility_enabled 1"
echo "(fresh installs only: 'install -r' updates will NOT rebind the service, see README)"
