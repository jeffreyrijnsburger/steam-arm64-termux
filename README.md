# Steam ARM64 for Termux · Adreno and WinBox Pad

[Working games on Galaxy S25](docs/GAMES.md) · [WinBox Pad 2](winbox-pad/README.md) · [How it works](docs/ARCHITECTURE.md) · [Security](SECURITY.md)

This community fork explores two ways to play Windows games on an ARM64 Android device. The first runs a trusted Windows executable through Box64, Wine and the Adreno GPU. The second connects Valve's Linux ARM64 Steam client to the same runtime. WinBox Pad 2 turns one Android gamepad into a virtual controller for Wine.

**Start with the standalone game or the controller.** The Steam connection repair reached the sign-in window, but Steam disabled Chromium isolation after a crash. This fork blocks graphical startup on the tested phone. A separate Windows Steam client hosted by Madeira Dock reached the [Devil May Cry 4 SE menu](docs/DMC4SE.md). The new fullscreen viewer supports existing installations. Proton remains untested. This is an experimental integration for an existing setup. It is independent of Valve.

<img src="docs/winbox-pad.svg" alt="WinBox Pad controller" width="80" align="right"/>

**[Download WinBox Pad 2.5.0](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/download/v0.7.0/WinBox-Pad-2.5.0.apk)** · [Verify the APK](docs/RELEASE.md)

WinBox Pad starts in **English**. Select **Nederlands** at the top to switch languages. The app remembers your choice. Install the update over a version signed with the same certificate to keep your pairing and controller settings.

### Working games on the Samsung Galaxy S25

[Devil May Cry 4 Special Edition](docs/DMC4SE.md) and [Elite Dangerous](docs/ELITE.md) ran in Termux:X11 on Samsung DeX. Open **Working games** in the app or see [the game list, limitations and both controller previews](docs/GAMES.md).

[![Xbox touch controls over a fictional action scene](docs/images/dmc4se-mockup.jpg)](docs/GAMES.md)

*Fictional mock-up with simulated inputs and an AI-generated background.*

Choose **Start controller** and tap **OSD** for touch controls. Turn on **PlayStation symbols** for the DualSense layout. **OSD off** hides touch controls and keeps physical input active. **Controller vibration** is opt-in. Use **Test vibration** to check the controller. [Setup and controls](winbox-pad/README.md#english).

[Optional Android audio](docs/AUDIO.md) · [Test Xbox input for 150 seconds](winbox-pad/README.md#32-bit-xbox-input-check)

Use [WinBox Pad 2 with PPSSPP](docs/PPSSPP.md) for a Bluetooth or USB controller on the Linux SDL2 emulator. The guide covers Debian audio and switching back to Windows games.

## What changes in this fork?

| Problem | Original port | What this fork does and why |
| --- | --- | --- |
| Running a Linux Steam client on Android | Uses a native Termux glibc runtime, compatibility shims and Hangover-related components. | Reuses an existing Debian ARM64 PRoot session. It compiles the necessary shims from source and keeps the Steam home, libraries and temporary files separate. |
| Steam says “Unexpected Transport Error” | The bundled diagnostic helper finds a network process and prints a fixed destination port. | Records actual loopback connections made by the Steam browser network service. It verifies the open socket, process ancestry, executable and UID before returning either port. This restored both local connections on the reference device. |
| Steam aborts during startup | The port includes a replacement for the missing Linux robust-list operation. | Builds that component locally. The kernel probe returned `ENOSYS` without it. The shim supplies the thread-local list Steam expects. |
| Loading Vulkan on Debian 12 | The original launcher uses software rendering for the client. | Runs Steam's GPU query with the WinBox glibc loader. The query saw the Adreno 830. Games use DXVK or OpenGL through Zink and Turnip. Browser rendering is a separate path. |
| Software sources and login safety | Some upstream scripts trust an extra package source, skip file verification or disable the browser sandbox. | Disables those installation and launch entry points. The Debian path pins the initial Valve downloads, keeps client verification enabled and stops if namespace checks fail or a past sandbox fallback is detected. |
| Windows games and controllers | Offers its own compatibility tools and Steamworks bridge. | Adds a WinBox launch tool for local Windows programs and a separately paired Android sender. The fork does not enable the upstream account bridge. Games requiring Steamworks, DRM or anti-cheat may fail. |

The initial experiments used [upstream v0.1.5](https://github.com/moio9/steam-arm64-termux/releases/tag/v0.1.5). The published changes are based on [upstream main at 9782c51](https://github.com/moio9/steam-arm64-termux/commit/9782c5154cf6217661b05bed30b160556f8c7885). [UPSTREAM.md](UPSTREAM.md) preserves the original notes for comparison. Its installation instructions describe a different runtime.

## Choose a starting point

| Your goal | Start here |
| --- | --- |
| Use touch, USB or Bluetooth controls | Read the [pairing and build guide](winbox-pad/README.md). Install the [signed Android APK](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.7.0) **and** build its Linux receiver. |
| Run a local Windows game | Follow the [Debian and WinBox guide](docs/SETUP.md). The runtime is a prerequisite. It is not included in the repository. |
| Check the Steam connection | Run `local/steam-arm64 --status` from the configured Debian environment. Exit 78 means the security check refused startup. |
| Check Steam metadata without a web UI | Use [SteamCMD](docs/SETUP.md#steamcmd). Anonymous access has limited entitlements. |
| Review the implementation | See the [architecture and test evidence](docs/ARCHITECTURE.md), [troubleshooting](docs/TROUBLESHOOTING.md) and [release process](docs/RELEASE.md). |

## What has been tested?

- **Elite Dangerous** — The [Android Wi-Fi guide](docs/ELITE.md) covers the private route fix that made Solo Play and Open Play available on the reference device. Flight performance remains untested.

- **Graphics** — 32-bit and 64-bit Windows Direct3D 11 probes and a windowed test selected the Adreno 830. The standalone 32-bit Windows version of OpenTTD 16.0 displayed a readable menu using OpenGL. Early runs terminated unexpectedly. This is a startup test, not a long gameplay benchmark.
- **Controller** — Simulated buttons, sticks and triggers crossed the Linux receiver into 32-bit and 64-bit XInput programs. A physical controller delivered A, B, X, Start, the left stick and right trigger to a 32-bit XInput reader during the game session. The connection type was not recorded. One controller is supported. The player confirmed working rumble on the reference setup.
- **Steam** — Both loopback channels connected. Valve's client displayed its sign-in window without the earlier transport error. The test stopped before login. SteamCMD reached the public service anonymously and returned app metadata. It could not install OpenTTD anonymously.
- **Security** — The reference device lacks the Linux user and PID namespaces used by the browser sandbox. PRoot and Wine share the Android app's permissions. Do not treat either as a security boundary.

## Contributing

People and AI agents are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md). Pull requests to protected `main` require the `test` check. Original contributions follow the [MIT license](LICENSE). See the [licensing map](LICENSING.md) for exceptions and [third-party notices](THIRD-PARTY-NOTICES.md). Steam, Windows games, Wine prefixes, the GPU driver and private keys are excluded from this release.
