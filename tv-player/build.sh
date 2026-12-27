#!/bin/bash
# Builds TV-Player.apk, the small HD player for the TV. Same tools and signing key as ../build.sh.
set -euo pipefail; cd "$(dirname "$0")/.."
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/homebrew/share/android-commandlinetools}}
BT=$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1); PLATFORM=$(ls -d "$SDK"/platforms/android-[0-9]* | sort -V | tail -1)/android.jar
L=out/player-lib; [ -f $L/rules.pro ] || python3 -I tv-player/get_libs.py
O=out/player; rm -rf $O; mkdir -p $O/classes $O/gen $O/assets
python3 tv-player/make_list.py $O/assets/list.json
"$BT/aapt2" compile --dir tv-player/res -o $O/res.zip
"$BT/aapt2" link -o $O/unsigned.apk -I "$PLATFORM" --manifest tv-player/AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 28 --java $O/gen --proguard $O/aapt.pro -A $O/assets $O/res.zip
javac --release 8 -Xlint:-options -cp "$PLATFORM:$(ls $L/*.jar | tr '\n' ':')" -d $O/classes tv-player/src/in/tvremote/player/*.java src/in/tvremote/core/Jtv.java $O/gen/in/tvremote/player/R.java
(cd $O/classes && zip -qr ../own.jar .)
printf '%s\n' '-ignorewarnings' '-dontobfuscate' '-keepattributes *Annotation*' > $O/own.pro
java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --lib "$PLATFORM" --min-api 26 --pg-conf $L/rules.pro --pg-conf $O/aapt.pro --pg-conf $O/own.pro --output $O $O/own.jar $L/*.jar > $O/r8.log 2>&1 || { tail -20 $O/r8.log; exit 1; }
zip -qj $O/unsigned.apk $O/classes*.dex; "$BT/zipalign" -f 4 $O/unsigned.apk $O/aligned.apk
"$BT/apksigner" sign --ks "${KEYSTORE:-out/local.jks}" --ks-pass "file:${KEYSTORE_PASS_FILE:-out/local.pass}" --out out/TV-Player.apk $O/aligned.apk
"$BT/apksigner" verify out/TV-Player.apk; ls -l out/TV-Player.apk
