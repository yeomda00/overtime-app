#!/bin/bash
# 사용법: ANDROID_HOME=… android/build.sh <키 파일> <키 비밀번호> <만들 apk>
set -euo pipefail
cd "$(dirname "$0")"; KEY=$1 PASS=$2 OUT=$3
BT=$ANDROID_HOME/build-tools/35.0.0 JAR=$ANDROID_HOME/platforms/android-34/android.jar
B=$(mktemp -d); trap 'rm -rf "$B"' EXIT; mkdir "$B/c" "$B/g"
"$BT/aapt2" compile --dir res -o "$B/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --java "$B/g" -o "$B/a.apk" --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "$(cat version)" --version-name "1.$(cat version)" "$B/res.zip"
javac -Xlint:-options -nowarn -encoding UTF-8 --release 11 -classpath "$JAR" -d "$B/c" $(find java "$B/g" -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$JAR" --output "$B" $(find "$B/c" -name '*.class')
(cd "$B" && zip -q a.apk classes.dex)
"$BT/zipalign" -f 4 "$B/a.apk" "$B/b.apk"
"$BT/apksigner" sign --ks "$KEY" --ks-pass "pass:$PASS" --out "$OUT" "$B/b.apk"
rm -f "$OUT.idsig"; "$BT/apksigner" verify --print-certs "$OUT" | head -2
