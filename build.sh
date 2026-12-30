#!/usr/bin/env bash
# Build script for the Android app. Signing credentials must be supplied locally.
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$SCRIPT_DIR/app"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK installation}"
: "${SIGNING_STORE_PATH:?Set SIGNING_STORE_PATH to a local signing keystore}"
: "${SIGNING_STORE_PASSWORD:?Set SIGNING_STORE_PASSWORD in the local build environment}"
JAVA_HOME="${JAVA_HOME:-$HOME/jdk17}"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
VC="${1:-1}"
VN="${2:-1.0}"
cd "$ROOT"
rm -rf build
mkdir -p build/classes build/dex build/gen
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip --auto-add-overlay -A assets --java build/gen --min-sdk-version 21 --target-sdk-version 34 --version-code "$VC" --version-name "$VN"
find java -name '*.java' > build/srcs.txt
find build/gen -name 'R.java' >> build/srcs.txt
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -d build/classes @build/srcs.txt
"$BT/d8" --lib "$AJ" --min-api 21 --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$SIGNING_STORE_PATH" --ks-pass "env:SIGNING_STORE_PASSWORD" --out "build/omar-wa-saleh-v${VN}.apk" build/aligned.apk
"$BT/apksigner" verify "build/omar-wa-saleh-v${VN}.apk"
printf '%s\n' "Built app/build/omar-wa-saleh-v${VN}.apk"
