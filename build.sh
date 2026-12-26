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
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen -A app/assets build/res.zip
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
# the file name must agree with the manifest, or a build can go out labelled as the
# previous release (that happened once: 1.5 shipped with the 1.4 manifest)
VER=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' app/AndroidManifest.xml)
CODE=$(sed -n 's/.*android:versionCode="\([^"]*\)".*/\1/p' app/AndroidManifest.xml)
echo "manifest: versionName=$VER versionCode=$CODE"
case "$(basename "$OUT")" in
  *"$VER"*) ;;
  *) echo "REFUSING: $OUT does not carry version $VER from the manifest"; exit 1 ;;
esac
# the album face ships as an asset; a build without it would silently fall back to the system font
unzip -l "$OUT" | grep -q 'assets/fonts/BalooBhaijaan2-Bold.ttf' || {
  echo "REFUSING: $OUT has no font asset"; exit 1; }
$BT/aapt2 dump badging "$OUT" | head -1
ls -la "$OUT"
