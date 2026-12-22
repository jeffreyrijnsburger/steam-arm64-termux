# WinBox audio on Termux

[English](#english) · [Nederlands](#nederlands)

## English

The optional WinBox route uses a private PulseAudio Unix socket and Android AAudio. It applies to `local/winbox/launch` and `winbox-pad/run`. The desktop keeps its own server. The game viewer only displays video.

Use the reference layout with native Termux, an active LXQt session on Termux:X11 display `:1`, Debian PRoot and a trusted checkout. Native Termux needs Bash, flock, timeout, pactl, PulseAudio with the AAudio sink and an existing private PulseAudio cookie. Debian needs Python 3, pactl, gdbus and setpriv. Run the following in Debian from the repository root. Setup creates a new private directory under the Termux home at `.local/state/winbox-aaudio`. It refuses to overwrite an existing setup. The second command checks the output and starts it through LXQt if necessary.

```bash
python3 -IB local/audio/route.py --setup
python3 -IB local/audio/route.py
WINBOX_AAUDIO=1 winbox-pad/run "/sdcard/Download/Example/Game.exe"
```

The example requires [the paired receiver](../winbox-pad/README.md). Another option is `WINBOX_AAUDIO=1 local/winbox/launch run /path/to/Game.exe`. Use a trusted Windows program. Omit the variable to retain the usual route. If explicitly requested audio is unavailable the wrapper stops before starting Wine.

The selector checks both private endpoints for a responsive AAudio sink. It reuses one if possible, otherwise attempts each configured service at most once. A lock prevents duplicate starts per endpoint. Idle timeout is 240 seconds. The helper does not stop existing servers or remove sockets. The setup exposes no TCP port and loads no microphone source. The cookie stays in the Termux home. A check confirms a sink is available. Verify actual playback with your speaker or headphones. See [the DMC4SE audio tests](DMC4SE.md#audio-on-the-reference-device).

## Nederlands

Met deze optie stuurt Wine geluid via een eigen PulseAudio-verbinding naar Android. De desktop behoudt zijn eigen geluidsinstellingen. De weergave van het spel verzorgt alleen het beeld.

Gebruik de [WinBox-installatie](SETUP.md) met Debian in PRoot, Termux:X11 en LXQt op scherm `:1`. Termux heeft Bash, flock, timeout, pactl, PulseAudio met AAudio en een bestaande privé-cookie van PulseAudio nodig. In Debian zijn Python 3, pactl, gdbus en setpriv nodig.

Voer de opdrachten [hierboven](#english) uit vanuit de hoofdmap van de repository in Debian. De eerste maakt eenmalig de privémap `.local/state/winbox-aaudio` in de thuismap van Termux. De tweede zoekt een werkende uitgang en kan via LXQt de geluidsservice starten. De derde start een vertrouwde game met de [gekoppelde controller](../winbox-pad/README.md#nederlands). Pas het spelpad aan. Je kunt ook `WINBOX_AAUDIO=1 local/winbox/launch run /pad/naar/Game.exe` gebruiken.

De starter probeert maximaal twee uitgangen en laat bestaande programma’s en sockets ongemoeid. Als geen van beide reageert, stopt de opdracht voor Wine start. Laat `WINBOX_AAUDIO=1` weg om je gebruikelijke instellingen te behouden. Controleer bij stilte het mediavolume en de actieve luidspreker of koptelefoon. De [testresultaten](DMC4SE.md#geluid-op-het-testtoestel) beschrijven wat op het toestel is gemeten.
