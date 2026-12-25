#!/usr/bin/env bash
set -euo pipefail

# Fully offline APK build using only the Android SDK (no Gradle/Maven download required).
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
PLATFORM="$SDK/platforms/android-35/android.jar"
BUILD_TOOLS="$SDK/build-tools/35.0.0"

OUT="$ROOT_DIR/build/local-apk"
rm -rf "$OUT"
mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex"

if [[ ! -f "$PLATFORM" ]]; then
  echo "Missing Android platform jar: $PLATFORM" >&2
  exit 1
fi
if [[ ! -x "$BUILD_TOOLS/aapt2" ]]; then
  echo "Missing aapt2 in: $BUILD_TOOLS" >&2
  exit 1
fi

echo "[1/6] Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile \
  --dir "$ROOT_DIR/app/src/main/res" \
  -o "$OUT/compiled/res.zip"

echo "[2/6] Linking resources & manifest..."
sed 's/<manifest /<manifest package="com.still.launcher" /' \
  "$ROOT_DIR/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BUILD_TOOLS/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$OUT/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --version-code 1 \
  --version-name 1.0.0 \
  --auto-add-overlay \
  -o "$OUT/unsigned.apk" \
  "$OUT/compiled/res.zip"

echo "[3/6] Compiling Java sources (Java 17)..."
mapfile -t JAVA_FILES < <(find "$ROOT_DIR/app/src/main/java" "$OUT/gen" -name '*.java' | sort)
javac \
  -source 17 \
  -target 17 \
  -Xlint:all \
  -Xlint:-deprecation \
  -Xlint:-options \
  -classpath "$PLATFORM" \
  -d "$OUT/classes" \
  "${JAVA_FILES[@]}"

echo "[4/6] Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "$OUT/classes" -name '*.class' | sort)
"$BUILD_TOOLS/d8" \
  --release \
  --min-api 26 \
  --lib "$PLATFORM" \
  --output "$OUT/dex" \
  "${CLASS_FILES[@]}"

echo "[5/6] Packaging & zipaligning APK..."
cp "$OUT/unsigned.apk" "$OUT/unaligned.apk"
if command -v zip >/dev/null 2>&1; then
  (cd "$OUT/dex" && zip -u -9 "$OUT/unaligned.apk" classes.dex >/dev/null)
else
  python3 -c "import zipfile; z=zipfile.ZipFile('$OUT/unaligned.apk','a',zipfile.ZIP_DEFLATED,compresslevel=9); z.write('$OUT/dex/classes.dex','classes.dex'); z.close()"
fi
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

echo "[6/6] Signing & verifying APK..."
KEYSTORE="${KEYSTORE_PATH:-$HOME/.android/debug.keystore}"
STORE_PASS="${KEYSTORE_PASSWORD:-android}"
ALIAS="${KEY_ALIAS:-androiddebugkey}"
KEY_PASS="${KEY_PASSWORD:-android}"

if [[ ! -f "$KEYSTORE" ]]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair \
    -v \
    -keystore "$KEYSTORE" \
    -storepass "$STORE_PASS" \
    -alias "$ALIAS" \
    -keypass "$KEY_PASS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Still Launcher Local,O=Offline,C=IN" >/dev/null 2>&1
fi

FINAL_APK="$OUT/still-launcher-v1.0.0.apk"
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass "pass:$STORE_PASS" \
  --ks-key-alias "$ALIAS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$FINAL_APK" \
  "$OUT/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --verbose "$FINAL_APK" | head -n 6
echo "---"
echo "Permissions audit:"
PERMS="$("$BUILD_TOOLS/aapt2" dump permissions "$FINAL_APK")"
echo "$PERMS"
if echo "$PERMS" | grep -q "uses-permission:"; then
  echo "ERROR: Unexpected permission detected!" >&2
  exit 1
fi
echo "OK: Zero <uses-permission> entries."
echo "Built: $FINAL_APK ($(wc -c < "$FINAL_APK") bytes)"
