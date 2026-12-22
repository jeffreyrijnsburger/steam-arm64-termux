# WinBox audio on Termux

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
