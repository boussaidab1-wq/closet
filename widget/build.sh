#!/usr/bin/env bash
# Builds and signs closet-widget.apk without Android Studio.
# Needs: a JDK (JAVA_HOME set), aapt2 + zipalign + apksigner (Ubuntu: apt install aapt zipalign apksigner), and
#   ANDROID_JAR  an android.jar (SDK platform, or Robolectric's android-all from Maven Central)
#   R8_JAR       r8.jar from https://storage.googleapis.com/r8-releases/raw/<version>/r8.jar
#   KEYSTORE, KEYSTORE_PASS  the signing key. It is private and must never be committed.
set -euo pipefail
cd "$(dirname "$0")"
VERSION_CODE=2 VERSION_NAME=1.1
B=$(mktemp -d); trap 'rm -rf "$B"' EXIT
mkdir -p "$B/gen" "$B/cls" "$B/dex"
aapt2 compile --dir res -o "$B/res.zip"
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml --java "$B/gen" -o "$B/app.apk" \
  --min-sdk-version 26 --target-sdk-version 34 --version-code $VERSION_CODE --version-name $VERSION_NAME "$B/res.zip"
javac -nowarn -source 8 -target 8 -cp "$ANDROID_JAR" -d "$B/cls" $(find src "$B/gen" -name '*.java')
java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 26 --lib "$JAVA_HOME" --lib "$ANDROID_JAR" --output "$B/dex" $(find "$B/cls" -name '*.class')
(cd "$B/dex" && zip -q "$B/app.apk" classes.dex)
zipalign -f 4 "$B/app.apk" "$B/aligned.apk"
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASS --v4-signing-enabled false --out ../closet-widget.apk "$B/aligned.apk"
apksigner verify ../closet-widget.apk
[ -z "${CLASSES_OUT:-}" ] || { mkdir -p "$CLASSES_OUT"; cp -r "$B/cls/." "$CLASSES_OUT/"; }
ls -l ../closet-widget.apk
