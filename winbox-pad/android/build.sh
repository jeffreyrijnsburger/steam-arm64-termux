#!/bin/bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${PAD_SIGNING_DIR:?Set PAD_SIGNING_DIR to a private absolute directory outside the checkout}"
[[ $PAD_SIGNING_DIR == /* ]]
mkdir -p "$PAD_SIGNING_DIR" ../build
keys=$(realpath "$PAD_SIGNING_DIR")
root=$(realpath ../..)
[[ $keys != "$root" && $keys != "$root/"* && $(stat -c %a "$keys") == 700 ]] || exit 1
out=$(mktemp -d "$PWD/../build/android.XXXXXX")
mkdir "$out"/{classes,generated,dex,tmp}
export TMPDIR="$out/tmp"
if [[ -n ${PAD_TOOLS:-} ]]; then
    # Debian arm64 tools extracted in a private prefix.
    platform=$PAD_TOOLS/android.jar
    framework=$PAD_TOOLS/usr/share/android-framework-res/framework-res.apk
    android_tool() {
        local tool=$1
        shift
        LD_LIBRARY_PATH="$PAD_TOOLS/usr/lib/aarch64-linux-gnu/android:$PAD_TOOLS/usr/lib/aarch64-linux-gnu:$PAD_TOOLS/usr/lib/p7zip" "$PAD_TOOLS/usr/bin/$tool" "$@"
    }
    aapt_bin() { android_tool aapt "$@"; }
    align_bin() { android_tool zipalign "$@"; }
    dex_bin() { java -cp "$PAD_TOOLS/r8.jar" com.android.tools.r8.D8 "$@"; }
    sign_bin() { java -jar "$PAD_TOOLS/usr/share/java/apksigner.jar" "$@"; }
else
    : "${ANDROID_HOME:?Use an Android SDK with platform 35 and build-tools 35.0.0}"
    tools=$ANDROID_HOME/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}
    platform=$ANDROID_HOME/platforms/android-35/android.jar
    framework=$platform
    aapt_bin() { "$tools/aapt" "$@"; }
    align_bin() { "$tools/zipalign" "$@"; }
    dex_bin() { "$tools/d8" "$@"; }
    sign_bin() { "$tools/apksigner" "$@"; }
fi
aapt_bin package -f -M AndroidManifest.xml -I "$framework" -S res -F "$out/base.apk" -J "$out/generated"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$platform" -d "$out/classes" \
    src/{PadActivity,Pairing,ControllerChoice,Controllers,Controls,PadLabels,PadOverlay,PadPage,PadPreview,Rumble,Pad,PadTile,PadPanel,Setup,Wire}.java "$out"/generated/R.java
dex_bin --min-api 26 --thread-count 1 --lib "$platform" --output "$out/dex" "$out"/classes/io/github/jeffreyrijnsburger/winboxpad/*.class
python3 - "$out" <<'PY'
import sys, zipfile
from pathlib import Path
out=Path(sys.argv[1])
with zipfile.ZipFile(out/'base.apk','a') as z:
    z.write(out/'dex/classes.dex','classes.dex',compress_type=zipfile.ZIP_DEFLATED)
PY
if [[ ! -e $keys/pad.p12 ]]; then
    python3 -c 'import secrets,sys; open(sys.argv[1],"x").write(secrets.token_hex(24)+"\n")' "$keys/signing.pass"
    keytool -genkeypair -keystore "$keys/pad.p12" -storetype PKCS12 -storepass:file "$keys/signing.pass" \
        -alias winboxpad -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=WinBox Pad 2'
fi
align_bin 4 "$out/base.apk" "$out/aligned.apk"
apk="$out/WinBox-Pad-2.7.0.apk"
sign_bin sign --ks "$keys/pad.p12" --ks-pass "file:$keys/signing.pass" --out "$apk" "$out/aligned.apk"
sign_bin verify --verbose --print-certs "$apk"
align_bin -c -v 4 "$apk"
python3 check_resources.py "$apk"
aapt_bin dump badging "$apk" | head -16 || test "${PIPESTATUS[0]}" = 141
install -m600 "$apk" ../build/WinBox-Pad-2.7.0.apk
sha256sum ../build/WinBox-Pad-2.7.0.apk
