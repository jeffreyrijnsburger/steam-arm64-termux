#!/bin/bash
# Optional Galaxy S25 example for a fresh Debian 12 ARM64 PRoot. Read S25-RUNTIME.md.
set -euo pipefail
umask 077
ulimit -c 0
die() { echo "$*" >&2; exit 1; }
[[ $# == 0 ]] || die 'Run without arguments.'
w=$HOME/.local/opt/winbox
[[ ! -e $w && ! -L $w ]] || die "Already exists, left unchanged: $w"
[[ $HOME =~ ^/[a-zA-Z0-9_./-]+$ && $(realpath "$HOME") == "$HOME" ]] || die 'Use a private Linux home.'
[[ $(dpkg --print-architecture) == arm64 && $(getconf PAGESIZE) == 4096 && -c /dev/kgsl-3d0 ]] ||
    die 'This example needs ARM64, 4 KiB pages and the Qualcomm KGSL device.'
for cmd in python3 gcc patchelf curl sha256sum tar xz dpkg-deb xdpyinfo timeout; do
    command -v "$cmd" >/dev/null || die "Missing prerequisite: $cmd"
done
timeout 4 xdpyinfo >/dev/null || die 'Check DISPLAY and X11 access in Debian.'
[[ $(df -Pk "$HOME" | awk 'END {print $4}') -ge 4194304 ]] || die 'Keep at least 4 GiB free before setup.'
mkdir -p "$HOME/.local/opt"
[[ $(realpath "$HOME/.local/opt") == "$HOME/.local/opt" ]] || die 'Use a local directory.'
stage=$(mktemp -d "$HOME/.local/opt/s25-inputs.XXXXXXXX")
echo "Private download directory: $stage"
cd "$stage"
fetch() {
    echo "Fetching $1"
    curl -q --proto '=https' --proto-redir '=https' --fail --location --show-error --silent \
        --max-filesize 120000000 --max-time 600 --retry 2 -o "$1" "$3"
    printf '%s  %s\n' "$2" "$1" | sha256sum --check -
}
fetch box.deb 6988452b481ab1aa85c941a47b021dad7a4b3f33ff7d359c09af41e20d8b37fa \
    https://raw.githubusercontent.com/ryanfortner/box64-debs/dd54b111f5866ae7b694ef281b6a356b4998a9d5/debian/box64-sdoryon1_0.4.5+20261220.f72ed4e-1_arm64.deb
fetch wine.tar.xz 39574efa1132c3ca0d5c77dd2eddbe4a49cca0d6cc2c290ff4924493a1c40314 \
    https://github.com/Kron4ek/Wine-Builds/releases/download/11.0/wine-11.0-amd64-wow64.tar.xz
fetch dxvk.tar.gz d85ce7c79f57ecd765aaa1b9e7007cb875e6fde9f6d331df799bce73d513ce87 \
    https://github.com/doitsujin/dxvk/releases/download/v2.7.1/dxvk-2.7.1.tar.gz
fetch mesa.tar.gz 138fe238957512eeeffaff09035190462cf23cc65f6185bd50b0a5005dac9370 \
    https://github.com/lfdevs/mesa-for-android-container/releases/download/mesa-27.0.0-devel-20261129-r1/mesa-for-android-container_27.0.0-devel-20261129-r1_debian_trixie_arm64.tar.gz
fetch libs.AppImage 18c1d515fd99b0b10ca5fa8cbab192f6d4c9d8a10381e16f5de8fb8f9d39bbe1 \
    https://github.com/hrydgard/ppsspp/releases/download/v1.20.4/PPSSPP-v1.20.4-anylinux-aarch64.AppImage
echo 'Extracting ARM64 support libraries'
chmod 700 libs.AppImage
mkdir scratch
env -i HOME="$stage/scratch" TMPDIR="$stage/scratch" PATH=/usr/bin:/bin \
    ./libs.AppImage --appimage-extract 'shared/lib/*' >extract.log 2>&1 || die "See $stage/extract.log"
mkdir "$w"
echo "Building a new runtime in $w"
cd "$w"
mkdir bin lib tmp xdg logs home wine prefix
dpkg-deb -x "$stage/box.deb" box
tar --no-same-owner -xJf "$stage/wine.tar.xz" -C wine --strip-components=1
tar --no-same-owner -xzf "$stage/dxvk.tar.gz"
tar --no-same-owner -xzf "$stage/mesa.tar.gz" -C lib --strip-components=4 ./usr/lib/aarch64-linux-gnu/libvulkan_freedreno.so
for so in ld-linux-aarch64.so.1 libc.so.6 libm.so.6 libdrm.so.2 libgcc_s.so.1 libstdc++.so.6 libvulkan.so.1 libwayland-client.so.0; do
    cp -L "$stage/squashfs-root/shared/lib/$so" lib/
done
cp box/usr/local/bin/box64 bin/
# If Android denies executable file pages, allow Box64 to read guest instructions as data.
cat >guestmem.c <<'C'
#define _GNU_SOURCE
#include <errno.h>
#include <sys/mman.h>
#include <sys/syscall.h>
#include <unistd.h>
int mprotect(void *p, size_t n, int prot) {
    int rc = syscall(SYS_mprotect, p, n, prot);
    if (rc == -1 && errno == EACCES && (prot & PROT_EXEC))
        rc = syscall(SYS_mprotect, p, n, (prot & ~PROT_EXEC) | PROT_READ);
    return rc;
}
C
gcc -O2 -Wall -Wextra -Werror -fPIC -shared guestmem.c -o lib/guestmem.so
patchelf --set-interpreter "$w/lib/ld-linux-aarch64.so.1" --force-rpath --set-rpath "$w/lib" bin/box64
patchelf --add-needed "$w/lib/guestmem.so" bin/box64
[[ $(patchelf --print-rpath bin/box64) == "$w/lib" ]] || die 'Check the private library path.'
BOX64_NORCFILES=1 bin/box64 --version
python3 -IB - <<'PY'
import json
from pathlib import Path
def adjust(src, dest, old, new, count):
    data = Path(src).read_bytes()
    if data.count(old) != count or len(old) != len(new):
        raise SystemExit("Unexpected layout in " + src)
    Path(dest).write_bytes(data.replace(old, new))
for path in ("wine/bin/wineserver", "wine/lib/wine/x86_64-unix/ntdll.so"):
    adjust(path, path, b"/tmp/.wine-%u", b"/run/.wbox-%u", 1)
driver = Path("lib/turnip-compat.so").absolute()
adjust("lib/libvulkan_freedreno.so", driver, b"VK_KHR_present_wait", b"VK_KHR_present_waix", 2)
Path("compat.json").write_text(json.dumps({"file_format_version":"1.0.1",
    "ICD":{"api_version":"1.4.368","library_arch":"64","library_path":str(driver)}}))
PY
cat >dxvk.conf <<'EOF'
dxvk.numCompilerThreads = 2
dxgi.maxFrameRate = 60
d3d9.maxFrameRate = 60
EOF
printf 'W=%q\n' "$w" >env.sh
cat >>env.sh <<'ENV'
export PATH="$W/bin:$W/wine/bin:$PATH"
export WINEPREFIX="$W/prefix" XDG_RUNTIME_DIR="$W/xdg" TMPDIR="$W/tmp"
export VK_DRIVER_FILES="$W/compat.json" MESA_VK_WSI_DEBUG=sw
export BOX64_LD_LIBRARY_PATH="$W/box/usr/lib/box64-x86_64-linux-gnu:$W/wine/lib/wine/x86_64-unix"
export BOX64_MAXCPU=0 BOX64_DYNAREC_BIGBLOCK=1 BOX64_NORCFILES=1
export MESA_LOADER_DRIVER_OVERRIDE=zink GALLIUM_DRIVER=zink LIBGL_KOPPER_DRI2=1
export WINEDLLOVERRIDES='mscoree,mshtml,winemenubuilder.exe,winebus.sys,winebth.sys,wineusb.sys,winedbg.exe=;d3d8,d3d9,d3d10core,d3d11,dxgi=n,b'
if [[ ${WINBOX_CONTROLLER:-0} == 1 ]]; then
    export WINEDLLOVERRIDES=${WINEDLLOVERRIDES/winebus.sys,/}
    export SDL_JOYSTICK_HIDAPI=0 SDL_JOYSTICK_ALLOW_BACKGROUND_EVENTS=1 SDL_JOYSTICK_DISABLE_UDEV=1
fi
export DXVK_LOG_PATH="$W/logs" DXVK_CONFIG_FILE="$W/dxvk.conf" DXVK_NO_VR=1
export WINEDEBUG=fixme-all DBUS_SESSION_BUS_ADDRESS="unix:path=$W/xdg/no-dbus"
ENV
echo 'Preparing Wine. Allow several minutes for its first window.'
echo "Local setup log: $w/logs/init.log"
(
    unset LD_PRELOAD LD_LIBRARY_PATH WINBOX_CONTROLLER
    source ./env.sh
    export HOME="$W/home" TMP="$TMPDIR" TEMP="$TMPDIR"
    mkdir prefix/dosdevices prefix/drive_c
    ln -s ../drive_c prefix/dosdevices/c:
    ln -s / prefix/dosdevices/z:
    "$W/bin/box64" "$W/wine/bin/wine" wineboot.exe --init
    for option in 'Enable SDL' 'Map Controllers' DisableInput DisableHidraw DisableUdevd; do
        "$W/bin/box64" "$W/wine/bin/wine" reg.exe add 'HKLM\System\CurrentControlSet\Services\winebus' \
            /v "$option" /t REG_DWORD /d 1 /f
    done
    "$W/bin/box64" "$W/wine/bin/wineserver" -w
    test -s prefix/system.reg
    grep -Fq '"Enable SDL"=dword:00000001' prefix/system.reg
) >logs/init.log 2>&1
for dll in d3d8 d3d9 d3d10core d3d11 dxgi; do
    install -m 600 "dxvk-2.7.1/x64/$dll.dll" prefix/drive_c/windows/system32/
    install -m 600 "dxvk-2.7.1/x32/$dll.dll" prefix/drive_c/windows/syswow64/
done
echo 'Template ready. Continue with the first game guide.'
echo "Keep $w in place. The separate input directory is now optional: $stage"
