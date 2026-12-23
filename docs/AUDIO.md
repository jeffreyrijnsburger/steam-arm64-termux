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

## If a game loses sound after a restart

First choose the intended speaker or headset in Android's media output picker and check media volume. If the private route stops responding, save and exit the game. Keep Termux:X11 and LXQt running. Use the same checkout and private setup as above. Skip `--setup` if you already ran it.

On 64-bit ARM Termux with `/system/bin/linker64` and a PulseAudio AAudio module that accepts `no_close_hack`, try the compatibility mode from Debian.

```bash
python3 -IB local/audio/route.py --compat
WINBOX_AAUDIO=compat winbox-pad/run "/sdcard/Download/Example/Game.exe"
```

The check should print `compat`. You can also use `WINBOX_AAUDIO=compat` with `local/winbox/launch`. This is a per-launch choice. Return to `WINBOX_AAUDIO=1` for the regular private outputs. Omit the variable to use the normal desktop route.

Compatibility mode creates a separate private endpoint once. It requests 48 kHz, uses the [Termux AAudio module's stop workaround](https://github.com/termux/termux-packages/blob/master/packages/pulseaudio/module-aaudio-sink.c) and starts only the private server through the Android 64-bit linker without inheriting `LD_PRELOAD`. The workaround can keep stream resources until that server exits. Use it when needed. The game is still running through the same Wine launcher.

## Check the active game stream

While the game is playing music, run these commands from the repository root in Debian. Match the mode to the one you used to launch the game. The parentheses keep the variables local to this check.

```bash
(
    export WINBOX_AAUDIO=compat
    source local/audio/select || exit 1
    timeout 3 pactl list short sinks
    timeout 3 pactl list short sink-inputs
)
```

Look for `AAudio_sink` in the `RUNNING` state and an active input. An idle sink is normal during some loading screens. These checks show the software connection. Listen on the selected Android output to verify playback.

The regular selector checks `output` and `spare`. Compatibility mode checks only `compat`. Both modes select `AAudio_sink` explicitly. They reuse a responsive server and skip occupied socket paths when starting a new one. A lock limits concurrent starts. Idle timeout is 240 seconds. The helper leaves unresponsive servers and their sockets intact. It exposes no TCP port and loads no microphone source. The cookie stays in the Termux home.

See the [DMC4 SE audio tests](DMC4SE.md#audio-on-the-reference-device) and the [DMC5 launch settings](DMC5.md#sound-on-dex).
