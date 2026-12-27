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
  python3 tools/merge_aar.py app/AndroidManifest.xml app.novyra.tawam build/AndroidManifest.xml $(ls -d build/aar/*/ 2>/dev/null)
  MANIFEST=build/AndroidManifest.xml
else
  MANIFEST=app/AndroidManifest.xml
fi

# the app's own resources go last, so they win any name clash with a library's
$BT/aapt2 link -o build/base.apk -I "$AJ" --manifest "$MANIFEST" \
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen -A app/assets \
    --auto-add-overlay $PKGS $(ls build/libres/*.zip 2>/dev/null) build/res.zip

CP="$AJ"
for f in build/lib/*.jar; do [ -f "$f" ] && CP="$CP:$f"; done
# the ads build is part of the source now, so the SDK jars are required to compile
if [ -z "$LIBS" ] || [ ! -d "$LIBS" ]; then
  echo "REFUSING: LIBS must point at the AAR directory (the ads SDK). See README, Build."
  exit 1
fi
find app/src build/gen -name '*.java' > build/sources.txt
java -jar "$ECJ" -source 8 -target 8 -encoding UTF-8 -nowarn -cp "$CP" -d build/classes @build/sources.txt
# flat maven artifacts can carry the same class twice (guava ships ListenableFuture, and
