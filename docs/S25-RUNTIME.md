# Set up WinBox on a Galaxy S25

[First game guide](FIRST-GAME.md) · [What the launcher expects](SETUP.md#runtime-contract) · [Security](../SECURITY.md)

Use this optional example **only for a fresh setup** on the Snapdragon Galaxy S25 with Adreno 830. It targets Debian 12 ARM64 in Termux, 4 KiB pages and the Android KGSL graphics device. An existing WinBox installation can skip this page. The script checks the architecture, page size and device file. **Check the phone model yourself.** Other Adreno devices, Mali, Exynos and other Debian versions have not been tested with this recipe.

WinBox here means a private folder with everything Wine needs to open a Windows program. No Windows installation or product key is involved. You do not need Android root.

## Before you start

Complete the desktop, Debian and Git steps in the [first game guide](FIRST-GAME.md). Keep at least 4 GiB free before starting, plus space for your games. Use a reliable connection. The five downloads total about 155 MB. Keep Termux running and let the first Wine window finish.

**Read the [example script](examples/s25-runtime.sh) first.** It runs third-party software with Termux's access to your files. Wine maps the Linux filesystem as drive `Z:`. A matching SHA-256 digest confirms the selected download. It cannot certify that a program is safe. Skip this step if you do not trust these sources.

| Download | Why it is used |
| --- | --- |
| [Box64 SD Oryon 0.4.5](https://github.com/ryanfortner/box64-debs/tree/dd54b111f5866ae7b694ef281b6a356b4998a9d5/debian) | Translates x86-64 code on this phone. The package is extracted privately. |
| [Kron4ek Wine 11.0 WoW64](https://github.com/Kron4ek/Wine-Builds/releases/tag/11.0) | Runs 32-bit and 64-bit Windows programs. |
| [DXVK 2.7.1](https://github.com/doitsujin/dxvk/releases/tag/v2.7.1) | Converts supported Direct3D calls to Vulkan. |
| [Mesa Turnip for Android](https://github.com/lfdevs/mesa-for-android-container/releases/tag/mesa-27.0.0-devel-20261129-r1) | Provides the Vulkan driver for the Adreno GPU. |
| [PPSSPP 1.20.4 ARM64 AppImage](https://github.com/hrydgard/ppsspp/releases/tag/v1.20.4) | Its extractor supplies eight matching ARM64 libraries, including the newer glibc loader. The emulator does not run with the game. |

## Run once in Debian

Use the repository directory. The script refuses an existing `~/.local/opt/winbox`, including a symbolic link. Never run this script from native Termux.

```bash
cd /root/steam-arm64-termux
bash docs/examples/s25-runtime.sh
```

Look for five `OK` results, the Box64 version and **Template ready**. You can then [prepare your games folder](FIRST-GAME.md#5-prepare-the-games-folder). The example creates the runtime and a Wine template. It leaves the desktop, existing game prefixes, Android controller app and Steam accounts alone.

## What changes locally

- The script creates a private input folder and an independent WinBox folder. It puts a newer loader and libraries on a private copy of Box64. Debian keeps its original libraries.
- A small helper linked only to Box64 falls back to readable memory without execute permission when Android denies executable file pages. Box64 reads guest instructions as data.
- The two private Wine files use a server directory under `/run`. A copy of Turnip hides the present-wait extensions that caused a frozen window on this combination. The script requires the expected number of matches before changing those files. The original extracted graphics library remains available.
- Wine initializes a clean C drive. The script sets the SDL controller options, waits for that Wine server and copies the matching DXVK files into both Windows system directories. The game launcher selects controller support when paired.
- The helper installs no desktop shortcuts, system services, Steam clients or games. You can run all examples from Debian without a global `winbox` command.

## What was checked

On the Galaxy S25, a fresh private home inside an existing Debian 12 installation downloaded and verified all five files, built the runtime and produced a clean template. The test redirected the game launcher and prefix copier to that home. Both 32-bit and 64-bit Direct3D 11 pixel checks passed on Adreno 830. A 15-frame window test passed. The Windows OpenTTD 16.0 menu appeared with OpenGFX 8.0 and the game quit normally.

A separate 150-second XInput check with a temporary pairing key received simulated A, right trigger and left stick changes, including after two minutes. The test display closed during that check. The console reader continued to return input and exited successfully. This was a controller protocol test. A factory-reset Android installation, a new physical controller pairing and audible sound were outside this run.

## If it stops

| What you see | What to do |
| --- | --- |
| Download error or checksum mismatch | Stop. Check the URL, version and publisher. Keep verification enabled. A retired file needs a reviewed update. |
| Already exists | Check whether this is a working installation. Keep your saves. Never replace the folder just to repeat a guide. |
| No display | Return to the Debian display check. Keep the existing desktop running. |
| Setup ends before “Template ready” | Read the last lines of `~/.local/opt/winbox/logs/init.log` locally if it exists. Confirm free space and the required packages. Keep a partial installation separate from your games. |
| Wrong device or page size | Stop here. See the [runtime requirements](SETUP.md#runtime-contract) for porting to another setup. |

If a **new, unused** setup failed after creating WinBox, wait for that setup to finish. Use the file manager to rename only that incomplete folder to a new unused name before retrying. Do not move an active runtime. Once a test game works, you may discard only the private `s25-inputs.…` directory printed by that run. Keep `winbox`, your game folders and your saves.
