# Architecture and evidence

## Independent paths

```text
Local Windows EXE → Box64 + x86-64 Wine/WoW64 → DXVK or Zink → Turnip → Adreno
Steam ARM64 → SteamWebHelper → two localhost connections → Steam client and UI
Wine → private PulseAudio Unix socket → Termux AAudio sink → Android media output
Android gamepad → WinBox Pad 2 → loopback UDP → virtual SDL2 controller → Wine XInput
```

The Steam transport is a control path. A working transport alone says nothing about a particular game's license or GPU compatibility. Standalone games can run without Steam. Valve's Proton uses Wine plus additional runtime integration. The WinBox tool here supplies a launcher, not a complete Proton implementation.

## Graphical Steam on the Galaxy S25

The two graphical clients face different limitations. See the [Windows client walkthrough](WINDOWS-STEAM.md) for the separate setup and account precautions.

| Path | Observed | Decision |
| --- | --- | --- |
| Linux ARM64 | The sign-in window appeared after repairing the local connections. The client recorded a Chromium sandbox fallback. The kernel namespace check also failed. | The fork blocks further graphical starts on this device. |
| Windows x64, build 1797911173 | The updater resumed its pending packages and verified the installation. SteamWebHelper displayed a 700 × 440 **Sign in to Steam** window in Xephyr. | The integrity check below leaves browser isolation unverified. Library access and game launch through this GUI have not been confirmed. |

