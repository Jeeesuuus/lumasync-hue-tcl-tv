#!/bin/bash
# Builds the LumaSync TV APK without Gradle. Usage: ./build.sh [install]
set -e
APP="$(cd "$(dirname "$0")" && pwd)"; cd "$APP"
SDK="$HOME/Library/Android/sdk"; [ -d "$SDK" ] || SDK="$HOME/Android/Sdk"   # macOS, otherwise Linux
SDK="${ANDROID_HOME:-$SDK}"; BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
[ -x /usr/libexec/java_home ] && JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
[ -n "$JAVA_HOME" ] && export JAVA_HOME; J="${JAVA_HOME:+$JAVA_HOME/bin/}"   # without JAVA_HOME: the java in PATH

# 0. BouncyCastle (DTLS-PSK), checked by hash
mkdir -p libs
while read -r sha name; do
  f="libs/$name-jdk18on-1.78.1.jar"
  [ -f "$f" ] || curl -fsSL -o "$f" "https://repo1.maven.org/maven2/org/bouncycastle/$name-jdk18on/1.78.1/$name-jdk18on-1.78.1.jar"
  python3 -c 'import hashlib,sys; sys.exit(hashlib.sha256(open(sys.argv[1],"rb").read()).hexdigest() != sys.argv[2])' "$f" "$sha" || { echo "Wrong hash: $f"; exit 1; }
done <<'SHA'
add5915e6acfc6ab5836e1fd8a5e21c6488536a8c1f21f386eeb3bf280b702d7 bcprov
483bd1582d3957adfe100747f22c6da0ff9532d6464f9c454181f99bfa44e52b bctls
d9fa56f97b0f761ce3bc8d9d74c5d7137a987bf5bd3abfe1003f9bafa45a1d2f bcutil
SHA
PKG=app/lumasync/tv
rm -rf build; mkdir -p build/gen/$PKG build/classes build/dex

# 1. resources -> R.java + base.apk
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJAR" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 28 --target-sdk-version 34 build/res.zip

# 2. Java -> classes
if ! "${J}javac" -encoding UTF-8 -source 8 -target 8 -cp "$AJAR:libs/*" -d build/classes \
      $(find java build/gen -name '*.java') 2> build/javac.log; then
  grep -v "bootstrap class path" build/javac.log; echo "Java compilation FAILED"; exit 1
fi
grep -v "bootstrap class path\|^1 warning\|^Note:" build/javac.log || true

# 3. classes + BouncyCastle -> dex (native multidex)
"${J}jar" cf build/app.jar -C build/classes .
"$BT/d8" --min-api 28 --lib "$AJAR" --output build/dex build/app.jar libs/*.jar

# 4. native picture readers (no NDK: clang + native/elf.py)
mkdir -p build/apk/lib/armeabi-v7a
for n in capture pixel; do
  clang -target armv7a-none-linux-androideabi -mcpu=cortex-a53 -marm -Os -ffreestanding -fno-builtin -fno-stack-protector -fno-pic \
    -fno-unwind-tables -fno-asynchronous-unwind-tables -mfloat-abi=soft -Wall -c native/$n.c -o build/$n.o
  python3 native/elf.py build/$n.o build/apk/lib/armeabi-v7a/lib$n.so
done

# 5. dex -> into the APK, then alignment
cp build/base.apk build/unaligned.apk
(cd build/dex && zip -q -X "$APP/build/unaligned.apk" classes*.dex)
mkdir -p build/apk/assets && cp LICENSE THIRD_PARTY_NOTICES.txt build/apk/assets/
(cd build/apk && zip -q -X -r "$APP/build/unaligned.apk" lib assets)
"$BT/zipalign" -f -p 4 build/unaligned.apk build/aligned.apk

# 6. signature (local debug key)
KS="$APP/debug.keystore"
[ -f "$KS" ] || "${J}keytool" -genkeypair -keystore "$KS" -storepass android -keypass android \
  -alias dbg -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=LumaSyncTV" >/dev/null 2>&1
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias dbg --out build/LumaSyncTV.apk build/aligned.apk
echo "APK: $APP/build/LumaSyncTV.apk ($(du -h build/LumaSyncTV.apk | cut -f1))"

# 7. optional install (TV=address:5555 if there are several devices)
if [ "$1" = install ]; then
  adb ${TV:+-s "$TV"} install -r -g --user current build/LumaSyncTV.apk
  echo "installed."
fi
