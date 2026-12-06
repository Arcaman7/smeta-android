#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK_JAR=${SDK_JAR:-"$PWD/toolchain/android-35/android.jar"}
BT=${BT:-"$PWD/../Labyrinth-Android-3.0/tooling/android-16"}
R8=${R8:-"$PWD/../Labyrinth-Android-3.2/tools/r8.jar"}
KS=${SMETA_KEYSTORE:-"$PWD/toolchain/smeta-signing.p12"}
export SMETA_PASS=${SMETA_PASS:?Set SMETA_PASS to the local signing key password}
mkdir -p out/classes out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -I "$SDK_JAR" --manifest AndroidManifest.xml -o out/unsigned.apk out/res.zip
if command -v javac >/dev/null; then
  javac --release 8 -encoding UTF-8 -cp "$SDK_JAR" -d out/classes src/app/smeta/ledger/*.java
else
  java -jar "${ECJ:-$PWD/../Labyrinth-Android-3.2/tools/ecj.jar}" -source 8 -target 8 -encoding UTF-8 -cp "$SDK_JAR" -d out/classes src/app/smeta/ledger/*.java
fi
(cd out/classes && zip -qr ../jvm.jar .)
java -cp "$R8" com.android.tools.r8.D8 --min-api 26 --lib "$SDK_JAR" --output out/dex out/jvm.jar
(cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 out/unsigned.apk out/aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-key-alias smeta --ks-pass env:SMETA_PASS --key-pass env:SMETA_PASS --out out/Smeta-1.1.0.apk out/aligned.apk
"$BT/apksigner" verify --verbose out/Smeta-1.1.0.apk
