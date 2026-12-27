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

$BT/aapt2 compile --dir app/res -o build/res.zip

# ---- libraries (AARs), for the ads SDK ----
# listenablefuture-1.0.jar is that class on its own); d8 refuses that, so drop the redundant jars
python3 tools/dedupe_jars.py build/lib/*.jar > build/libjars.txt 2>build/dedupe.log || true
cat build/dedupe.log
java -cp $BT/lib/d8.jar com.android.tools.r8.D8 --lib "$AJ" --min-api 24 --output build/dex \
    $(find build/classes -name '*.class') $(cat build/libjars.txt) 2>&1 | tee build/d8.log
if grep -qi 'missing class' build/d8.log; then
  echo "WARNING: d8 reported missing classes (see build/d8.log)"
fi
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes*.dex)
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
