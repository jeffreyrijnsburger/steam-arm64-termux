# WinBox Pad 2

An Android gamepad sender and an SDL2 receiver for Wine. This is a separate app from the earlier device-specific WinBox Pad. The app ID, port, message format, key and signing certificate are different. Install both halves of **version 2**. The APK contains no preconfigured pairing key.

[English setup](#english) · [Nederlands](#nederlands) · [Build the APK](#build-the-apk) · [Protocol](../docs/ARCHITECTURE.md#controller-protocol)

[PPSSPP for Linux](../docs/PPSSPP.md#english) · [PPSSPP voor Linux](../docs/PPSSPP.md#nederlands)

## English

**Opnieuw verbinden…** means the app is retrying a local connection. Check that the game or test receiver is running. A stored code survives an offline receiver. **WinBox ✓** indicates a fresh authenticated reply.

### Controller vibration

Update the signed APK and run `winbox-pad/build-receiver` in the same checkout before the next game session. The previous receiver still handles input. Only the new receiver sends game vibration. Pairing is unchanged.

1. Connect the controller and open the paired Android app. Move a stick and tap **Trilling testen** for a short test, even when game vibration is off. This checks the Android output independently of Wine.
2. Enable **Controllertrilling** to allow game feedback. It starts off. Tap **Controller starten** in the app and enable vibration in the game. The panel must be focused. Hiding the touch controls keeps the controller active.
3. **Geen trilmotor** means Android reports no motor. Try the other connection type, USB or Bluetooth. **Geen trilantwoord** means no recent feedback packet arrived. Check the receiver version. A successful test request does not prove that the controller moved.

The app uses Android's VIBRATE permission for the active physical controller. It never requests the handset vibrator. Where available, it sends low and high levels to the first two reported motors. With one motor it sends the stronger level. Strength and timing depend on the Android driver. Very brief effects can fall between polls.

### Touch controls and live feedback

Install 2.3.0 over the existing app with the same signing certificate to keep pairing. Open **WinBox Pad 2** and tap **Controller starten** while the game is running. Tap **OSD** to show both sticks, the D-pad, A/B/X/Y, View, Menu, L3/R3, bumpers and triggers. Hold a stick and tap a button with another finger. You can play without a physical controller.

The same display shows physical inputs. Stick markers move and triggers show their level. Touching a stick takes control of that stick until you lift your finger. Touch triggers give full pressure. Physical triggers retain their analog range. The center of the expanded panel also receives touch. Tap **OSD uit** to return touch to the game and keep physical input active, or **Stop** to end input. The check mark confirms a receiver reply. To test actual mapping, watch the controls in Wine or in the game.

The activity only listens while in the foreground. It uses no system overlay or accessibility permission. The panel starts compact. Try both orientations and verify release on cancel, focus loss and after two minutes of play. Hardware and multitouch behavior on an Android device still need confirmation.

### Requirements

- Android 8 or later on the same device as Termux. An optional Bluetooth or USB controller must appear as an Android gamepad or joystick.
- The [WinBox layout](../docs/SETUP.md#runtime-contract) in Debian ARM64, Python 3, Bash, GCC, pkg-config, patchelf, OpenSSL development headers and SDL2 development files at least 2.24. The wrapper expects Wine's SDL gamepad driver. Stock Wine configurations vary.
- The [signed APK from this repository](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.5.0) or a self-built APK. Review the [release checks](../docs/RELEASE.md) before installing it.

### Pair on the same phone

Run these commands from the repository root in an interactive Debian terminal. Use a private checkout. The build copies the installed SDL library into an ignored directory and changes the copy's SONAME. System libraries stay untouched.

```bash
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

1. If the app says **Code opgeslagen op dit toestel**, keep the existing code. For a first pairing, tap **Code plakken** or type the 32 hexadecimal characters, then tap **Koppelen**. Spaces, line breaks and hyphens are accepted. Keep the code private and clear any clipboard history after use.
2. Optionally connect one gamepad and move the sticks. The status shows the controller name or **Geen controller** if Android cannot see it. **Wacht op game** means the receiver has not acknowledged a recent message.
3. On a phone or DeX, open the app and tap **Controller starten**. The Quick Settings shortcut is optional. Tap **Andere code invoeren** only to replace a stored code.
4. Run `winbox-pad/run --test`. With the Wine control panel visible, choose **Controller starten**. The small panel receives the gamepad events. **WinBox ✓** means an authenticated response arrived. Test buttons and axes in Wine. Tap **Stop** to stop sending.
5. Exit the test normally. Once the Wine session is idle, run `winbox-pad/run "/sdcard/Download/Example/Game.exe"` and reopen the panel. Keep WinBox Pad focused if Android routes input to the foreground app only.

The wrapper uses the existing WinBox prefix. Avoid switching controller drivers while applications in the same Wine prefix are running. Never stop unrelated Wine or X11 processes to activate the receiver.

### Revoke or rotate a code

Run `python3 winbox-pad/pair.py --rotate`, enter the new code on Android and let any running Wine session finish normally before launching the receiver again. A running receiver retains its old key in memory until it exits. Clearing the Android app's storage removes its saved key. The Debian copy is `~/.config/winbox-pad-2/token-v2` with mode 0600. The pairing tool refuses redirected output.

## Nederlands

**Opnieuw verbinden…** betekent dat de app de lokale verbinding opnieuw probeert. Controleer of de ontvanger van het spel of de test draait. Een opgeslagen code blijft bewaard als de ontvanger stopt. **WinBox ✓** bevestigt dat de ontvanger antwoordt.

### Controllertrilling

Installeer de ondertekende APK als update. Bouw voor de volgende spelsessie de ontvanger opnieuw met `winbox-pad/build-receiver` in dezelfde bronmap. Met een oude ontvanger blijven de knoppen werken. Trillen vanuit het spel vereist de nieuwe ontvanger. Je kunt je bestaande koppeling houden.

1. Verbind de controller, open de gekoppelde Android-app en beweeg een stick. Tik op **Trilling testen** voor een korte puls. Dit kan zonder spel en ook met de schakelaar uit.
2. Zet **Controllertrilling** aan. Standaard staat die uit. Kies **Controller starten** en zet ook trillen in het spel aan. Geef het paneel focus. Met **OSD uit** blijft de controller actief.
3. Bij **Geen trilmotor** meldt Android geen motor. Probeer USB in plaats van Bluetooth of andersom. Bij **Geen trilantwoord** heeft de app geen recent antwoord op de trilvraag ontvangen. Controleer de ontvangerversie. Voel zelf of de motor echt reageert.

De app gebruikt de Android-toestemming VIBRATE voor de fysieke controller. De telefoon zelf trilt niet. Bij twee beschikbare motoren krijgt elk een apart niveau. Bij één motor gebruikt de app het hoogste niveau. De sterkte en timing hangen af van de Android-driver. Heel korte effecten kunnen tussen twee metingen vallen.

### Aanraakbediening en live invoer

Installeer 2.3.0 als update met dezelfde handtekening om de koppeling te behouden. Open **WinBox Pad 2** en kies **Controller starten** terwijl het spel draait. Tik op **OSD** om beide sticks, het richtingskruis, A/B/X/Y, View, Menu, L3/R3, schouderknoppen en triggers te tonen. Houd een stick vast en tik met een andere vinger op een knop. Dit werkt ook zonder fysieke controller.

De knoppen lichten op bij invoer van je controller. Je ziet de stickposities en hoeveel je de triggers indrukt. Raak je een stick aan, dan bedien je die tot je loslaat. Een tik op een trigger telt als volledig indrukken. De fysieke triggers blijven analoog. Ook het midden van het grote paneel vangt aanrakingen op. Tik op **OSD uit** om het spel weer direct aan te raken terwijl je controller verbonden blijft. **Stop** beëindigt de invoer. Het vinkje bevestigt een antwoord van de ontvanger. Controleer de indeling in Wine of het spel.

Het paneel begint klein en ontvangt alleen op de voorgrond invoer. Het heeft geen extra toestemming nodig voor overlays of toegankelijkheid. Probeer beide schermstanden en controleer ook na twee minuten spelen of loslaten en wisselen van app goed werken. Een praktijktest met meerdere vingers en een echte controller staat nog open.

### Installeren en koppelen

Gebruik Android 8 of nieuwer, een bestaande WinBox-omgeving en eventueel één controller. Kies `WinBox-Pad-2.3.0.apk`. De [nieuwe APK](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.5.0) werkt alleen met de ontvanger van versie 2. Je oude app en instellingen blijven apart. Voer de volgende opdrachten uit vanuit de hoofdmap van de fork in Debian.

```bash
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

1. Staat er al **Code opgeslagen op dit toestel**? Dan kun je de code behouden. Bij de eerste koppeling kies je **Code plakken** of typ je de 32 tekens. Spaties, regeleinden en streepjes zijn toegestaan. Tik op **Koppelen**. Houd de code privé en wis deze na gebruik uit je klembordgeschiedenis.
2. Sluit eventueel een controller via USB aan of koppel hem met Android via Bluetooth. Beweeg de sticks. **Geen controller** betekent dat Android geen geschikte controller aan de app doorgeeft.
3. Open op je telefoon of in DeX **WinBox Pad 2** en tik op **Controller starten**. De knop in de snelle instellingen is optioneel. Via **Andere code invoeren** kun je een opgeslagen code vervangen.
4. Start `winbox-pad/run --test` vanuit Debian. Kies **Controller starten** zodra het Wine-venster verschijnt. Een vinkje betekent dat de Linux-ontvanger een geldig antwoord heeft gestuurd. Test knoppen en assen in Wine. Tik op **Stop** om de invoer te stoppen.
5. Sluit je test normaal af. Zodra de Wine-sessie klaar is, start je `winbox-pad/run "/sdcard/Download/Spel/Spel.exe"` en kies je opnieuw **Controller starten**. Houd het paneel op de voorgrond.

**Wacht op game** betekent dat de app geen recente bevestiging heeft. Gebruik aan beide kanten versie 2. Controleer of je de juiste code hebt ingevuld. Met `python3 winbox-pad/pair.py --rotate` maak je een nieuwe code. Een al gestarte ontvanger kent de oude code tot de Wine-sessie normaal eindigt. Gebruik één controller tegelijk.

## Build the APK

Use JDK 17, Python 3, Android SDK Platform 35 and Build Tools 35.0.0 on a supported build host. Set `ANDROID_HOME` to that SDK. A private key directory must be outside the repository and have mode 0700.

```bash
export PAD_SIGNING_DIR="$HOME/.local/share/winbox-pad-signing"
bash winbox-pad/android/build.sh
```

On Debian ARM64 the alternate `PAD_TOOLS` layout accepts a private tool tree containing `android.jar`, `r8.jar`, Debian's `usr/bin/aapt` and `usr/bin/zipalign` with their libraries, `usr/share/android-framework-res/framework-res.apk` and `usr/share/java/apksigner.jar`. This was the build route used for the published APK. Java compiles against the supplied Android API jar. The Debian resource compiler reports API 29 for the framework resources. The manifest targets API 35 and requires API 26.

The first build creates a signing key and password in `PAD_SIGNING_DIR`. Keep a private backup to sign updates. The script runs D8, packages the DEX, aligns the archive before signing and checks the signed APK for a valid signature and an uncompressed, aligned resource table. The output is `winbox-pad/build/WinBox-Pad-2.3.0.apk`. A self-signed build has a different certificate from the public build. Android will not install it as an update to an app signed with another key.

## Limits

Only gamepad events handled by the activity or Quick Settings panel are forwarded. The app uses the Android INTERNET permission for a loopback UDP socket. The protocol authenticates messages and does not encrypt button data. Android focus behavior varies by manufacturer. The release was tested with simulated controller packets and Wine probes. Physical Bluetooth, USB and Quick Settings testing remains open.

## 32-bit Xbox input check

With Clang, llvm-dlltool and lld-link on PATH, build a small Windows console program from source. Run it from a separate terminal after pairing. Tap **Controller starten** in **WinBox Pad 2** so the terminal does not receive stick events. The probe samples controller 0 for 150 seconds. It prints the XInput result, button mask, left and right triggers, then the X/Y axes of both sticks. A zero result means XInput read the controller. Check that the values change after two minutes. No automatic log file is written.

```bash
winbox-pad/build-xinput-check
winbox-pad/run "$PWD/winbox-pad/build/padcheck.exe"
```

| Xbox | A | B | X | Y | Start |
| --- | --- | --- | --- | --- | --- |
| Decimal mask | 4096 | 8192 | 16384 | 32768 | 16 |

### Xbox-knoppen testen

Voer bovenstaande opdrachten na het koppelen uit in een aparte terminal. De bouwstap gebruikt Clang, llvm-dlltool en lld-link. Open de knop **WinBox Pad 2** naast wifi, zodat de stick de terminal niet bedient. De test duurt 150 seconden. De eerste kolom is nul bij een geslaagde uitlezing. De tweede toont de knoppen als getal. Daarna volgen beide triggers en de vier stickassen. Probeer A en B ook na twee minuten en kijk of de waarde verandert. De test slaat geen invoer op.
