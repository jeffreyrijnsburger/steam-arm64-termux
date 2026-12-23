# Devil May Cry 5 on Galaxy S25 and Samsung DeX

The Windows x64 Steam build of **Devil May Cry 5** reached the title screen, options and loading screens on the Galaxy S25. The device used Termux:X11, Debian ARM64, Box64, Wine 11 WoW64, DXVK 2.7.1 and Turnip on Adreno 830. The public tools here add fullscreen presentation and prepare a local save restore for an existing installation. They do not download the game or sign in to Steam.

[First game guide](FIRST-GAME.md) · [Compatibility list](GAMES.md) · [Controller setup](../winbox-pad/README.md) · [Security](../SECURITY.md)

## Play on an already configured phone

1. **Back up progress before launching.** Open [Steam Cloud for DMC5](https://store.steampowered.com/account/remotestorageapp/?appid=601150) on a trusted device. Check the account and date. Download every original file into private storage. Keep an untouched copy outside Wine. See [Recover local progress](#recover-local-progress) if Steam reports no save.
2. Switch DeX to landscape. Maximize the Termux:X11 Android window on the intended monitor. The viewer can fill only the area Android assigns to X11.
3. On the reference phone, select **Games → Devil May Cry 5 (Steam)** in LXQt. The local shortcut is specific to that installation. On another phone use your configured, licensed Steam launcher. Wait for login, license verification and the game window. The intermediate 1280 × 720 Wine desktop can be visible during startup.
4. The viewer fills the desktop when the game window appears. **F11** toggles fullscreen. Closing the viewer returns to the underlying session. Keep the Xephyr window open until the game has exited.
5. For a controller, open **WinBox Pad 2 → Play → Choose controller**, select your gamepad and tap **Start controller**. Select **Settings → PlayStation symbols** for a DualSense if desired. The game receives Xbox-style input. Keep the Android panel active. Use **OSD off** to hide touch controls.
6. Confirm the expected progress in the game before playing. Exit through the game menu and wait for saving to finish. Keep the old backup until another launch confirms the save.

## What made startup work

SteamCMD installed the licensed Windows game, app `601150`, build `24901913`. The download was about 35.65 GB and Steam staged about 36.70 GB including shared prerequisites. Leave additional free space for updates. [Steam lists the current requirements](https://store.steampowered.com/app/601150/Devil_May_Cry_5/).

The reference setup used the same private Steam session as [DMC4 SE](DMC4SE.md) through [Madeira Dock](https://github.com/125hz/madeira-dock/tree/8c98616a68c45857c1b0fd1bc58268249b3aa3aa). It used Valve's original client library and verified the signed-in account and game entitlement. The separate graphical Steam experiment was not running. SteamCMD alone does not provide the running client this setup used.

A direct start through that client exited with `0xc0000005` before the game created a graphics window. Switching to DirectX 11 alone did not resolve it. The working launch passed Steam's command through Wine's 32-bit command processor. The game itself remained **64-bit**. Set this only in the launch options for DMC5, with the game closed. Save any existing options first.

```text
C:\windows\syswow64\cmd.exe /d /s /c "%command%"
```

In the game's `dmc5config.ini`, back up the original, then set `TargetPlatform=DirectX11` under `[Render]`. Keep other settings. The game may report a higher `Capability`. Confirm the actual device in the D3D11 log. The tested run selected feature level 11.0 on Turnip.

Apply these settings only to the DMC5 launcher, after loading your WinBox environment and before starting Wine.

```sh
export BOX64_NORCFILES=1 BOX64_MAXCPU=0
export BOX64_AVX=0 BOX64_DYNAREC_SAFEFLAGS=2
export BOX64_DYNAREC_STRONGMEM=1 BOX64_DYNAREC_BIGBLOCK=1
```

Earlier tests used fixed limits of four, six and eight. The launcher now uses [automatic CPU detection](GAMES.md#cpu-access-on-dex). Android can give the process fewer cores. The S25 reported eight online CPUs while its background group allowed only CPUs 0, 1, 4 and 5 during one launch. Neither the setting nor a thread count proves that the game uses all eight cores. No comparative frame rate measurement was made.

To see the current allowance from Debian, find the game's PID with `ps -Ao pid,comm | grep -i DevilMayCry` and substitute that number for `PID` in `grep Cpus_allowed_list /proc/PID/status`. Check again with Termux in the foreground. Leave Android scheduling and system services intact.

## Sound on DeX

Choose your headset or speaker in Android before launching. The fullscreen viewer handles video. Wine sends the game's sound directly to a private Android audio output.

On the S25, the old private sockets stopped responding. The replacement AAudio server ran at 48 kHz stereo with `no_close_hack=1` and the Android 64-bit linker. The game opened its own unmuted stream and the output monitor showed nonzero samples on repeated checks. The physical headset still needs a listening check. This test changed several settings together, so it does not isolate a single cause.

For an existing custom **Bash** launcher, complete the [one-time setup](AUDIO.md) first. Insert these lines after sourcing WinBox's `env.sh` and before starting Wine. Adjust the checkout path. Replace any previous game-specific PulseAudio overrides so they cannot overwrite the selected endpoint.

```bash
export WINBOX_AAUDIO=compat
source /root/steam-arm64-termux/local/audio/select || exit 1
```

The reference shortcut uses these settings on its next start. To undo the change in your own launcher, restore its previous audio lines. See [check the active game stream](AUDIO.md#check-the-active-game-stream) for diagnosis.

## If the menu has sound but a video crashes

On the S25, Wine reported `winegstreamer: failed to create decodebin` immediately before a page fault. If you see this message, check the video decoder separately from the audio output. A working title screen alone cannot confirm movie playback.

1. In Debian, use the same environment as the game launcher. Run `gst-inspect-1.0 decodebin`. If the command is missing, it comes from `gstreamer1.0-tools`. If the command runs but cannot find the element, check `gstreamer1.0-plugins-base`.
2. This Box64 setup uses native Debian **ARM64** GStreamer libraries. The test used matching Debian packages for the base, good, ugly and libav plugins, including libavfilter and its dependencies. Use trusted Debian packages for your distribution. Keep any private plugin path and registry settings local to the game launcher.
3. Check the decoder for the format you need. For example, run `gst-inspect-1.0 avdec_wmv3` for Windows Media Video or `gst-inspect-1.0 avdec_h264` for H.264. If a plugin is missing, check its shared library dependencies in the same environment.
4. Save and close the game before changing its launcher. Restart and try the same movie again. Keep the desktop and audio services running.

With a private plugin directory, the game reached its menu with sound. These short tests also passed with the WinBox runtime. They use generated test data and discard the output, so the audio test is silent.

```bash
gst-launch-1.0 -q videotestsrc num-buffers=4 ! video/x-raw,width=160,height=96 ! avenc_wmv2 ! decodebin ! videoconvert ! fakesink
gst-launch-1.0 -q audiotestsrc num-buffers=8 ! audioconvert ! avenc_wmav2 ! decodebin ! audioconvert ! fakesink
```

The specific in-game movie that preceded the crash still needs a playback test.

## Build the fullscreen viewer

For the same viewer with Frontier, see [Elite fullscreen on DeX](ELITE.md#fullscreen-on-samsung-dex).

Run the following from the repository root in Debian. The build needs a C compiler, X11 and Xrender headers, X11 protocol headers and the XComposite, XDamage and XTest libraries. The watcher needs Python 3 and `xwininfo`. The host X server must support Composite, DAMAGE and RENDER. The private server needs XTEST.

```sh
local/dmc5/build
```

Start the game through your normal launcher. This example assumes the LXQt desktop is `:1`, the game's dedicated Xephyr display is `:80` and its private X authority file is already available. Replace the example path with the absolute path used by your launcher. Never publish that file.

```sh
DISPLAY=:1 python3 -IB local/dmc5/watch.py :80 /absolute/path/to/xe.auth
```

In DMC5 mode the watcher accepts `:80` through `:89` and looks for one host Xephyr window titled `DMC5 | WinBox` and one guest `Devil May Cry 5` window with class `devilmaycry5.exe`. Use a dedicated authenticated server. It refuses ambiguous matches and public or linked authority files. It does not start or reset either X server. A launcher may supply an open pipe on standard input and close it when the session ends.

The viewer scales the game rectangle to the entire desktop, including after a DeX resize. A different aspect ratio stretches the image. Choose a 16:9 DeX resolution for undistorted 16:9 output. Keyboard and pointer events go to the private game display. Gamepad input still uses WinBox Pad. On the reference device, a 960 × 540 game window and a later 1280 × 720 window both filled the desktop. X11 reported the fullscreen window at the origin at 2088 × 765 and 2088 × 990.

## Recover local progress

[Capcom's FAQ](https://steamcommunity.com/app/601150/discussions/0/1839063537789550470/) identifies the Steam save location. In the **active playing client** look under `userdata/<account>/601150/remote/win64_save/`. SteamCMD and the playing client can have separate userdata folders. Keep all account identifiers and saves private.

On the test phone the three original files were present, but Steam had no matching local index. The game asked to create new data. **Stop at that prompt** if you have progress to preserve. Back up the entire local `601150` folder, including `remotecache.vdf` if present, and obtain an independent copy of the cloud files first. Avoid starting another synced device during recovery.

The included [helper](../local/dmc5/prepare_saves.py) supports one specific layout. It needs a complete, matching local index from the same account with no recorded remote timestamps. It cannot build one from nothing. If no such index exists, use a supported Steam client to recover progress first. Do not initialize a blank save on a synced account to create an index.

1. Close DMC5 and its Steam session. Make a separate private working directory **outside** Steam. Copy the complete current `601150` folder into it. Keep another untouched rollback copy.
2. Put copies of the three original files in a sibling folder named `backup`. The exact names are `data00-1.bin`, `data000.bin` and `data003Slot.bin`. A browser may prefix each name with `win64_save_`. Remove that prefix only on the working copies. Stop if your file list differs.
3. Run this from the repository root. Change the path to your private working directory.

```sh
umask 077
work="$HOME/dmc5-recovery"
mkdir -p "$work/prepared"
python3 -IB local/dmc5/prepare_saves.py \
    "$work/601150" "$work/backup" "$work/prepared/601150"
```

4. Proceed only after the helper reports three verified files. It checks the source index and prepares a fresh output folder with updated local sizes, file digests and timestamps. It leaves both inputs untouched and makes no network requests.
5. With Steam still closed, move the active `601150` folder to a separate private backup location. Copy the prepared `601150` folder into its place. Start the game with the same account. If it asks to create data or shows unexpected progress, exit without accepting, close Steam and restore the previous folder.

The restored files on the test phone survived startup and the game passed the missing-save prompt. The exact mission and automatic cloud uploads remain unverified. Keep independent copies. A successful local restore does not confirm two-way Steam Cloud sync.
