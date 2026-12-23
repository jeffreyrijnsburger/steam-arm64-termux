#!/bin/bash
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
mkdir -p winbox-pad/build
testroot=$(mktemp -d "$PWD/winbox-pad/build/ci.XXXXXXXX")
export TMPDIR="$testroot" TEST_ROOT="$testroot"
export JAVA_TOOL_OPTIONS="-XX:ActiveProcessorCount=2 -XX:+UseSerialGC -Xmx288m -Djava.io.tmpdir=$testroot"
for script in local/{bootstrap,build,check,steam-arm64,steam-x11,steamcmd-bootstrap,steamcmd-winbox,test-loopback,openttd-winbox,openttd-winbox-x11,winbox/launch} \
    winbox-pad/{android/build.sh,build-receiver,run} setup-apt-repository.sh install-minimal-steam.sh run-steam-tgcompat.sh; do
    bash -n "$script"
done
bash -n docs/examples/s25-runtime.sh
# Exercise the early refusal without downloads or access to a real prefix.
guard_home="$testroot/existing"
mkdir -p "$guard_home/.local/opt/winbox"
if HOME="$guard_home" bash docs/examples/s25-runtime.sh >"$testroot/refusal" 2>&1; then
    echo 'Expected the S25 example to refuse an existing WinBox folder.' >&2
    exit 1
fi
grep -Fq 'Already exists, left unchanged' "$testroot/refusal"
python3 -B tests/check.py
local/test-loopback
gcc -Wall -Wextra -Werror -fPIC -shared winbox-pad/pad.c -o "$testroot/receiver.so" -lSDL2 -lcrypto -ldl
gcc -Wall -Wextra -Werror -O2 tests/controller.c -o "$testroot/controller" -lcrypto
javac -encoding UTF-8 -d "$testroot" winbox-pad/android/src/Wire.java tests/WireTest.java
javac -encoding UTF-8 -d "$testroot" winbox-pad/android/src/{Controls,PadLabels,ControllerChoice}.java tests/{ControlsTest,PadLabelsTest,ControllerChoiceTest}.java
javac -encoding UTF-8 -d "$testroot" winbox-pad/android/src/{PadPage,Pairing}.java tests/{PadPageTest,PairingTest}.java
java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.PadPageTest
java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.PairingTest
java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.ControlsTest
java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.ControllerChoiceTest
java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.PadLabelsTest
wire_test() { java -cp "$testroot" io.github.jeffreyrijnsburger.winboxpad.WireTest "$@"; }
wire_test "$testroot/request" "$testroot/poll"
"$testroot/controller" "$testroot/request" "$testroot/reply" "$testroot/poll" "$testroot/feedback"
wire_test "$testroot/request" "$testroot/reply" "$testroot/poll" "$testroot/feedback"
echo 'Java / C input, invalid packets, replay, acknowledgements and both authenticated motors OK'
for script in local/audio/{select,server} winbox-pad/build-xinput-check; do bash -n "$script"; done
python3 -B tests/audio.py
python3 -B tests/elite.py
bash -n local/view/build
gcc -std=gnu11 -Wall -Wextra -Werror tests/view-fit.c -o "$testroot/fit"
"$testroot/fit"
python3 -B tests/view.py
bash -n local/dmc5/build
python3 -B tests/dmc5.py
local/dmc5/build "$testroot/dmc5-view"
python3 -B tests/elite-view.py "$testroot/dmc5-view"
local/view/build "$testroot/winbox-view"
echo 'WinBox viewer build, dimensions and window selection OK'
bash -n local/ppsspp/build
gcc -O2 -Wall -Wextra -Werror tests/ppsspp.c -o "$testroot/ppsspp-test" -lSDL2 -lcrypto -ldl
"$testroot/ppsspp-test"
(
    export HOME="$testroot/psp-home"
    source local/ppsspp/session.sh
    ini="$HOME/.config/ppsspp/PSP/SYSTEM/controls.ini"
    mkdir -p "$(dirname "$ini")"
    printf 'L = 1-45,10-194\nR = custom\n' >"$ini"
    ppsspp_shoulders
    ppsspp_shoulders
    grep -Fxq 'L = 1-45,10-194,10-193' "$ini"
    grep -Fxq 'R = custom' "$ini"
    grep -Fxq 'L = 1-45,10-194' "$ini.before-pad"
    if ppsspp_controller; then exit 1; fi
)

# No synthetic X servers on the user's desktop. Use the hosted Linux runner only.
gcc -std=gnu11 -Wall -Wextra -Werror tests/elite-x11.c -lX11 -o "$testroot/elite-x11"
if [[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]; then
    for n in 1 68; do
        [[ ! -e /tmp/.X11-unix/X$n && ! -e /tmp/.X$n-lock ]] || exit 1
    done
    # Use the runner's signed Ubuntu indexes. Keep the extra X11 client
    # local to this job and do not install packages on the device.
    if ! command -v xwininfo >/dev/null; then
        (
            cd "$testroot"
            apt-get download x11-utils libxcb-shape0
            for pkg in x11-utils_*.deb libxcb-shape0_*.deb; do
                dpkg-deb -x "$pkg" x11
            done
        )
        export PATH="$testroot/x11/usr/bin:$PATH"
        export LD_LIBRARY_PATH="$testroot/x11/usr/lib/$(gcc -dumpmachine)${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
    fi
    cp local/dmc5/watch.py "$testroot/watch.py"
    cp "$testroot/dmc5-view" "$testroot/full"
    timeout 25 xvfb-run -n 1 -s '-screen 0 640x360x24' bash -ec '
        export HOST_AUTH=$XAUTHORITY
        exec xvfb-run -n 68 -s "-screen 0 320x180x24" "$TEST_ROOT/elite-x11" "$TEST_ROOT/watch.py"
    '
fi
