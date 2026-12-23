# Windows Steam on a Galaxy S25

[First game guide](FIRST-GAME.md#9-understand-the-steam-options) · [Client test results](ARCHITECTURE.md#graphical-steam-on-the-galaxy-s25) · [Security](../SECURITY.md)

This experiment runs Valve's official Windows x64 Steam client in a separate Wine folder. It uses the same Box64, Wine 11, DXVK and Turnip installation as the Windows games. It does not add Proton or change the launchers for [DMC4 SE](DMC4SE.md) and [Elite Dangerous](ELITE.md).

**Tested on the S25** — Windows build 1797911173 displayed **Sign in to Steam** about 50 seconds after the updater finished. Access to the library and launching games through this interface still need confirmation. The existing game reports cover a different launch path.

**If you already see “Steam Windows | WinBox”, skip setup.** The outer window is a second display inside Termux:X11. A black background is normal between the updater and the main window. Wait for actual controls before clicking. Opening a window, displaying sign-in controls, accessing a library and starting a game are separate checks.

## Before you use an account

The Linux and Windows clients have different issues on this phone. The Linux client logged a browser sandbox fallback. Its launcher stays blocked. In a separate Windows test, Wine reported High after a test program asked for Low integrity. [Wine's implementation](ARCHITECTURE.md#graphical-steam-on-the-galaxy-s25) explains why that check cannot verify Windows browser isolation. This does not show that the Windows client turned off its sandbox. No sandbox-disabling options were supplied.

A separate folder prevents accidental mixing of game files and client updates. It cannot protect secrets from software with the same Android app permissions. You can check the interface without entering credentials. For account access with supported isolation, use a supported Steam installation. If you choose to continue on this experimental setup, keep sign-in and Steam Guard approval inside Valve's own interface. Never send anyone a QR image, code, password, cookie or full log.

## What to look for

1. **Updating Steam** — The small progress window downloads, extracts and installs the files. “Installing update” can stay on screen for several minutes. Let it restart itself. The first process can exit while the second is starting.
2. **Steam** — Check for readable account fields or a QR sign-in panel. A dark rectangle alone tells you only that a window exists. Avoid opening a second copy.
3. **Library** — If you sign in yourself, select **Library** and confirm that the page responds. You can use [Steam Mobile](https://store.steampowered.com/mobile) to scan a QR code displayed on a separate screen. Check the request details on your own device. Do not copy the QR code into another app.
4. **Games** — An **Install** button is normal in an empty prefix. The test client cannot see the other installations through its C drive. Leave those installations in place. Exit this client before using the existing game shortcuts. There is no need to redownload a game just to test the library.

## Reproduce the setup

These steps are for an existing [WinBox runtime](S25-RUNTIME.md) in Debian 12 ARM64. Use a single Debian terminal with Termux:X11 already open. Start with no Steam game or client running. Leave other desktop applications alone. Set aside at least 3 GiB for this client and its initial update. Steam can grow beyond that with later downloads.

**Once in Debian**, install the tools and create a private directory. The reference phone used private copies of Xephyr and osslsigncode. These commands use Debian packages. Stop on any error. If the folder already exists, skip creation and check your installation before continuing.

```bash
apt install xserver-xephyr xauth x11-utils curl ca-certificates unzip osslsigncode util-linux
t=/root/.local/opt/steam-arm64/windows-steam
umask 077
mkdir -p /root/.local/opt/steam-arm64
mkdir "$t" && mkdir "$t"/{downloads,home,logs,prefix,run,tmp,tools}
```

### Open the separate display

This example needs a free display `:84`. If it is in use, stop or choose a free number and change every matching display, socket, lock and wrapper reference together. Keep the main desktop running on `:1`. Reuse an existing test display instead of starting another. Never remove X11 sockets to free a number.

```bash
t=/root/.local/opt/steam-arm64/windows-steam
(
  set -eu
  umask 077
  cd "$t"
  test ! -e /tmp/.X11-unix/X84
  test ! -e /tmp/.X84-lock
  python3 - <<'PY'
import secrets, subprocess
subprocess.run(["xauth", "-f", "auth", "source", "-"],
               input="add :84 . " + secrets.token_hex(16) + "\n",
               text=True, check=True)
PY
  exec setsid -f Xephyr :84 -screen 1024x768 -title "Steam Windows | WinBox" \
    -nolisten tcp -no-host-grab -noreset -auth "$t/auth"
) </dev/null >"$t/logs/display.log" 2>&1
```

Wait for the new window. Verify it from the same Debian terminal.

```bash
DISPLAY=:84 XAUTHORITY="$t/auth" xdpyinfo | grep dimensions
```

Expected size is **1024x768**. If the test display fails, inspect the display log locally. Keep access controls enabled.

### Make a clean Wine folder

Save the following wrapper once. It uses its own home, settings, temporary files and C drive. The test omits controller and sound integration. The extra display is for the Steam window only.

```bash
(
  set -eu
  umask 077
  cd "$t"
  test ! -e tools/run
  cat >tools/run <<'RUN'
#!/bin/bash
set -eu
umask 077
ulimit -c 0
t=/root/.local/opt/steam-arm64/windows-steam
W=/root/.local/opt/winbox
cd "$t/prefix/drive_c/Steam"
exec env -i HOME="$t/home" USER=root LOGNAME=root PATH="$W/bin:$W/wine/bin:/usr/bin:/bin" \
  LANG=C.UTF-8 DISPLAY=:84 XAUTHORITY="$t/auth" XDG_RUNTIME_DIR="$t/run" TMPDIR="$t/tmp" TMP="$t/tmp" TEMP="$t/tmp" \
  WINEPREFIX="$t/prefix" DBUS_SESSION_BUS_ADDRESS="unix:path=$t/run/no-bus" PULSE_SERVER="unix:$t/run/no-pa" \
  VK_DRIVER_FILES="$W/compat.json" MESA_VK_WSI_DEBUG=sw \
  BOX64_LD_LIBRARY_PATH="$W/box/usr/lib/box64-x86_64-linux-gnu:$W/wine/lib/wine/x86_64-unix" \
  BOX64_MAXCPU=4 BOX64_DYNAREC_BIGBLOCK=1 \
  MESA_LOADER_DRIVER_OVERRIDE=zink GALLIUM_DRIVER=zink LIBGL_KOPPER_DRI2=1 \
  WINEDLLOVERRIDES='mscoree,mshtml,winemenubuilder.exe,winebus.sys,winebth.sys,wineusb.sys,winedbg.exe=;d3d8,d3d9,d3d10core,d3d11,dxgi=n,b' \
  DXVK_LOG_PATH="$t/logs" DXVK_CONFIG_FILE="$W/dxvk.conf" DXVK_NO_VR=1 \
  WINEDEBUG=-all,err+module BOX64_NORCFILES=1 BOX64_LOG=0 DXVK_LOG_LEVEL=warn \
  nice -n 8 "$W/bin/box64" "$W/wine/bin/wine" "$@"
RUN
  chmod 700 tools/run
  mkdir -p prefix/drive_c/Steam prefix/dosdevices
  ln -s ../drive_c prefix/dosdevices/c:
  tools/run wineboot.exe --init >logs/boot 2>&1
  test -s prefix/system.reg
  test "$(ls prefix/dosdevices)" = c:
  test "$(readlink prefix/dosdevices/c:)" = ../drive_c
  for arch in x64 x32; do
    dest=system32
    if [ "$arch" = x32 ]; then dest=syswow64; fi
    for dll in /root/.local/opt/winbox/dxvk-2.7.1/"$arch"/*.dll; do
      install -m 600 "$dll" "prefix/drive_c/windows/$dest/"
    done
  done
)
```

### Verify the Windows download

The test used the global x64 bootstrap package from [Valve's client manifest](https://client-update.steamstatic.com/steam_client_win64), build **1797911173**. The bootstrapper is the file that installs the rest of the client. The following commands check the exact package, executable and Valve signature before copying it into the new C drive. If a link expires or any check fails, stop and review the current release. Leave all checks in place.

```bash
(
  set -eu
  umask 077
  cd "$t/downloads"
  test ! -e ../prefix/drive_c/Steam/steam.exe
  curl -q --proto '=https' -fsS --max-filesize 15000000 \
    https://client-update.steamstatic.com/steam_win64_steamrow.zip.a25cd2e3913570e97c65d198cb7712ee3b465cc4 \
    -o bootstrap.zip
  echo '5deec57ef44849911e38ac2fb68e43e5bba13ac1c808ea163636699d38ea9692  bootstrap.zip' | sha256sum -c -
  unzip -p bootstrap.zip steam.exe >steam.exe
  echo 'd6af931b0289e8c7e818a08c8a0dbbe45c96fc945e9b89a6c13d36d1bce0266d  steam.exe' | sha256sum -c -
  osslsigncode verify -CAfile /etc/ssl/certs/ca-certificates.crt \
    -in steam.exe >../logs/client-sign 2>&1
  grep -m1 'Subject: .*CN=Valve Corp\.' ../logs/client-sign
  install -m 700 steam.exe ../prefix/drive_c/Steam/steam.exe
)
```

### Start and exit

Run this in **Debian** each time the separate display is open and the client is closed. The display and client start in separate sessions. A returning prompt is normal. Keep the Debian session open. Steam downloads its own updates after this initial verification. The pinned hashes apply only to the bootstrap files.

```bash
(
  set -eu
  umask 077
  cd /root/.local/opt/steam-arm64/windows-steam
  DISPLAY=:84 XAUTHORITY="$PWD/auth" xdpyinfo >/dev/null
  test "$(ls prefix/dosdevices)" = c:
  test "$(readlink prefix/dosdevices/c:)" = ../drive_c
  test -s prefix/drive_c/Steam/steam.exe
  setsid -f tools/run 'C:\Steam\steam.exe' </dev/null >logs/start 2>&1
)
```

**Next time** — If the outer window has closed, repeat [Open the separate display](#open-the-separate-display) and then **Start and exit**. Keep the existing prefix. Do not copy the bootstrapper over a newer client.

To close Steam, use **Steam → Exit** when available. If the interface is unresponsive, request a normal shutdown from a second Debian terminal. Wait for the client and its helpers to close before closing the outer display.

```bash
cd /root/.local/opt/steam-arm64/windows-steam &&
  tools/run 'C:\Steam\steam.exe' -shutdown
```

## Slow first update

An interrupted update on the S25 resumed from the cached packages. The installer reported a pending update and repeated extraction. To check for progress when **Installing update** looks stuck, run this twice in another Debian terminal, about 30 seconds apart. During extraction the count can rise. During installation it can fall as files reach their destinations. If it changes, let Steam work. The directory can disappear after installation.

```bash
pending=/root/.local/opt/steam-arm64/windows-steam/prefix/drive_c/Steam/package/tmp
if [ -d "$pending" ]; then
  find "$pending" -type f | wc -l
fi
```

## Troubleshooting

| Symptom | Next check |
| --- | --- |
| Black window during installation | Look at the latest update stage using the command below. Do not start a second updater. |
| Separate display closed during an update | Check that the old client has exited. Reopen the display and run the start command again. The updater can resume a pending update. Keep its package folder intact. |
| Steam window but no fields | Check whether SteamWebHelper has finished starting. A running process alone cannot confirm a usable page. |
| Desktop slows down | Check available memory. Use one client at a time and exit Steam normally before starting a game with Madeira Dock. |
| A sandbox fallback is reported | Stop and keep the browser protection enabled. Never use flags to disable it. |
| Exit code 78 in the Linux launcher | The Linux safety check is separate. Leave that launcher unchanged. |

**Debian** — This displays only updater milestones. Keep the rest of the logs private.

```bash
cd /root/.local/opt/steam-arm64/windows-steam
grep -Eo 'Downloading update \([0-9,]+ of [0-9,]+ KB\)|Download Complete|Extracting package|Found pending update|Applying update|Installing update|Update complete|Verification complete|Shutdown' \
  prefix/drive_c/Steam/logs/bootstrap_log.txt | tail -4
grep MemAvailable /proc/meminfo
```
