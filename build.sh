#!/bin/bash
# Builds TV-Remote.apk with only the Android SDK, a JDK (11+) and Python 3. No Gradle.
# Signing: set KEYSTORE and KEYSTORE_PASS_FILE for your own key, else a local key is created in out/.
set -euo pipefail; cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}}
BT=$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1); PLATFORM=$(ls -d "$SDK"/platforms/android-[0-9]* | sort -V | tail -1)/android.jar
O=out/apk; rm -rf $O; mkdir -p $O/classes
python3 make_page.py $O/assets/index.html
"$BT/aapt2" compile --dir res -o $O/res.zip
"$BT/aapt2" link -o $O/unsigned.apk -I "$PLATFORM" --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 33 -A $O/assets $O/res.zip
find src -name '*.java' -print0 | xargs -0 javac --release 8 -Xlint:-options -cp "$PLATFORM" -d $O/classes
find $O/classes -name '*.class' -print0 | xargs -0 "$BT/d8" --release --lib "$PLATFORM" --min-api 26 --output $O
zip -qj $O/unsigned.apk $O/classes.dex; "$BT/zipalign" -f 4 $O/unsigned.apk $O/aligned.apk
if [ -z "${KEYSTORE:-}" ]; then KEYSTORE=out/local.jks; KEYSTORE_PASS_FILE=out/local.pass
  [ -f $KEYSTORE ] || (umask 077; openssl rand -hex 16 > $KEYSTORE_PASS_FILE; keytool -genkeypair -keystore $KEYSTORE -storepass:file $KEYSTORE_PASS_FILE -alias a -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=TV Remote"); fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "file:$KEYSTORE_PASS_FILE" --out out/TV-Remote.apk $O/aligned.apk
"$BT/apksigner" verify out/TV-Remote.apk; ls -l out/TV-Remote.apk
