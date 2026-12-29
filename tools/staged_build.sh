#!/bin/bash
# Staged version of build-cache.sh: each stage fits in one short call, nothing is wiped mid-way.
set -e
cd /workspace/tawam
BT=/workspace/sdk/android-14
AJ=/workspace/sdk/android-34-ext12/android.jar
ECJ=/workspace/sdk/ecj.jar
LIBS=/workspace/sdk/aars
PK8=/workspace/keys/tawam-key/tawam.pk8
PEM=/workspace/keys/tawam-key/tawam.cert.pem
OUT=${OUT:-out/tawam-dev.apk}
S=$1
case "$S" in
res)
  rm -rf build && mkdir -p build/classes build/dex build/gen build/lib build/aar build/libres
  $BT/aapt2 compile --dir app/res -o build/res.zip
  PKGS=""
  for f in "$LIBS"/*.aar; do
    [ -f "$f" ] || continue
    n=$(basename "$f" .aar); mkdir -p "build/aar/$n"
    unzip -q -o "$f" -d "build/aar/$n"
    if [ -d "build/aar/$n/res" ]; then
      mkdir -p /workspace/sdk/libres-cache
      if [ -f "/workspace/sdk/libres-cache/$n.zip" ]; then cp "/workspace/sdk/libres-cache/$n.zip" "build/libres/$n.zip";
      else $BT/aapt2 compile --dir "build/aar/$n/res" -o "build/libres/$n.zip" 2>/dev/null || true; cp "build/libres/$n.zip" "/workspace/sdk/libres-cache/$n.zip" 2>/dev/null || true; fi
      p=$(sed -n 's/.*package="\([^"]*\)".*/\1/p' "build/aar/$n/AndroidManifest.xml" | head -1)
      [ -n "$p" ] && PKGS="$PKGS --extra-packages $p"
    fi
    [ -f "build/aar/$n/classes.jar" ] && cp "build/aar/$n/classes.jar" "build/lib/$n.jar"
  done
  for f in "$LIBS"/*.jar; do [ -f "$f" ] && cp "$f" "build/lib/$(basename "$f")"; done
  echo "$PKGS" > build/pkgs.txt
  echo RES_OK; ls build/libres/*.zip | wc -l; ls build/lib/*.jar | wc -l
  ;;
res2)
  PKGS=$(cat build/pkgs.txt)
  python3 tools/merge_aar.py app/AndroidManifest.xml app.novyra.tawam build/AndroidManifest.xml $(ls -d build/aar/*/ 2>/dev/null) > build/merge.log
  $BT/aapt2 link -o build/base.apk -I "$AJ" --manifest build/AndroidManifest.xml \
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen -A app/assets \
    --auto-add-overlay $PKGS $(ls build/libres/*.zip 2>/dev/null) build/res.zip
  echo RES2_OK; ls -la build/base.apk
  ;;
java)
  CP="$AJ"; for f in build/lib/*.jar; do CP="$CP:$f"; done
  find app/src build/gen -name '*.java' > build/sources.txt
  java -jar "$ECJ" -source 8 -target 8 -encoding UTF-8 -nowarn -cp "$CP" -d build/classes @build/sources.txt
  echo JAVA_OK; find build/classes -name '*.class' | wc -l
  ;;
dex)
  python3 tools/dedupe_jars.py build/lib/*.jar > build/libjars.txt 2>build/dedupe.log || true
  java -Xmx640m -cp $BT/lib/d8.jar com.android.tools.r8.D8 --lib "$AJ" --min-api 24 --output build/dex \
    $(find build/classes -name '*.class') $(cat build/libjars.txt) 2>&1 | tee build/d8.log
  echo DEX_OK; ls -la build/dex
  ;;
sign)
  cp build/base.apk build/unsigned.apk
  (cd build/dex && zip -q -u ../unsigned.apk classes*.dex)
  $BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
  $BT/apksigner sign --key "$PK8" --cert "$PEM" --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$OUT" build/aligned.apk
  $BT/apksigner verify --print-certs "$OUT" | head -3
  VER=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' app/AndroidManifest.xml)
  CODE=$(sed -n 's/.*android:versionCode="\([^"]*\)".*/\1/p' app/AndroidManifest.xml)
  echo "manifest: versionName=$VER versionCode=$CODE"
  case "$(basename "$OUT")" in *"$VER"*) ;; *) echo "REFUSING: $OUT does not carry $VER"; exit 1;; esac
  unzip -l "$OUT" | grep -q 'assets/fonts/BalooBhaijaan2-Bold.ttf' || { echo "REFUSING: no font asset"; exit 1; }
  $BT/aapt2 dump badging "$OUT" | head -1
  sha256sum "$OUT"; ls -la "$OUT"
  ;;
esac
