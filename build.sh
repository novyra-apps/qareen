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

rm -rf build && mkdir -p build/classes build/dex build/gen
$BT/aapt2 compile --dir app/res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I "$AJ" --manifest app/AndroidManifest.xml \
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen build/res.zip
find app/src build/gen -name '*.java' > build/sources.txt
java -jar "$ECJ" -source 8 -target 8 -encoding UTF-8 -nowarn -cp "$AJ" -d build/classes @build/sources.txt
java -cp $BT/lib/d8.jar com.android.tools.r8.D8 --lib "$AJ" --min-api 24 --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
if [ -f "$PK8" ] && [ -f "$PEM" ]; then
  $BT/apksigner sign --key "$PK8" --cert "$PEM" \
      --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
      --out "$OUT" build/aligned.apk
  $BT/apksigner verify --print-certs "$OUT" | head -3
else
  cp build/aligned.apk "$OUT"
  echo "WARNING: unsigned (no $PK8 / $PEM)"
fi
ls -la "$OUT"
