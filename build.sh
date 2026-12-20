#!/bin/bash
set -e
BT=/downloads/sdk/bt/android-14
AJ=/downloads/sdk/plat/android-34-ext12/android.jar
ECJ=/downloads/sdk/ecj.jar
cd /downloads/tawam
rm -rf build && mkdir -p build/classes build/dex build/gen
$BT/aapt2 compile --dir app/res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $AJ --manifest app/AndroidManifest.xml \
    --min-sdk-version 24 --target-sdk-version 34 --java build/gen build/res.zip
find app/src build/gen -name '*.java' > build/sources.txt
java -jar $ECJ -source 8 -target 8 -encoding UTF-8 -nowarn -cp $AJ -d build/classes @build/sources.txt
java -cp $BT/lib/d8.jar com.android.tools.r8.D8 --lib $AJ --min-api 24 --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
$BT/apksigner sign --key keys/tawam.pk8 --cert keys/tawam.cert.pem \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --out tawam-0.2.apk build/aligned.apk
$BT/apksigner verify --print-certs tawam-0.2.apk | head -3
ls -la tawam-0.2.apk
