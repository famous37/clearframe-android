#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK root}
bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
platform="$sdk/platforms/android-35/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir -p "$out/classes" build
curl -fsSL https://repo.maven.apache.org/maven2/com/tom-roush/pdfbox-android/2.0.27.0/pdfbox-android-2.0.27.0.aar -o "$out/pdf.aar"
(cd "$out" && echo '30277f879cfd571db2a137582c95516a0d4ea6778e945519bc58ca93d57d88c7  pdf.aar' | sha256sum -c - && unzip -q pdf.aar classes.jar 'assets/*')
cp licenses/Apache-2.0.txt "$out/LICENSE.txt"
"$bt/aapt2" compile --dir app/res -o "$out/res.zip"
"$bt/aapt2" link -I "$platform" --manifest app/AndroidManifest.xml -o "$out/raw.apk" "$out/res.zip"
javac -source 8 -target 8 -classpath "$platform:$out/classes.jar" -d "$out/classes" app/*.java
"$bt/d8" --lib "$platform" --min-api 29 --output "$out" "$out/classes/ua/clearframe/local/"*.class "$out/classes.jar"
(cd "$out" && zip -qr raw.apk classes.dex assets LICENSE.txt)
"$bt/zipalign" -f 4 "$out/raw.apk" build/unsigned.apk
if [[ -n "${KEYSTORE:-}" ]]; then
  "$bt/apksigner" sign --ks "$KEYSTORE" --out build/ClearFrame.apk build/unsigned.apk
  "$bt/apksigner" verify --verbose build/ClearFrame.apk
fi
