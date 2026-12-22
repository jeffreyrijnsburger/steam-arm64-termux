# WinBox Pad 2

An Android gamepad sender and an SDL2 receiver for Wine. This is a separate app from the earlier device-specific WinBox Pad. The app ID, port, message format, key and signing certificate are different. Install both halves of **version 2**. The APK contains no preconfigured pairing key.

[English setup](#english) · [Nederlands](#nederlands) · [Build the APK](#build-the-apk) · [Protocol](../docs/ARCHITECTURE.md#controller-protocol)

## English

The development build 2.0.2 separates the controller window from the Quick Settings service. The published 2.0.1 app calls the add button **Tegel toevoegen**. Install an update signed with the same certificate over the installed version to retain pairing. Open the small window above a running game. Leave it visible for two minutes, then try the left stick and A/B again. Tap its status to stop. If it disappears, note when and whether another app came forward. If it stays open, note the status text.

### Requirements

- Android 8 or later on the same device as Termux. A Bluetooth or USB controller must appear as an Android gamepad or joystick.
- The [WinBox layout](../docs/SETUP.md#runtime-contract) in Debian ARM64, Python 3, Bash, GCC, pkg-config, patchelf, OpenSSL development headers and SDL2 development files at least 2.24. The wrapper expects Wine's SDL gamepad driver. Stock Wine configurations vary.
- The [signed APK from this repository](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.2.1) or a self-built APK. Review the [release checks](../docs/RELEASE.md) before installing it.

### Pair on the same phone

Run these commands from the repository root in an interactive Debian terminal. Use a private checkout. The build copies the installed SDL library into an ignored directory and changes the copy's SONAME. System libraries stay untouched.

```bash
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

1. Open **WinBox Pad 2** on Android. Type the 32 hexadecimal characters from the terminal into **Koppelcode** and tap **Koppelen**. Treat the code like a password. Do not send it to a support chat or put it in a screenshot.
2. Connect one gamepad and move the sticks. The status shows the controller name or **Geen controller** if Android cannot see it. **Wacht op game** means the receiver has not acknowledged a recent message.
3. Add the **WinBox Pad 2** tile to Quick Settings. On Android 13 and later, try **Knop toevoegen**. If the device does not offer a tile, open the app alongside Termux:X11 in split screen and give it focus.
4. Run `winbox-pad/run --test`. With the Wine control panel visible, open the tile. The small panel receives the gamepad events. **WinBox ✓** means an authenticated response arrived. Test buttons and axes in Wine. Tap the panel to stop sending.
5. Exit the test normally. Once the Wine session is idle, run `winbox-pad/run "/sdcard/Download/Example/Game.exe"` and activate the tile again. Keep WinBox Pad focused if Android routes input to the foreground app only.

The wrapper uses the existing WinBox prefix. Avoid switching controller drivers while applications in the same Wine prefix are running. Never stop unrelated Wine or X11 processes to activate the receiver.

### Revoke or rotate a code

Run `python3 winbox-pad/pair.py --rotate`, enter the new code on Android and let any running Wine session finish normally before launching the receiver again. A running receiver retains its old key in memory until it exits. Clearing the Android app's storage removes its saved key. The Debian copy is `~/.config/winbox-pad-2/token-v2` with mode 0600. The pairing tool refuses redirected output.

## Nederlands

In testversie 2.0.2 opent de knop naast wifi een apart controllervenster. In 2.0.1 heet de knop in de app nog **Tegel toevoegen**. Installeer de update met dezelfde handtekening over de bestaande app om de koppeling te behouden. Open het kleine venster boven het spel. Laat het twee minuten staan en probeer de linkerstick en A/B opnieuw. Tik op de status om te stoppen. Verdwijnt het venster, noteer dan na hoeveel tijd dat gebeurt en of er een andere app naar voren kwam. Blijft het staan, kijk dan welke tekst erin staat.

### Installeren en koppelen

Gebruik Android 8 of nieuwer, een bestaande WinBox-omgeving en één controller. Kies `WinBox-Pad-2.0.1.apk`. De [nieuwe APK](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.2.1) werkt alleen met de ontvanger van versie 2. Je oude app en instellingen blijven apart. Voer de volgende opdrachten uit vanuit de hoofdmap van de fork in Debian.

```bash
winbox-pad/build-receiver
python3 winbox-pad/pair.py
```

1. Open **WinBox Pad 2** en typ de 32 tekens van de koppelcode in het afgeschermde veld. Tik op **Koppelen**. Houd de code privé.
2. Sluit de controller via USB aan of koppel hem met Android via Bluetooth. Beweeg de sticks. **Geen controller** betekent dat Android geen geschikte controller aan de app doorgeeft.
3. Voeg de knop **WinBox Pad 2** toe aan Snelle instellingen. Probeer op Android 13 of nieuwer de knop **Knop toevoegen** of sleep de knop zelf naar het actieve gedeelte.
4. Start `winbox-pad/run --test` vanuit Debian. Open de knop zodra het Wine-venster verschijnt. Een vinkje betekent dat de Linux-ontvanger een geldig antwoord heeft gestuurd. Test knoppen en assen in Wine. Tik op de statusbalk om de invoer te stoppen.
5. Sluit je test normaal af. Zodra de Wine-sessie klaar is, start je `winbox-pad/run "/sdcard/Download/Spel/Spel.exe"` en open je de knop opnieuw. Werkt de knop niet, zet de app en Termux:X11 naast elkaar in gesplitst scherm en geef de app focus.

**Wacht op game** betekent dat de app geen recente bevestiging heeft. Gebruik aan beide kanten versie 2. Controleer of je de juiste code hebt ingevuld. Met `python3 winbox-pad/pair.py --rotate` maak je een nieuwe code. Een al gestarte ontvanger kent de oude code tot de Wine-sessie normaal eindigt. Er is geen ondersteuning voor trilling of meerdere gamepads tegelijk.

## Build the APK

Use JDK 17, Python 3, Android SDK Platform 35 and Build Tools 35.0.0 on a supported build host. Set `ANDROID_HOME` to that SDK. A private key directory must be outside the repository and have mode 0700.

```bash
export PAD_SIGNING_DIR="$HOME/.local/share/winbox-pad-signing"
bash winbox-pad/android/build.sh
```

On Debian ARM64 the alternate `PAD_TOOLS` layout accepts a private tool tree containing `android.jar`, `r8.jar`, Debian's `usr/bin/aapt` and `usr/bin/zipalign` with their libraries, `usr/share/android-framework-res/framework-res.apk` and `usr/share/java/apksigner.jar`. This was the build route used for the published APK. Java compiles against the supplied Android API jar. The Debian resource compiler reports API 29 for the framework resources. The manifest targets API 35 and requires API 26.

The first build creates a signing key and password in `PAD_SIGNING_DIR`. Keep a private backup to sign updates. The script runs D8, packages the DEX, aligns the archive before signing and checks the signed APK for a valid signature and an uncompressed, aligned resource table. The output is `winbox-pad/build/WinBox-Pad-2.0.2.apk`. A self-signed build has a different certificate from the public build. Android will not install it as an update to an app signed with another key.

## Limits

Only gamepad events handled by the activity or Quick Settings panel are forwarded. The app uses the Android INTERNET permission for a loopback UDP socket. The protocol authenticates messages and does not encrypt button data. Android focus behavior varies by manufacturer. The release was tested with simulated controller packets and Wine probes. Physical Bluetooth, USB and Quick Settings testing remains open.

## 32-bit Xbox input check

With Clang, llvm-dlltool and lld-link on PATH, build a small Windows console program from source. Run it from a separate terminal after pairing. Open **WinBox Pad 2** in Quick Settings so the terminal does not receive stick events. The probe samples controller 0 for 150 seconds. It prints the XInput result, button mask, left and right triggers, then the X/Y axes of both sticks. A zero result means XInput read the controller. Check that the values change after two minutes. No automatic log file is written.

```bash
winbox-pad/build-xinput-check
winbox-pad/run "$PWD/winbox-pad/build/padcheck.exe"
```

| Xbox | A | B | X | Y | Start |
| --- | --- | --- | --- | --- | --- |
| Decimal mask | 4096 | 8192 | 16384 | 32768 | 16 |

### Xbox-knoppen testen

Voer bovenstaande opdrachten na het koppelen uit in een aparte terminal. De bouwstap gebruikt Clang, llvm-dlltool en lld-link. Open de knop **WinBox Pad 2** naast wifi, zodat de stick de terminal niet bedient. De test duurt 150 seconden. De eerste kolom is nul bij een geslaagde uitlezing. De tweede toont de knoppen als getal. Daarna volgen beide triggers en de vier stickassen. Probeer A en B ook na twee minuten en kijk of de waarde verandert. De test slaat geen invoer op.
