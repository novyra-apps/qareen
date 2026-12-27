set -e
cd /workspace/tawam
BT=${BT:-/workspace/sdk/bt/android-14}
AJ=${AJ:-/workspace/sdk/android-34-ext12/android.jar}
ECJ=${ECJ:-/workspace/sdk/ecj.jar}
LIBS=${LIBS:-/workspace/ads/lib}
PKGS=""
for d in build/aar/*/; do
  n=$(basename "$d")
  if [ -d "$d/res" ]; then
    p=$(sed -n 's/.*package="\([^"]*\)".*/\1/p' "$d/AndroidManifest.xml" | head -1)
    [ -n "$p" ] && PKGS="$PKGS --extra-packages $p"
  fi
done
python3 tools/merge_aar.py app/AndroidManifest.xml app.novyra.tawam build/AndroidManifest.xml $(ls -d build/aar/*/ 2>/dev/null)
$BT/aapt2 link -o build/base.apk -I "$AJ" --manifest build/AndroidManifest.xml \
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen -A app/assets \
    --auto-add-overlay $PKGS $(ls build/libres/*.zip 2>/dev/null) build/res.zip
CP="$AJ"
for f in build/lib/*.jar; do [ -f "$f" ] && CP="$CP:$f"; done
find app/src build/gen -name '*.java' > build/sources.txt
java -jar "$ECJ" -source 8 -target 8 -encoding UTF-8 -nowarn -cp "$CP" -d build/classes @build/sources.txt
python3 tools/dedupe_jars.py build/lib/*.jar > build/libjars.txt 2>build/dedupe.log || true
cat build/dedupe.log
echo STAGE1B-DONE
