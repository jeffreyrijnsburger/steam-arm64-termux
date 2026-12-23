# Changelog

## v0.9.0 (pre-release)

- Ship WinBox Pad 2.7.0. Play shows the game connection, controller selection and a live input preview. Games and Settings have separate tabs. Wide DeX windows use a side rail.
- Show the private pairing form on first use or on request. Switching tabs clears unfinished input. Keep the existing app ID, signing certificate, controller selection, pairing format and permissions.
- Add navigation tests and update both language catalogs and the English setup guides.
- Include automatic CPU detection, fullscreen viewing for Elite Dangerous, a private 48 kHz audio compatibility mode and guidance for missing Wine video decoders.

## v0.8.0 (pre-release)

- Ship WinBox Pad 2.6.0 with a controller picker in English and Dutch. Filter keyboards and virtual devices, prefer a DualSense in automatic mode and keep manual selection across reconnects.
- Route physical input and vibration to the same controller. Clear held input on device changes. Keep the existing pairing format, signing certificate, permissions and receiver.
- Add Devil May Cry 5 to the offline and online Galaxy S25 game lists. Include a DeX fullscreen viewer, a local save preparation tool and an English guide to the 64-bit launch.
- Cover controller discovery, keyboard exclusion, hotplug selection, private displays and save preparation with synthetic tests.

## v0.7.0 (pre-release)

- Ship WinBox Pad 2.5.0 with English as the default and a saved Dutch option for setup, feedback messages and the touch panel.
- Add an offline Galaxy S25 game list for Termux:X11 on DeX. Include Devil May Cry 4 Special Edition and Elite Dangerous with their observed limitations.
- Add the private IPv4 gateway helper, Wine 11 compatibility patch, tests and Elite setup notes.
- Document player-confirmed vibration and show Xbox and PlayStation layouts in two clearly labeled fictional mock-ups.
- Keep the signing identity, pairing format, permissions, controller mapping and receiver protocol unchanged.

## v0.6.0 (pre-release)

- Ship WinBox Pad 2.4.0 with a new adaptive launcher icon, a responsive layout and separate pairing, connection and controller status.
- Show button names and optional PlayStation symbols while keeping the original game input and Android permissions.
- Add an SDL2 receiver for Linux PPSSPP, a Debian audio check and synthetic input tests.
- Maintain a single English documentation set. Quote localized interface labels where useful.

## v0.5.0 (pre-release)

- Launch the private controller panel from WinBox Pad 2.3.0 with **Controller starten**, including when Quick Settings is unavailable.
- Keep saved pairing visible as a status. Offer explicit paste and an optional replacement form. Accept grouped hexadecimal input.
- Test pairing input validation and the direct panel entry. No new permissions or receiver changes.

## v0.4.0 (pre-release)

- Add opt-in controller vibration and a short local motor test in WinBox Pad 2.2.0. Android VIBRATE is the only additional permission.
- Relay both SDL motor levels with an authenticated request and response. Keep the existing pairing format, input and acknowledgement packets.
- Check feedback tags, replay handling, stale requests and both motor values. Physical vibration depends on controller and Android support.

## v0.3.0 (pre-release)

- Add multitouch Xbox controls and live physical input feedback to WinBox Pad 2.1.0. Toggle the panel between compact and expanded modes while playing.
- Preserve the existing receiver, permissions, signing certificate and pairing format. Clear held controls on focus loss and touch cancellation.
- Test both layouts and mixed input in CI. Android hardware testing remains open.

## v0.2.2 (pre-release)

- Add optional AAudio selection with a second private endpoint and a 150-second XInput check for Android controllers.
- Present the DMC4SE game surface in a separate fullscreen viewer with touch menu controls and a preserved aspect ratio. Document the reference Steam installation and physical XInput observations.
- Open a dedicated controller activity from Quick Settings in WinBox Pad 2.0.2. Retry local I/O errors while active. Keep pairing, the receiver and Android permissions unchanged.
- Verify panel registration and viewer selection in CI. The Android panel still needs an extended on-device controller test.

## v0.2.1

- Correct APK alignment before signing WinBox Pad 2.0.1. The v2.0 resource table started at byte 1594 and failed the Android 11 installation requirement. The corrected file passes at byte 1612.
- Check the signed archive for alignment and compression. Add regression tests for both failure modes.
- Preserve the package ID, signing certificate, controller protocol and pairing settings. Installation of 2.0.1 was subsequently confirmed on the reference phone.

## v0.2.0

First public Adreno and WinBox Pad fork release. The fork uses its own version numbers.

- Add a Debian ARM64 launcher, portable localhost checks, a source-built robust-list adapter and a separate Vulkan hardware query.
- Resolve the earlier “Unexpected Transport Error” in the reference session by validating the live socket identity and actual ports.
- Refuse GUI startup on missing namespace support or a recorded Chromium fallback. The reference phone remains blocked for browser-based sign-in.
- Add a WinBox compatibility tool, prefix preparation, a pinned SteamCMD seed and standalone OpenTTD launcher examples.
- Introduce WinBox Pad 2 with per-installation pairing, authenticated local controller messages, freshness checks and acknowledgements. The original, device-specific controller APK is incompatible with version 2.
- Add bilingual setup notes, security guidance, AI contribution rules and portable tests.

Physical gamepads, long gaming sessions and Steam library gameplay via Proton remain unverified.
