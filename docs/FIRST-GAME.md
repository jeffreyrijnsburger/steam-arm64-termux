# Your first Windows game on a Galaxy S25

**Goal** — Open the Windows version of OpenTTD in a window on your phone or Samsung DeX. Then try your controller, touch controls and audio. You can do all of this without a Steam account.

| Where are you starting? | Go to |
| --- | --- |
| New phone or empty Termux | [1. Install the Android apps](#1-install-the-android-apps) |
| LXQt desktop already open | [3. Open Debian](#3-open-debian) |
| WinBox already works in Debian | [4. Get the project](#4-get-the-project), then skip the runtime install |
| Game already works, need a controller | [7. Connect a controller](#7-connect-a-controller) |
| Looking for DMC4 SE, DMC5, Elite or Steam | [9. Understand the Steam options](#9-understand-the-steam-options) |

**What you need** — The tested setup uses a Snapdragon Galaxy S25 with Adreno 830, Android, Termux:X11, Debian 12 ARM64 and LXQt. A keyboard and mouse make setup easier. DeX and a physical controller are optional. Allow several gigabytes for Debian and its packages, then keep at least 4 GiB free for WinBox plus space for your games. Use Wi-Fi if data is limited.

**Read the label above each block.** Termux is the Android terminal. Debian is a Linux environment you open inside it. Termux runs `pkg` commands. Debian runs `apt` commands and all the game scripts. If you see `Steam>`, type `quit` first. Copy one block at a time and stop at the first error. On a working setup, skip steps you already completed.

## 1. Install the Android apps

1. Install [Termux](https://github.com/termux/termux-app#installation) from its official GitHub releases or F-Droid. Open it once and let setup finish. Keep an existing installation and its data.
2. Install the standard `termux-x11-default-release.apk` from the [Termux:X11 nightly release](https://github.com/termux/termux-x11/releases/tag/nightly). This app displays the desktop. It also needs the companion package below. Keep Android security checks enabled.
3. In **Termux**, run the following. Read any package prompts before accepting them.

```bash
pkg update
pkg install x11-repo
pkg install termux-x11-nightly lxqt openbox dbus pulseaudio proot-distro
```

This guide uses [PRoot Distro](https://github.com/termux/proot-distro) 5.x with `--shared-x11`, as on the reference phone. You do not need Android root, an unlocked bootloader or shared storage permission for this example.

## 2. Start the desktop

**Termux, only if the desktop is closed.** Run this in the first terminal session.

```bash
termux-x11 :1 -xstartup "dbus-launch --exit-with-session startlxqt"
```

Open **Termux:X11** on the phone or DeX. Choose **Openbox** if LXQt asks for a window manager. Wait for the desktop and taskbar. The number `:1` identifies this screen.

Leave the first session running. In Termux, swipe in from the left edge and tap **New session**. Use that second terminal for the rest of the guide. If a keyboard is attached, you can switch between apps with Alt+Tab.

## 3. Open Debian

**Termux.** Check which environments you already have.

```bash
proot-distro list
```

If there is no installed environment named `debian`, create it once. Bookworm is Debian 12.

```bash
proot-distro install debian:bookworm --name debian
```

**Termux, each time you want to enter Debian.** This shares the X11 connection and forwards the display authorization file when present. If your working desktop uses another display, substitute its number.

```bash
export DISPLAY=:1
args=(--shared-x11 --work-dir /root --env "DISPLAY=$DISPLAY")
auth=${XAUTHORITY:-$HOME/.Xauthority}
if [ -r "$auth" ]; then
    args+=(--bind "$auth:/mnt/winbox-xauthority" --env XAUTHORITY=/mnt/winbox-xauthority)
fi
proot-distro login "${args[@]}" debian
```

**Debian.** Check where you landed.

```bash
cat /etc/debian_version
dpkg --print-architecture
echo "$HOME $DISPLAY"
df -h /root
```

Expect **12.x**, **arm64** and **/root :1**. The root account is simulated inside Debian. If you have another Debian version, leave it in place. The runtime below targets Bookworm.

**Debian, once.** Install tools, graphics libraries, sound utilities and controller build requirements.

```bash
apt update
apt install ca-certificates curl git python3 unzip xz-utils build-essential pkg-config patchelf \
  x11-utils xauth libgl1 libgl1-mesa-dri libvulkan1 libx11-xcb1 libxcb-dri3-0 \
  libxcb-present0 libxcb-randr0 libxcb-sync1 libxcb-xfixes0 libxshmfence1 \
  libxcomposite1 libxinerama1 libxcursor1 libxi6 libxrandr2 libxrender1 libxxf86vm1 \
  libasound2 libpulse0 pulseaudio-utils libglib2.0-bin util-linux libsdl2-dev libssl-dev fonts-dejavu-core
xdpyinfo | grep dimensions
```

**Checkpoint** — You should see your screen dimensions in pixels. If you see “unable to open display”, check the first session, open Termux:X11 and verify the display number. Leave the desktop running. Never delete its sockets or disable X access controls.

## 4. Get the project

**Debian, once.** Use a private Linux folder. The Android Downloads folder cannot preserve all the permissions and links the launcher needs.

```bash
cd /root
git clone --depth 1 --branch main https://github.com/jeffreyrijnsburger/steam-arm64-termux.git
cd /root/steam-arm64-termux
git rev-parse --short HEAD
```

Keep the short revision for support. If you already have a checkout, use its folder and check your local changes first. This guide follows the protected `main` branch. The older v0.7.0 source archive predates this guide.

**Choose one path.**

- **Fresh Galaxy S25** — Follow [Set up WinBox](S25-RUNTIME.md) once. This optional example downloads and checks five components, then prepares a clean Windows folder. Return here when you see **Template ready**.
- **Existing WinBox** — Check the [runtime requirements](SETUP.md#runtime-contract). Keep your existing installation. Skip to step 6 if you already have the games prefix.

## 5. Prepare the games folder

A Wine **prefix** is a folder that holds a Windows C drive and settings. The following command makes a separate copy for games. Start from a clean, idle template without personal files or saved logins. Wine can see your Linux files. Only open programs you trust.

**Debian, once.** Close any program using the template normally first.

```bash
cd /root/steam-arm64-termux
python3 local/prepare-prefix.py games /root/.local/opt/winbox/prefix
```

**Checkpoint** — The command prints `/root/.local/opt/steam-arm64/games/prefix`. An “Existing prefix” message means the tool left your folder alone. Keep your saves and continue if you already use that prefix.

## 6. Open your first game

This example uses [OpenTTD](https://www.openttd.org/) for Windows and the OpenGFX graphics pack. It tests the 32-bit Windows route with a keyboard and mouse. You can reach the menu without an account. The example skips audio. You can try your own trusted game afterwards.

**Debian, once.** The block creates a new folder. It exits the block on error and refuses to replace an earlier test. Both ZIP files must pass verification before extraction.

```bash
(
  set -eu
  umask 077
  mkdir /root/first-game
  cd /root/first-game
  curl -q --proto '=https' --proto-redir '=https' -fLsS \
    https://cdn.openttd.org/openttd-releases/16.0/openttd-16.0-windows-win32.zip -o win.zip
  curl -q --proto '=https' --proto-redir '=https' -fLsS \
    https://cdn.openttd.org/opengfx-releases/8.0/opengfx-8.0-all.zip -o gfx.zip
  echo 'c4eab2999a3a2216cdb0a9bb0194dbe46d21a90ef59a241d533b50517d438d02  win.zip' | sha256sum -c -
  echo '43a0c1dabf39cb865394f3a6cc36d4da5c10ecfaaf55652043104806810903be  gfx.zip' | sha256sum -c -
  unzip -q win.zip
  unzip -q gfx.zip -d openttd-16.0-windows-win32/baseset
)
```

**Debian, every time you want to play.** Leave the OpenGFX TAR file intact. Start the game once and give Wine time to open a window in Termux:X11.

```bash
cd /root/steam-arm64-termux
local/winbox/launch waitforexitandrun /root/first-game/openttd-16.0-windows-win32/openttd.exe \
  -r 640x480 -v win32-opengl -b 32bpp-simple -s null -m null
```

**Checkpoint** — You should see the OpenTTD title and **New Game**. You can decline the optional survey. Choose **Quit** to return to the terminal. If the graphics are unreadable, exit the game and retry with `-v win32` in place of `-v win32-opengl`.

**Your own game.** Extract the whole game folder into private storage. Replace the quoted example path with your actual Windows executable. Keep the quotes around paths with spaces. Omit the OpenTTD options. Try a windowed mode first.

```bash
cd /root/steam-arm64-termux
local/winbox/launch waitforexitandrun "/root/Games/Example Game/Game.exe"
```

For a Direct3D game, look in `/root/.local/opt/steam-arm64/games/logs` for a DXVK log mentioning the Adreno GPU. The OpenGL example above uses a different graphics path. See [step 9](#9-understand-the-steam-options) for titles that require Steam.

## 7. Connect a controller

The controller has two halves. **WinBox Pad 2** is the Android app that sends the buttons. The **receiver** runs with the game in Debian. The same setup works with touch controls, one USB gamepad or one Bluetooth gamepad.

1. **Android** — Download [WinBox Pad 2.7.0 and SHA256SUMS](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.9.0). Follow the [file and signing certificate checks](RELEASE.md#verify-the-public-android-package) before installing the APK. Keep Play Protect enabled. The app starts in English. Choose **Settings → Language → Nederlands** if you prefer Dutch.
2. **Android** — Connect a USB gamepad or pair one in Android Bluetooth settings. Leave your DeX keyboard connected. You can select your gamepad after pairing WinBox. Touch-only users can skip the hardware step.
3. **Debian** — Exit the previous game normally. From the project folder run the commands below. The second prints a private 32-character code in this terminal. Keep it off screenshots and out of chat. If you already paired this receiver, skip the second command.

```bash
cd /root/steam-arm64-termux
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

4. **Android** — Open **Play**. If **Start controller** is visible, pairing is already saved. Otherwise tap **Paste code** or type the code, then tap **Pair**. Clear any clipboard history afterwards. Tap **Choose controller**, select your gamepad and move a stick. The drawing should respond. For touch only, skip the controller picker.
5. **Debian** — Run the test below. It uses the WinBox template, so prepare your games copy first. A Wine controller window should open.

```bash
winbox-pad/run --test
```

6. **Android or DeX** — Tap **Start controller** inside the app. No Quick Settings shortcut is required. Keep the small panel in front. **Connected** means the receiver replied. Confirm a button and both sticks move in Wine. Try **OSD** for on-screen buttons. **OSD off** hides them while the physical pad stays active.
7. Tap **Stop**, close the Wine test normally and open your own game with the step 6 launcher. It detects the built receiver and pairing file automatically. Tap **Start controller** again. If moving the stick types in a terminal, bring the game forward and give the Android panel focus again.

**DualSense tip** — Choose **Settings → PlayStation symbols**. Games may still show Xbox prompts. Cross is A, Circle is B, Square is X and Triangle is Y. Try **Settings → Test vibration** first. Then enable **Controller vibration** and the game's own vibration setting. [More controls and pairing help](../winbox-pad/README.md#english) · [Linux PPSSPP](PPSSPP.md)

## 8. Pick the sound output

Select the speaker or USB headset in Android's media output picker and check media volume before starting the game. The OpenTTD example deliberately uses `-s null -m null`. Use a game with audio content for this check.

If normal sound is missing, the [private AAudio option](AUDIO.md) needs the native LXQt session on `:1` and an existing private Termux PulseAudio cookie. **Debian, once** for a new audio setup only, run the following.

```bash
cd /root/steam-arm64-termux
python3 -IB local/audio/route.py --setup
```

**Debian, when playing with private audio.** The check should print `output` or `spare`. Replace the example path. If the check fails, follow the [audio guide](AUDIO.md) or leave off `WINBOX_AAUDIO=1` to return to the normal route.

```bash
python3 -IB local/audio/route.py
WINBOX_AAUDIO=1 local/winbox/launch waitforexitandrun "/root/Games/Example Game/Game.exe"
```

**Sound worked once and disappeared after restarting the game?** Save and exit the game. Follow [the compatibility steps](AUDIO.md#if-a-game-loses-sound-after-a-restart) to try `WINBOX_AAUDIO=compat` on 64-bit Termux. Keep the desktop running and leave existing sockets alone.

## 9. Understand the Steam options

**A Steam game can require a running, signed-in Steam client even when you have its EXE.** The launcher above handles Windows and graphics. Steam still decides whether your account owns a game. No extra Proton layer is needed for the standalone example.

| Your goal | What is available |
| --- | --- |
| Check public Steam information | [SteamCMD](SETUP.md#steamcmd) uses a separate command-line environment. Try the anonymous query first. A download alone may leave a game unable to start. |
| Play Devil May Cry 4 Special Edition | The [DMC4 SE report](DMC4SE.md) covers a licensed installation, the private Steam session, window settings and fullscreen viewer. The normal EXE alone returned error 53 on the reference phone. |
| Play Devil May Cry 5 | Back up your progress first. The [DMC5 guide](DMC5.md) explains the 64-bit launch, DirectX 11, DeX fullscreen and how to restore a local save. |
| Play Elite Dangerous | The [Elite guide](ELITE.md) covers a licensed installation, the Frontier launcher, Wi-Fi and the **Training**-only symptom. Check the game connection before changing a router. |
| Try the Windows Steam interface | [Open the Windows client guide](WINDOWS-STEAM.md). Use a separate C drive. Read the [account precautions](WINDOWS-STEAM.md#before-you-use-an-account) first. |
| Check the Linux Steam interface | [Compare both clients](ARCHITECTURE.md#graphical-steam-on-the-galaxy-s25). The Linux launcher blocks startup on the S25 after a recorded browser sandbox fallback. Leave the check enabled. |

The S25 game reports used Madeira Dock with a compatible Valve library and private launchers. **Those LXQt menu entries and the licensed Steam setup are separate from this guide.** The public checkout contains neither the games nor ready-to-use account sessions. Never paste passwords, Steam Guard codes, QR images or controller pairing codes into GitHub.

### If the Windows Steam window is already open

Switch to **Steam Windows | WinBox** in Termux:X11. Wait for the updater to finish. A blank background can appear while it restarts. Look for actual sign-in controls. See [what to look for](WINDOWS-STEAM.md#what-to-look-for) before you continue. Keep your existing game folders separate.

### Optional SteamCMD check

Skip this section if you only want a standalone game. For a fresh, **unused** WinBox template, run this in **Debian** before opening the controller test. It creates a separate copy for SteamCMD. If that copy already exists, skip preparation and use the [SteamCMD guide](SETUP.md#steamcmd). Never copy a prefix with saved logins.

```bash
cd /root/steam-arm64-termux
apt install osslsigncode
python3 local/prepare-prefix.py cli /root/.local/opt/winbox/prefix
local/steamcmd-bootstrap
local/steamcmd-winbox +quit
local/steamcmd-winbox
```

Let the first update finish. At the **Steam> prompt** enter these lines individually.

```text
login anonymous
app_info_print 1536610
quit
```

Look for OpenTTD metadata. Anonymous access is limited. If package verification fails, stop and check the pinned version. Leave account passwords out of commands.

## Coming back tomorrow

1. Open Termux:X11. If the desktop is closed, repeat step 2.
2. In Termux, repeat only the Debian login block in step 3. If you already have a Debian shell open, use it.
3. Run the step 6 launch command, then **Start controller**. Keep the existing pairing.
4. Save, exit the game normally and stop the controller. Type `exit` in the Debian shell when finished. Leave the desktop session alone.

## Quick fixes

| What you see | First thing to try |
| --- | --- |
| `pkg` or `apt` cannot be found | Check which terminal the step asks for. Termux uses `pkg`. Debian uses `apt`. |
| No launch window | Check `xdpyinfo` in Debian. Allow the first start to finish before launching again. |
| Waiting for game or Reconnecting | Start one receiver, keep the panel focused and check that you built it in the same project folder. Keep the saved code. |
| Installation stops after a checksum failure | Stop and check the release source. Never skip the check or substitute a random mirror. |
| Low storage | Back up saves first. Review the input folder from setup and the downloaded ZIPs. Keep the active runtime, extracted game and prefixes. |
| Steam exits with code 78 | The Linux browser safety check blocked startup. Leave it enabled. Standalone games work independently. |

[More troubleshooting](TROUBLESHOOTING.md) · [Working games](GAMES.md) · [Security and privacy](../SECURITY.md)
