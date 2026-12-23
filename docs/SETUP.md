# Debian ARM64 setup

**New install?** Start with [Your first Windows game](FIRST-GAME.md). The [Galaxy S25 runtime recipe](S25-RUNTIME.md) is optional and available on main. The steps below describe the older v0.7.0 release and an existing runtime.

The release scripts target an existing Debian 12 ARM64 environment in Termux:X11. The reference setup uses display `:1` and a Debian login as PRoot's simulated root. The Android app itself is unprivileged. The scripts do not install Termux, Debian, a desktop, GPU drivers, Wine or Box64. Choose the component you need. The controller does not require the graphical Steam client.

## Obtain the source

```bash
git clone https://github.com/jeffreyrijnsburger/steam-arm64-termux.git
cd steam-arm64-termux
git switch --detach v0.7.0
```

Keep the checkout inside private Linux storage. The Android shared Downloads folder cannot preserve all required Linux modes and symbolic links. Use a new checkout if the destination already exists. The following commands assume the repository root as the working directory.

## Runtime contract

`/root/.local/opt/winbox` is the existing local Wine and Box64 integration. It is not a dependency installed by this repository. Check these files before running a game.

| Relative location | Purpose |
| --- | --- |
| `env.sh` | Trusted local shell configuration for the driver, DXVK, display, Wine and Box64. Review it before sourcing. |
| `bin/box64` | ARM64 executable capable of loading the x86-64 Wine runtime |
| `wine/bin/wine` | x86-64 Wine with WoW64 for 32-bit Windows programs |
| `prefix` | An initialized Wine prefix, including the desired DXVK libraries |
| `compat.json` | Vulkan ICD file for the device's Turnip driver |
| `lib/ld-linux-aarch64.so.1` and `lib/` | Compatible loader, glibc and Vulkan libraries for the optional hardware query |

The controller path expects `WINBOX_CONTROLLER=1` to enable the Wine SDL bus. The runtime environment must keep that bus enabled for the receiver. An installation with different paths or Wine drivers needs adaptation. The reference device used a private copy of SDL2 and Wine's SDL driver. The controller bridge has not been validated with generic Wine builds.

If the previously installed `winbox` command is present, check the device first.

```bash
winbox --info
winbox --test
winbox "/sdcard/Download/Example/Game.exe"
```

Expect the real GPU name in the Direct3D output. Extract the complete game directory and keep its supporting files together. Do not start untrusted executables. Wine is not a malware sandbox. For controller support use [WinBox Pad 2](../winbox-pad/README.md).

## Separate Wine prefixes

Start from an **idle, clean** reference prefix. The helper copies ordinary files including the registry. Never use a prefix with saved logins or personal files as the template. The helper ignores symbolic links and special files. It refuses to overwrite an existing destination. A runtime that relies on symlinked system components may need a dedicated prefix created separately.

```bash
python3 local/prepare-prefix.py games /root/.local/opt/winbox/prefix
python3 local/prepare-prefix.py cli /root/.local/opt/winbox/prefix
```

Run only the commands you need. Each copy needs its own disk space. The games copy has a `Z:` mapping to the Linux filesystem so WinBox can start trusted executables from an absolute path. The CLI copy maps only `C:`. These choices do not create isolated operating systems.

Test the games launcher independently of Steam.

```bash
local/winbox/launch waitforexitandrun "/sdcard/Download/Example/Game.exe"
```

It uses the version 2 controller if the private key and receiver are installed. For a test with the same game as the reference device, download the Windows x86 ZIP from [OpenTTD](https://www.openttd.org/downloads/openttd-releases/latest.html) and the [OpenGFX base graphics](https://www.openttd.org/downloads/opengfx-releases/latest.html). Verify the release checksums. Put the OpenGFX TAR in the game's `baseset` directory. The optional `local/openttd-winbox` shortcut expects the specific path `/root/.local/opt/steam-arm64/testgame/openttd-16.0-windows-win32/openttd.exe` and the compatibility tool link below. For other versions use the generic launcher with `-v win32-opengl -b 32bpp-simple`.

## SteamCMD

This route does not need SteamWebHelper. It downloads Valve's Windows x64 console seed into the prepared CLI prefix. It requires curl, unzip, sha256sum, CA certificates and osslsigncode. The bootstrap pins the package and executable hashes for build 1797452023 and verifies the Authenticode signature. It stops on a mismatch. A retired package needs a reviewed lock update.

```bash
local/steamcmd-bootstrap
local/steamcmd-winbox +quit
local/steamcmd-winbox
```

The first launch updates and may restart its own process. Allow it to finish. At the `Steam>` prompt, try the public metadata query below.

```text
login anonymous
app_info_print 1536610
quit
```

SteamCMD is not a full consumer Steam client. The anonymous account cannot download every title. A successful metadata query does not grant a license. Do not provide passwords on the shell command line. The launcher accepts no credential arguments.

## Experimental Windows x64 client

The [Windows Steam guide](WINDOWS-STEAM.md) covers a separate C drive, a private display, Valve signature verification and normal shutdown. The Windows experiment reuses the WinBox runtime. The following Linux commands are independent.

## Experimental ARM64 client

**On the reference Android device the secure startup check returns 78.** Do not remove the check to reach the login screen. Read [SECURITY.md](../SECURITY.md) first. Building source and running the offline checks do not require a Steam account.

Prerequisites include Bash, Python 3.11 or later, GCC, glibc development headers, curl, dpkg-deb, util-linux, X11 utilities and the appropriate ARM64 desktop libraries. The client uses private copies of three pinned Debian libraries. The initial download and later Valve updates can use several hundred megabytes. Keep several gigabytes free for the client and Wine prefixes.

```bash
local/build
local/check
local/test-loopback
local/steam-arm64 --status
```

For an initial research installation only, `local/bootstrap` creates the seed in an empty `/root/.local/opt/steam-arm64/client`. Its pinned manifest may expire. It stops on changed content. It does not install a complete desktop or perform a login. The self-updater is separate from the seed. The status command is read-only. The launcher checks the actual app UID, namespace creation and previous browser fallback before a graphical start. A passed preflight alone does not certify a browser.

Register the optional WinBox tool after preparing the games prefix. Keep the checkout in place so the link stays valid.

```bash
tools=/root/.local/opt/steam-arm64/client/compatibilitytools.d
mkdir -p "$tools"
ln -sT "$PWD/local/winbox" "$tools/WinBoxAdreno"
```

The tool accepts `run` and `waitforexitandrun` with a local executable. It cannot provide Steamworks authentication. The Steam tool registration and direct launch were tested on the reference installation. Launching from a logged-in library remains unverified.

## Desktop integration and recovery

Debian command links on the reference device point to `local/steam-arm64`, `local/steamcmd-winbox` and `local/openttd-winbox`. The Termux wrappers are separate from Debian. They expect a Debian container called `debian`, the Termux app prefix, and display `:1`. Review all absolute paths before using the example desktop files. Do not share the whole Termux temporary directory with a new session.

For a new install, create links only if the destination name is unused. Run the following in Debian.

```bash
mkdir -p "$HOME/.local/bin"
ln -sT "$PWD/local/steam-arm64" "$HOME/.local/bin/steam-arm64"
ln -sT "$PWD/local/steamcmd-winbox" "$HOME/.local/bin/steamcmd-winbox"
```

The Steam desktop entry expects the host script `local/steam-x11` under the name `steam-arm64-x11` in Termux's private `~/.local/bin`. Existing installations can keep using their command links. For rollback, close only the components you started, keep save data backed up and remove only links belonging to this checkout. Never delete X11 sockets, clear shared temporary storage or terminate the desktop.
