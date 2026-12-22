# PPSSPP and WinBox Pad 2

[English](#english) · [Nederlands](#nederlands)

## English

Use a paired Bluetooth or USB controller with the **Linux SDL2** edition of PPSSPP in an existing Debian PRoot desktop. The Android app stays at 2.3.0. Open **WinBox Pad 2 → Controller starten** after opening the emulator and give the Android panel focus. On DeX you can hide the OSD and keep using the physical pad.

The emulator reads a virtual SDL2 controller directly. The Windows route still presents XInput through Wine. Both receivers use the same local port and key. Exit the previous game normally before switching. If you see **Wacht op game**, check the launcher log for `WinBox Gamepad SDL ready (controller)`. A busy port or missing key leaves keyboard input available. Keep the existing pairing unless you have deliberately rotated the key.

### Setup in Debian

Use a trusted extracted PPSSPP bundle that already works with Vulkan, the sharun launcher and SDL2 2.24 or newer. The reference layout is `/opt/emu/ppsspp`. Install the Debian development packages for SDL2 and OpenSSL, GCC, pkg-config, patchelf and pulseaudio-utils. Follow the [pairing guide](../winbox-pad/README.md#english) if this is your first controller. Run these commands at the root of the fork while PPSSPP is closed.

```bash
local/ppsspp/build /opt/emu/ppsspp/shared/lib/libSDL2-2.0.so.0
install -m 600 local/ppsspp/session.sh "$HOME/.local/opt/ppsspp-pad/session.sh"
```

Source the helper inside the Debian emulator launcher after selecting the GPU and before starting AppRun. Use the same Debian home directory as the pairing tool. Replace any previous Termux audio probe in the guest with the check below. Keep the existing GPU, display and game arguments.

```bash
source "$HOME/.local/opt/ppsspp-pad/session.sh" || exit 1
ppsspp_audio || { echo "Desktop audio unavailable" >&2; exit 1; }
if ppsspp_controller; then
    ppsspp_shoulders || echo "Check shoulder mappings" >&2
fi
exec /opt/emu/ppsspp/AppRun --graphics=vulkan --fullscreen "$@"
```

For launchers that supervise a private GPU server, keep the existing AppRun call and cleanup in place. The helper uses Debian's pactl with the Termux Unix socket. A native Termux probe inside PRoot returned a protocol error on that same working socket. Avoid restarting shared desktop audio from the game launcher. Keep temporary data and shared memory private to the emulator and expose the existing X11 directory to the guest.

### Controls and rollback

| DualSense | SDL | PSP |
| --- | --- | --- |
| Cross, Circle, Square, Triangle | A, B, X, Y | Cross, Circle, Square, Triangle |
| D-pad, left stick | D-pad, left stick | D-pad, analog stick |
| L1 or L2, R1 or R2 | Left or right shoulder | L, R |
| Options, Create | Start, Back | Start, Select |

Triggers also press the matching shoulder above half travel. The optional helper extends only the two known original shoulder bindings in controls.ini and keeps a backup before changing them. For custom layouts use PPSSPP's control mapping screen. Rebuild the private library after a bundle upgrade. To revert, remove the controller helper calls and restore the saved controls.ini.before-pad while the emulator is closed if you want to undo the mappings. The original bundle stays intact.

### Evidence

PPSSPP 1.20.4 launched through Venus on Adreno 830 with an active PulseAudio stream. A Bluetooth DualSense worked through a temporary digital translation in an already running game. The persistent SDL route passed tests with synthetic input and the bundled SDL 2.32.8 loader. Physical analog gameplay and vibration in PPSSPP still need verification. See the [SDL controller mapping](https://github.com/hrydgard/ppsspp/blob/v1.20.4/SDL/SDLJoystick.cpp) and [input loop](https://github.com/hrydgard/ppsspp/blob/v1.20.4/SDL/SDLMain.cpp) in that PPSSPP release.

## Nederlands

Met deze uitbreiding ontvangt de Linux-versie van PPSSPP de invoer van WinBox Pad 2 rechtstreeks via SDL2. Voor Windows-games blijft Wine de Xbox-invoer verzorgen. Je kunt je bestaande Android-app 2.3.0 en koppelcode blijven gebruiken.

1. Sluit de vorige game normaal af. Er kan maar één ontvanger tegelijk op de lokale poort luisteren.
2. Gebruik voor de eerste installatie de twee codeblokken onder [Setup in Debian](#setup-in-debian). Je hebt een werkende uitgepakte PPSSPP-versie met sharun, Vulkan en SDL2 vanaf 2.24 nodig. Bouw met GCC, pkg-config, patchelf en de Debian-ontwikkelpakketten voor SDL2 en OpenSSL. Installeer pulseaudio-utils voor de geluidscontrole. [Koppel de app](../winbox-pad/README.md#nederlands) als dat nog nodig is.
3. Voeg de hulpfuncties in de Debian-starter vlak voor AppRun toe. Behoud de bestaande GPU-instellingen en de afsluitcode van je eigen GPU-server. De geluidscontrole gebruikt pactl van Debian op de bestaande Termux-socket. Laat het gedeelde desktopgeluid tijdens starten en afsluiten met rust.
4. Verbind de controller via Bluetooth of USB, open PPSSPP en kies **WinBox Pad 2 → Controller starten**. Geef het paneel focus. Op DeX blijft je fysieke controller actief met **OSD uit**. Bij **Wacht op game** controleer je de koppeling en of de starter `WinBox Gamepad SDL ready (controller)` meldt.

De vier symboolknoppen en de linkerstick volgen de PSP-indeling. L1 en R1 bedienen de schouderknoppen. L2 en R2 doen hetzelfde vanaf halverwege. Options is Start en Create is Select. De helper vult alleen de bekende standaardregels voor de schouderknoppen aan. Pas afwijkende indelingen aan in PPSSPP.

Bouw de bibliotheek opnieuw na een update van PPSSPP. Om terug te gaan verwijder je de aanroepen voor de controller uit de starter. Zet zo nodig bij gesloten emulator controls.ini.before-pad terug als controls.ini. De originele emulator blijft intact.

Op de testtelefoon startte PPSSPP 1.20.4 met Vulkan op de Adreno 830 en een actieve audiostream. De DualSense werkte via Bluetooth met tijdelijke digitale bediening. De nieuwe SDL-route is getest met gesimuleerde invoer en de meegeleverde SDL 2.32.8. Analoog spelen en trillen met een echte controller zijn voor die route nog niet bevestigd.
