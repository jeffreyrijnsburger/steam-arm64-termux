# WinBox Pad 2

An Android gamepad sender and an SDL2 receiver for Wine. This is a separate app from the earlier device-specific WinBox Pad. The app ID, port, message format, key and signing certificate are different. Install both halves of **version 2**. The APK contains no preconfigured pairing key.

[First game guide](../docs/FIRST-GAME.md#7-connect-a-controller) · [English setup](#english) · [Build the APK](#build-the-apk) · [Protocol](../docs/ARCHITECTURE.md#controller-protocol)

[PPSSPP for Linux](../docs/PPSSPP.md#english)

## English

<img src="../docs/winbox-pad.svg" alt="WinBox Pad controller" width="72" align="right"/>

### Find your way around

WinBox Pad 2.7.0 starts in English. Use **Settings → Language → Nederlands** for Dutch. The app remembers your choice for setup and the panel. Navigation sits at the bottom on phones and on the left in wide DeX windows.

| Tab | What to do |
| --- | --- |
| **Play** | Pair once, check the local connection, select a controller and tap **Start controller**. The drawing mirrors physical buttons and sticks. For touch controls, open **OSD** in the panel. |
| **Games** | Read the offline [Galaxy S25 game notes](../docs/GAMES.md). Launch games from the Termux desktop. |
| **Settings** | Choose button symbols, test vibration, change language, replace a pairing code or add a Quick Settings shortcut on Android 13 and later. |

**Back** returns to Play from Games or Settings. Leaving the pairing form clears unfinished input. Tap **Cancel** to keep your old code when replacing it. Switching tabs does not stop the controller sender. Use the panel’s **Stop** button to end a session.

### Find your controller

Open the app and check the connection and controller separately. On a wide DeX window the controls sit next to the connection settings. On a phone, scroll down for input feedback.

| Display | What it means |
| --- | --- |
| **Start controller** | Pairing is saved locally. Leave it in place when switching games. |
| **Waiting for game** | Start a game with its receiver and close any previous receiver normally. |
| **Connected** | A local receiver has acknowledged a recent message. |
| **No controller** | No eligible gamepad was detected. Use the touch panel or connect a Bluetooth or USB controller. |
| **Selected controller offline** | Reconnect the selected device or open **Play → Choose controller** and select another one. Touch input remains available. |

### Use a DualSense and a DeX keyboard together

1. Leave the keyboard connected. Pair the DualSense in Android Bluetooth settings.
2. Open **Play → Choose controller** (**Controller kiezen** in Dutch). Select **DualSense Wireless Controller** or **Wireless Controller**, depending on the name Android reports. Move a stick to check the live input display.
3. Choose **Start controller**. The app remembers your choice locally across restarts. A disconnected selection stays offline until that controller returns. Switching from Bluetooth to USB can change the Android device descriptor. Select it again if needed.
4. Choose **Automatic · controllers only** to return to automatic selection. The app favors a recognized DualSense or DualSense Edge, then a controller with analog sticks. Virtual devices and alphabetic keyboards are excluded. A buttons-only device must report a gamepad source and at least two mapped face buttons. Hardware that reports itself as a full keyboard may be unavailable.

The same selection controls game input, the local vibration test and in-game feedback. Identical pads can share an Android descriptor. Use the number beside the name to distinguish them in the current session. If the saved choice is ambiguous after a reconnect, select it again.

Turn on **Settings → PlayStation symbols** for the DualSense layout. Press buttons or move either stick to see input on the setup screen. Choose **Start controller** and then **OSD** for the touch panel. The display option keeps the same input mapping in the game. A game using XInput can still show Xbox prompts.

| Xbox prompt | A | B | X | Y | LB / RB | LT / RT | View / Menu |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PlayStation | Cross | Circle | Square | Triangle | L1 / R1 | L2 / R2 | Create / Options |


**Reconnecting…** means the app is retrying a local connection. Check that the game or test receiver is running. A stored code survives an offline receiver. **Connected** indicates a fresh authenticated reply.

### Controller vibration

The player confirmed working controller vibration on the Galaxy S25 setup. Install a receiver with vibration support from version 2.2.0 or later. If upgrading an older receiver, run `winbox-pad/build-receiver` before the next game session. The 2.7.0 interface update keeps the existing input and feedback protocols.

1. Connect the controller and open the paired Android app. Move a stick and tap **Settings → Test vibration** for a short test, even when game vibration is off. This checks the Android output independently of Wine.
2. In **Settings**, enable **Controller vibration** to allow game feedback. It starts off. Tap **Play → Start controller** and enable vibration in the game. The panel must be focused. Hiding the touch controls keeps the controller active.
3. **No vibration motor found** means Android reports no motor. Try the other connection type, USB or Bluetooth. **No vibration feedback** means no recent feedback packet arrived. Check the receiver version. A successful test request does not prove that the controller moved.

The app uses Android's VIBRATE permission for the active physical controller. It never requests the handset vibrator. Where available, it sends low and high levels to the first two reported motors. With one motor it sends the stronger level. Strength and timing depend on the Android driver. Very brief effects can fall between polls.

### Touch controls and live feedback

Install 2.7.0 over the existing app with the same signing certificate to keep pairing. Open **WinBox Pad 2** and tap **Start controller** while the game is running. Tap **OSD** to show both sticks, the D-pad, A/B/X/Y, View, Menu, L3/R3, bumpers and triggers. Hold a stick and tap a button with another finger. You can play without a physical controller.

The same display shows physical inputs. Stick markers move and triggers show their level. Touching a stick takes control of that stick until you lift your finger. Touch triggers give full pressure. Physical triggers retain their analog range. The center of the expanded panel also receives touch. Tap **OSD off** to return touch to the game and keep physical input active, or **Stop** to end input. **Connected** confirms a receiver reply. To test actual mapping, watch the controls in Wine or in the game.

The activity only listens while in the foreground. It uses no system overlay or accessibility permission. The panel starts compact. Try both orientations and verify release on cancel, focus loss and after two minutes of play. Hardware and multitouch behavior on an Android device still need confirmation.

### Requirements

- Android 8 or later on the same device as Termux. An optional Bluetooth or USB controller must appear as an Android gamepad or joystick.
- The [WinBox layout](../docs/SETUP.md#runtime-contract) in Debian ARM64, Python 3, Bash, GCC, pkg-config, patchelf, OpenSSL development headers and SDL2 development files at least 2.24. The wrapper expects Wine's SDL gamepad driver. Stock Wine configurations vary.
- The [signed APK from this repository](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.9.0) or a self-built APK. Review the [release checks](../docs/RELEASE.md) before installing it.

### Pair on the same phone

Run these commands from the repository root in an interactive Debian terminal. Use a private checkout. The build copies the installed SDL library into an ignored directory and changes the copy's SONAME. System libraries stay untouched.

```bash
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

1. If the app says **Start controller**, keep the existing code. For a first pairing, tap **Paste code** or type the 32 hexadecimal characters, then tap **Pair**. Spaces, line breaks and hyphens are accepted. Keep the code private and clear any clipboard history after use.
2. Optionally connect one gamepad and move the sticks. The status shows the controller name or **No controller** if Android cannot see it. **Waiting for game** means the receiver has not acknowledged a recent message.
3. On a phone or DeX, open the app and tap **Start controller**. The Quick Settings shortcut is optional. Tap **Settings → Enter a different code** only to replace a stored code.
4. Run `winbox-pad/run --test`. With the Wine control panel visible, choose **Start controller**. The small panel receives the gamepad events. **Connected** means an authenticated response arrived. Test buttons and axes in Wine. Tap **Stop** to stop sending.
5. Exit the test normally. Once the Wine session is idle, run `winbox-pad/run "/sdcard/Download/Example/Game.exe"` and reopen the panel. Keep WinBox Pad focused if Android routes input to the foreground app only.

The wrapper uses the existing WinBox prefix. Avoid switching controller drivers while applications in the same Wine prefix are running. Never stop unrelated Wine or X11 processes to activate the receiver.

### Revoke or rotate a code

Run `python3 winbox-pad/pair.py --rotate`, enter the new code on Android and let any running Wine session finish normally before launching the receiver again. A running receiver retains its old key in memory until it exits. Clearing the Android app's storage removes its saved key. The Debian copy is `~/.config/winbox-pad-2/token-v2` with mode 0600. The pairing tool refuses redirected output.

## Build the APK

Use JDK 17, Python 3, Android SDK Platform 35 and Build Tools 35.0.0 on a supported build host. Set `ANDROID_HOME` to that SDK. A private key directory must be outside the repository and have mode 0700.

```bash
export PAD_SIGNING_DIR="$HOME/.local/share/winbox-pad-signing"
bash winbox-pad/android/build.sh
```

On Debian ARM64 the alternate `PAD_TOOLS` layout accepts a private tool tree containing `android.jar`, `r8.jar`, Debian's `usr/bin/aapt` and `usr/bin/zipalign` with their libraries, `usr/share/android-framework-res/framework-res.apk` and `usr/share/java/apksigner.jar`. This was the build route used for the published APK. Java compiles against the supplied Android API jar. The Debian resource compiler reports API 29 for the framework resources. The manifest targets API 35 and requires API 26.

The first build creates a signing key and password in `PAD_SIGNING_DIR`. Keep a private backup to sign updates. The script runs D8, packages the DEX, aligns the archive before signing and checks the signed APK for a valid signature and an uncompressed, aligned resource table. The output is `winbox-pad/build/WinBox-Pad-2.7.0.apk`. A self-signed build has a different certificate from the public build. Android will not install it as an update to an app signed with another key.

## Limits

Only gamepad events handled by the activity or Quick Settings panel are forwarded. The app uses the Android INTERNET permission for a loopback UDP socket. The protocol authenticates messages and does not encrypt button data. Android focus behavior varies by manufacturer. The release was tested with simulated controller packets and Wine probes. Physical Bluetooth, USB and Quick Settings testing remains open.

## 32-bit Xbox input check

With Clang, llvm-dlltool and lld-link on PATH, build a small Windows console program from source. Run it from a separate terminal after pairing. Tap **Start controller** in **WinBox Pad 2** so the terminal does not receive stick events. The probe samples controller 0 for 150 seconds. It prints the XInput result, button mask, left and right triggers, then the X/Y axes of both sticks. A zero result means XInput read the controller. Check that the values change after two minutes. No automatic log file is written.

```bash
winbox-pad/build-xinput-check
winbox-pad/run "$PWD/winbox-pad/build/padcheck.exe"
```

| Xbox | A | B | X | Y | Start |
| --- | --- | --- | --- | --- | --- |
| Decimal mask | 4096 | 8192 | 16384 | 32768 | 16 |
