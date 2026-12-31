#!/bin/bash
# Build script for عمران وصالح (omar-wa-saleh) — no Gradle, no AndroidX.
# usage: ./build.sh [versionCode] [versionName]
set -e
export JAVA_HOME=$HOME/jdk17
export ANDROID_HOME=$HOME/android
export PATH=$JAVA_HOME/bin:$PATH
BT=$ANDROID_HOME/build-tools/34.0.0
AJ=$ANDROID_HOME/platforms/android-34/android.jar
VC=${1:-1}
VN=${2:-1.0}
ROOT=/workspace/omar/app
cd "$ROOT"
rm -rf build
mkdir -p build/classes build/dex build/gen

# MANIFEST CHECK: every Activity in the code must be declared, or startActivity crashes the app.
for f in java/com/omaran/saleh/*Activity.java; do
  cls=$(basename "$f" .java)
  grep -q "android:name=\".$cls\"" AndroidManifest.xml || { echo "MISSING ACTIVITY IN MANIFEST: $cls"; exit 1; }
done
echo "[0/6] manifest check ok"

echo "[1/6] aapt2 compile"
$BT/aapt2 compile --dir res -o build/res.zip

echo "[2/6] aapt2 link (vc=$VC vn=$VN)"
$BT/aapt2 link -o build/base.apk -I "$AJ" \
  --manifest AndroidManifest.xml \
  -R build/res.zip --auto-add-overlay \
  -A assets \
  --java build/gen \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VC" --version-name "$VN"

echo "[3/6] javac"
find java -name '*.java' > build/srcs.txt
find build/gen -name 'R.java' >> build/srcs.txt
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -d build/classes @"build/srcs.txt"

echo "[4/6] d8"
$BT/d8 --lib "$AJ" --min-api 21 --output build/dex $(find build/classes -name '*.class')

echo "[5/6] package"
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk

echo "[6/6] sign"
PASS=$(cat /workspace/omar/keys/keystore.pass)
$BT/apksigner sign --ks /workspace/omar/keys/omar.jks --ks-pass "pass:$PASS" \
  --out build/omar-wa-saleh-v$VN.apk build/aligned.apk
$BT/apksigner verify build/omar-wa-saleh-v$VN.apk
ls -l build/omar-wa-saleh-v$VN.apk
echo "OK"