The Windows test used a new Wine 11.0 prefix and a separate home with the existing Box64 runtime. The bootstrap archive matched the SHA-256 value in [Valve's Windows manifest](https://client-update.steamstatic.com/steam_client_win64). Authenticode verification identified Valve on both the installer and the extracted bootstrap executable. The client ran with its default browser settings.

The first run ended before sign-in. A second experiment used a fresh C drive and a 1024 × 768 Xephyr display visible from Termux:X11. The outer display closed once during the update. The cause was undetermined. Starting the display and client in separate sessions let the existing updater resume. About 50 seconds after the update completed, SteamWebHelper displayed a sign-in window. The renderer was running and the heading area showed rendered content. No account data or QR image was needed to check the window. No explicit sandbox-disabling switch was observed on the sampled helper processes. That observation cannot establish what the operating system enforces.

[Chromium on Windows](https://chromium.googlesource.com/chromium/src/+/HEAD/docs/design/sandbox.md) uses several restrictions, including integrity levels. A small Windows program asked to lower **its own** process token to Low. Wine accepted the request. Reading the level again returned High both during the client test and in a separate run. Wine reported a stub for this operation. The Wine 11.0 source confirms the [fixed High result](https://github.com/wine-mirror/wine/blob/wine-11.0/dlls/ntdll/unix/security.c#L567-L579) and the [unimplemented setter](https://github.com/wine-mirror/wine/blob/wine-11.0/dlls/ntdll/unix/security.c#L667-L670). We could not verify the required isolation. This result alone does not establish that Steam explicitly disabled the Windows sandbox.

The [DMC4 SE](DMC4SE.md), [DMC5](DMC5.md) and [Elite](ELITE.md) reports used a separate Steam session through Madeira Dock. The Windows GUI test did not change those installations or introduce another game runtime.

## Why Steam rejected the interface

Steam accepted TCP connections from localhost, then asked which process had opened them. The original launch reported a missing `lsof`. Android denied access to the normal connection table on this device. The upstream diagnostic helper identifies a process by its command line and emits a fixed target port. The two real destination ports in the successful test were different.

1. [steam-unix-socket-shim.c](../steam-unix-socket-shim.c) observes the result of the browser network service's own `connect` call. It leaves network traffic intact.
2. [local/loopback.c](../local/loopback.c) limits recording to IPv4 loopback TCP from Chromium's NetworkService. It stores two ports, the PID, the file descriptor and the socket inode in a private directory. It records no request payload.
3. A helper named `lsof` in the Steam-only PATH understands one exact query. It checks the helper and parent executable identities, process ancestry, UID and live socket inode. Unknown or closed connections return failure. Nothing is installed in `/usr/bin`.
4. The test recorded two live connections, a connected UI status and the sign-in window. No credentials were entered. A standalone fixture checks both the live socket and rejection after closure.

The helper is a compatibility check for cooperating processes. A process with the same Android app UID and write access to this installation can tamper with its files. The helper is not an operating-system isolation boundary.

## Runtime details

- The path shim redirects supported temporary-file operations into the Steam directory. The X11 client can connect to display `:1`. The host launcher uses a separate temporary directory and binds the active X11 socket. These measures reduce accidental interference. They do not confine malicious processes.
- The robust-list shim supplies the pthread-compatible list expected by Steam when the kernel call is unavailable. The synthetic list does not give the process full kernel robust-futex semantics.
- The GPU query uses the WinBox dynamic loader because the Vulkan driver requires a newer glibc than Debian 12 supplies. This keeps the loader change local to `steamsysinfo`. That query reported Turnip and the Adreno 830. Other Steam graphics probes reported missing ARM32 components or initialization errors. The game tests are independent.
- [The launcher](../local/steam-arm64) runs under the actual nonzero app UID, sets no-new-privileges, and requires evidence that a child obtained new user and PID namespaces. A recorded automatic browser fallback blocks startup. The reference phone failed the namespace check. The login window predates this final guard.

The optional [AAudio route](AUDIO.md) selects one of two cookie-authenticated local endpoints before launching Wine. It uses a separate native Termux process to reach Android audio.

The [PPSSPP adapter](PPSSPP.md) shares the local receiver with Wine. It drains a bounded number of packets on SDL event calls, releases input on a timeout and checks keyboard focus before forwarding snapshots. A separate library directory keeps the original SDL bundle intact.

## App language and game list

Setup keeps Play, Games and Settings in one activity. Changing tabs does not restart the sender. Only a tab name is saved across recreation. A replacement form returns to Settings and drops its draft. The Play preview reads the existing button mask and axes. It redraws on changed input while visible and has no touch handler. The separate in-game panel continues to own the interactive overlay.

Setup and the controller panel share one activity base. It reads a private language preference before loading resources. English is the fallback. The Dutch selection changes only these activities. The game list ships in both resource catalogs and requires no network access. Neither feature changes the receiver or packet format.

## Physical controller selection

The Android sender checks [input sources and motion ranges](https://developer.android.com/games/sdk/game-controller/controller-input). It ignores virtual devices and alphabetic keyboards even if Android advertises gamepad support. Other devices need a valid pair of joystick X and Y ranges or a gamepad source with at least two face buttons. The automatic ranking favors supported Sony DualSense product IDs. It does not match product names.

The chooser stores an Android device descriptor in private app preferences. The current Android device ID disambiguates matching devices during the session. A missing or ambiguous manual selection does not fall back to another controller. The app checks both the ID and descriptor on input events. It clears physical button and stick state and stops the previous motor when changing controllers. The descriptor stays on the device. No additional permission or wire field is required.

## Controller protocol

In 2.0.1 a Quick Settings service owned the input dialog. Destroying that service dismissed the dialog and stopped the sender. A user observed a stop after about a minute. Android lifecycle logs were unavailable, so the cause on that device is unconfirmed. In 2.0.2 the service [launches an activity](https://developer.android.com/develop/ui/views/quicksettings-tiles#handle-taps) using an explicit intent and, on Android 14+, an immutable PendingIntent. Only this app can directly launch the panel. The panel is separate from the setup task. It sends while resumed, clears input on pause and has no background capture service. The sender retries I/O failures after about one second while active. Other errors still stop it. A check mark reports fresh authenticated replies.

Version 2.3.0 adds a second entry point to the private panel. Setup launches it with an explicit intent and finishes its own activity. The sender reads the existing preference on resume. An explicit paste uses the Android text field. Saving a valid code and receiving a fresh acknowledgement have separate indicators.

Version 2.1.0 draws the controls inside the same foreground activity. Each pointer owns one control. Touch and physical buttons combine into the existing mask. Touch triggers use the two trigger axes, leaving the acknowledgement bit free. Each stick returns to its current hardware position on touch release. Hiding the controls clears touch input. Focus loss and pause clear both sources. A Bluetooth or USB pad is optional.

The Android app sends to `127.0.0.1:44784`. The Linux receiver binds only to that address. All integers use little-endian byte order. Each installation shares a randomly generated 16-byte key through manual pairing. The key stays off the wire.

| Offset | Length | Controller snapshot |
| --- | --- | --- |
| 0 | 4 | ASCII `WBP2` |
| 4 | 8 | Android elapsed realtime in nanoseconds, including sleep |
| 12 | 2 | Button mask, with bit 15 requesting acknowledgement |
| 14 | 12 | Six signed 16-bit axes in left X, left Y, right X, right Y, left trigger, right trigger order |
| 26 | 32 | HMAC-SHA-256 of the preceding 26 bytes |

The receiver checks the length, version, clock, message tag and monotonic order for the running process. Messages older than 800 ms, duplicates and future timestamps are rejected. After an input gap the virtual controller returns to neutral. The acknowledgement contains `WBA2`, the received timestamp and an HMAC over those 12 bytes. The app drains delayed replies while checking that the timestamp matches its current request. It limits waiting to eight replies within roughly 24 ms.

The tag authenticates the message. Button data is not confidential. An application controlling the same device may interfere with availability. Pairing cannot protect a compromised Android or Termux environment.

### Optional feedback in 2.2.0

Wine forwards XInput motor levels to the [SDL virtual joystick](https://wiki.libsdl.org/SDL2/SDL_JoystickAttachVirtualEx). The callback records two 16-bit levels and a timestamp. An input timeout clears them. The receiver reports zero after three seconds without an updated motor command. The existing input and acknowledgement formats are unchanged.

When enabled with a focused controller, the Android sender polls about every 40 ms. A 44-byte request contains WBF2, the 8-byte elapsed realtime and an HMAC-SHA-256 of those 12 bytes. The receiver checks the key, fresh input, monotonic poll time and a 150 ms age limit. Its 48-byte reply contains WBR2, the same timestamp, two unsigned 16-bit little-endian motor levels and a tag over the first 16 bytes. The app accepts only the expected timestamp and a valid tag. No unsolicited motor commands are accepted.

[Android input devices](https://developer.android.com/reference/android/view/InputDevice#getVibratorManager()) can expose multiple motors on API 31 and later. The older path uses the controller vibrator. Each request expires after 145 ms. Zero, focus loss and pause cancel output. There is no background vibration service. The test button produces a single local pulse.

## Evidence and limits

The reference system used Debian 12 ARM64 under PRoot, Termux:X11 with LXQt, Box64, Wine 11 WoW64, DXVK 2.7.1 and an Adreno 830. The public source integrates those components. It does not redistribute the runtime.

| Check | Observation | Unverified |
| --- | --- | --- |
| Steam build 1797451042 | Eight core files matched pinned archives. Both IPC channels connected. | Safe browser login, Steam library gameplay, Proton |
| SteamCMD build 1797452023 | Valve signatures verified for the client and steamclient64.dll. Anonymous metadata lookup and a licensed DMC4SE download succeeded. | Other games |
| Direct3D and OpenGL | Direct3D 11 probes passed in x86 and x86-64. The OpenTTD 16.0 Windows x86 menu rendered through OpenGL. | Long sessions and other games |
| WinBox Pad 2 | Java and C exchanged authenticated test packets. Separate simulated 32-bit and 64-bit XInput runs returned valid acknowledgements and button data. Physical A, B, X, Start, left stick and right trigger reached a 32-bit XInput reader. The player also confirmed controller vibration on the Galaxy S25. | Transport type and latency |
| [DMC5 x64](DMC5.md) | Steam validated app 601150. The private Wine display used DXVK on Turnip. The viewer filled a 2088 × 765 desktop and followed its resize to 2088 × 990. Game launchers use automatic Box64 CPU detection. Android controls CPU placement. | Sustained performance, automatic Steam Cloud uploads and other hardware |
| [Windows client and viewer](DMC4SE.md) | Valve verified the license. The menu and loading screen rendered through DXVK. The green touch control advanced a prompt. | Long gameplay sessions, sound and cloud saves |
