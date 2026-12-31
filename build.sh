#!/usr/bin/env bash
# Build script for the Android app. Signing credentials are supplied locally.
set -euo pipefail
SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$SCRIPT_DIR/app"
export JAVA_HOME="${JAVA_HOME:-$HOME/jdk17}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android}"
export PATH="$JAVA_HOME/bin:$PATH"
: "${SIGNING_STORE_PATH:?Set SIGNING_STORE_PATH to a local signing keystore}"
: "${SIGNING_STORE_PASSWORD:?Set SIGNING_STORE_PASSWORD in the local build environment}"
test -f "$SIGNING_STORE_PATH"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
VC="${1:-1}"
VN="${2:-1.0}"
cd "$ROOT"
rm -rf build
mkdir -p build/classes build/dex build/gen

# Every Activity must be declared in the manifest, or startActivity can crash.
for f in java/com/omaran/saleh/*Activity.java; do
  cls="$(basename "$f" .java)"
  grep -Fq "android:name=\".$cls\"" AndroidManifest.xml || { printf 'MISSING ACTIVITY IN MANIFEST: %s\n' "$cls"; exit 1; }
done
printf '%s\n' '[0/6] manifest check ok'

printf '%s\n' '[1/6] aapt2 compile'
"$BT/aapt2" compile --dir res -o build/res.zip
printf '[2/6] aapt2 link (vc=%s vn=%s)\n' "$VC" "$VN"
"$BT/aapt2" link -o build/base.apk -I "$AJ" \
  --manifest AndroidManifest.xml \
  -R build/res.zip --auto-add-overlay \
  -A assets \
  --java build/gen \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VC" --version-name "$VN"
printf '%s\n' '[3/6] javac'
find java -name '*.java' > build/srcs.txt
find build/gen -name 'R.java' >> build/srcs.txt
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -d build/classes @build/srcs.txt
printf '%s\n' '[4/6] d8'
"$BT/d8" --lib "$AJ" --min-api 21 --output build/dex $(find build/classes -name '*.class')
printf '%s\n' '[5/6] package'
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
printf '%s\n' '[6/6] sign'
"$BT/apksigner" sign --ks "$SIGNING_STORE_PATH" --ks-pass 'env:SIGNING_STORE_PASSWORD' \
  --out "build/omar-wa-saleh-v${VN}.apk" build/aligned.apk
"$BT/apksigner" verify "build/omar-wa-saleh-v${VN}.apk"
printf '%s\n' "Built app/build/omar-wa-saleh-v${VN}.apk"
