#!/bin/bash
# Build, sign and verify the APK. Needs JDK 11+, build-tools 34, android.jar (API 34), ecj.jar.
set -e
cd "$(dirname "$0")"
BT=${BT:-/workspace/sdk/android-14}
AJ=${AJ:-/workspace/sdk/android-34-ext12/android.jar}
ECJ=${ECJ:-/workspace/sdk/ecj.jar}
OUT=${OUT:-tawam-1.0.apk}
PK8=${PK8:-keys/tawam.pk8}
PEM=${PEM:-keys/tawam.cert.pem}

rm -rf build && mkdir -p build/classes build/dex build/gen build/lib build/aar build/libres
$BT/aapt2 compile --dir app/res -o build/res.zip

# ---- libraries (AARs), for the ads SDK ----
# No Gradle here, so the three things Gradle does for a dependency are done by hand:
# unzip the AAR, compile its resources and merge its manifest, then dex its classes.
LIBS=${LIBS:-}
PKGS=""
if [ -n "$LIBS" ] && [ -d "$LIBS" ]; then
  for f in "$LIBS"/*.aar; do
    [ -f "$f" ] || continue
    n=$(basename "$f" .aar)
    mkdir -p "build/aar/$n"
    unzip -q -o "$f" -d "build/aar/$n"
    if [ -d "build/aar/$n/res" ]; then
      $BT/aapt2 compile --dir "build/aar/$n/res" -o "build/libres/$n.zip" 2>&1 | grep -v '^$' || true
      p=$(sed -n 's/.*package="\([^"]*\)".*/\1/p' "build/aar/$n/AndroidManifest.xml" | head -1)
      [ -n "$p" ] && PKGS="$PKGS --extra-packages $p"
    fi
    [ -f "build/aar/$n/classes.jar" ] && cp "build/aar/$n/classes.jar" "build/lib/$n.jar"
  done
  for f in "$LIBS"/*.jar; do
    [ -f "$f" ] || continue
    cp "$f" "build/lib/$(basename "$f")"
  done
fi
