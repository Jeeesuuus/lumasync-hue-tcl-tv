#!/bin/bash
# Compile l'APK LumaSync TV sans Gradle. Usage : ./build.sh [install]
set -e
APP="$(cd "$(dirname "$0")" && pwd)"; cd "$APP"
SDK="$HOME/Library/Android/sdk"; [ -d "$SDK" ] || SDK="$HOME/Android/Sdk"   # macOS, sinon Linux
SDK="${ANDROID_HOME:-$SDK}"; BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
[ -x /usr/libexec/java_home ] && JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
[ -n "$JAVA_HOME" ] && export JAVA_HOME; J="${JAVA_HOME:+$JAVA_HOME/bin/}"   # sans JAVA_HOME : le java du PATH
[ -f config.json ] || { echo "Copie config.example.json vers config.json et remplis-le (voir README)."; exit 1; }

# 0. BouncyCastle (DTLS-PSK), verifie par empreinte
mkdir -p libs
while read -r sha nom; do
  f="libs/$nom-jdk18on-1.78.1.jar"
  [ -f "$f" ] || curl -fsSL -o "$f" "https://repo1.maven.org/maven2/org/bouncycastle/$nom-jdk18on/1.78.1/$nom-jdk18on-1.78.1.jar"
  python3 -c 'import hashlib,sys; sys.exit(hashlib.sha256(open(sys.argv[1],"rb").read()).hexdigest() != sys.argv[2])' "$f" "$sha" || { echo "Empreinte incorrecte : $f"; exit 1; }
done <<'SHA'
add5915e6acfc6ab5836e1fd8a5e21c6488536a8c1f21f386eeb3bf280b702d7 bcprov
483bd1582d3957adfe100747f22c6da0ff9532d6464f9c454181f99bfa44e52b bctls
d9fa56f97b0f761ce3bc8d9d74c5d7137a987bf5bd3abfe1003f9bafa45a1d2f bcutil
SHA
PKG=app/lumasync/tv
rm -rf build; mkdir -p build/gen/$PKG build/classes build/dex

# 1. config bakee depuis config.json (secrets de l'utilisateur, dans l'APK)
python3 - config.json > build/gen/$PKG/HueConfig.java <<'PY'
import json,sys
c=json.load(open(sys.argv[1]))
print("package app.lumasync.tv;")
print("public final class HueConfig {")
for k,v in (("BRIDGE","bridge"),("KEY","username"),("PSK","clientkey"),("ENT","ent_config")):
    print(f'  public static final String {k} = "{c[v]}";')
print("}")
PY

# 2. ressources -> R.java + base.apk
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJAR" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 28 --target-sdk-version 34 build/res.zip

# 3. Java -> classes
if ! "${J}javac" -encoding UTF-8 -source 8 -target 8 -cp "$AJAR:libs/*" -d build/classes \
      $(find java build/gen -name '*.java') 2> build/javac.log; then
  grep -v "bootstrap class path" build/javac.log; echo "ECHEC compilation Java"; exit 1
fi
grep -v "bootstrap class path\|^1 warning\|^Note:" build/javac.log || true

# 4. classes + BouncyCastle -> dex (multidex natif)
"${J}jar" cf build/app.jar -C build/classes .
"$BT/d8" --min-api 28 --lib "$AJAR" --output build/dex build/app.jar libs/*.jar

# 4b. lecteur d'images natif (sans NDK : clang + native/elf.py)
mkdir -p build/apk/lib/armeabi-v7a
clang -target armv7a-none-linux-androideabi -mcpu=cortex-a53 -marm -Os -ffreestanding -fno-builtin -fno-stack-protector -fno-pic \
  -fno-unwind-tables -fno-asynchronous-unwind-tables -mfloat-abi=soft -Wall -c native/capture.c -o build/capture.o
python3 native/elf.py build/capture.o build/apk/lib/armeabi-v7a/libcapture.so

# 5. dex -> dans l'APK, puis alignement
cp build/base.apk build/unaligned.apk
(cd build/dex && zip -q -X "$APP/build/unaligned.apk" classes*.dex)
(cd build/apk && zip -q -X -r "$APP/build/unaligned.apk" lib)
"$BT/zipalign" -f -p 4 build/unaligned.apk build/aligned.apk

# 6. signature (cle debug locale)
KS="$APP/debug.keystore"
[ -f "$KS" ] || "${J}keytool" -genkeypair -keystore "$KS" -storepass android -keypass android \
  -alias dbg -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=LumaSyncTV" >/dev/null 2>&1
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias dbg --out build/LumaSyncTV.apk build/aligned.apk
echo "APK : $APP/build/LumaSyncTV.apk ($(du -h build/LumaSyncTV.apk | cut -f1))"

# 7. installation optionnelle (TV=adresse:5555 si plusieurs appareils)
if [ "$1" = install ]; then
  adb ${TV:+-s "$TV"} install -r -g build/LumaSyncTV.apk
  echo "installe."
fi
