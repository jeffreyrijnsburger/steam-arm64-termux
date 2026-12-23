# Devil May Cry 4 Special Edition on Termux

## English

This is a device report and a viewer for an existing installation. The public viewer works with an already running game. It never signs in, downloads games, reads Steam configuration or changes the X server resolution. It does not provide Proton or a Steam client.

[Galaxy S25 game list and fictional overlay previews](GAMES.md)

The player used Xbox controls in Termux:X11 on Samsung DeX. Performance was borderline at the original three-CPU limit. A later profile allowed four CPUs. The current launcher uses [automatic CPU detection](GAMES.md#cpu-access-on-dex). No comparative frame rate measurement was made.

### Playing

1. On the configured device, open **Games → Devil May Cry 4 SE (Steam)** in LXQt. The local launcher is called `dmc4se`. Startup took up to two minutes. Keep the game windowed. The working game settings were 960 × 540 and 60 Hz. No FPS benchmark was run.
2. Open **WinBox Pad 2** and choose **Start controller**. For a DualSense, select **Settings → PlayStation symbols** before opening the panel. You can also add a shortcut with **Add to Quick Settings** on supported devices. Keep the small panel open above the game.
3. The fullscreen viewer keeps the aspect ratio. Tap green **A** to send Enter or red **B** to send Escape. The buttons provide menu controls. The physical controller still goes through WinBox Pad and XInput. Press F11 to leave the viewer. This keeps the original game session alive. Exit the game from its own menu after saving.
4. If controller movement goes to a terminal, bring the game forward and reopen the small Android panel. **Connected** confirms communication with the local receiver. Test the actual buttons. The game can also run with a keyboard.

### What changed

SteamCMD installed the licensed Windows game, app 329050, build 24329835. A direct Wine launch and SteamCMD's `app_run` both exited with code 53. Steamworks could not find a running client.

The device experiment used a separately built [Madeira Dock](https://github.com/125hz/madeira-dock/tree/8c98616a68c45857c1b0fd1bc58268249b3aa3aa) and Valve's original Windows client library from package 1769731672. The archive digest, supported DLL hash and Valve signature were checked. Valve confirmed an online session, the game license and the installation path. The original game opened with Box64, Wine 11, DXVK 2.7.1, Turnip and Adreno 830. The Linux browser isolation guard remains enabled. Dock uses version-specific private client interfaces. Unknown versions must fail closed. No client, sign-in automation, personal configuration, credential files or game content is distributed here.

The first two starts on a narrow portrait display exited with 0xC0000005. The successful run used a separate 1280 × 720 Xephyr display with local X authorization, TCP disabled and no host input grab. The game used its own window inside Wine. The viewer presents that window's rendering area through XComposite and XRender, avoiding a desktop-wide mode change. The viewer updates on damage, at most about 30 times per second. It targets the focused game on the separate display. The A and B touch controls send keyboard actions. Keyboard navigation is passed through while the viewer has focus.

The menu and loading screen rendered. A separate 32-bit XInput reader in the running Wine session received a physical left stick, right trigger, A, B, X and Start. The transport type was not recorded. The player later confirmed controller vibration on this setup without naming a specific title. Game-specific vibration, sound, latency and long sessions remain unverified.

### Build the viewer

On Debian use the development files for X11, XRender, XComposite, XDamage and XTest, plus Python 3 and xwininfo. In a checkout, run the following from the repository root. Supply the private authority file of the nested display as the argument.

```sh
local/view/build
DISPLAY=:1 python3 local/view/watch.py /absolute/path/to/xe.auth
```

The example requires the host X11 display on `:1` and an already authorized Xephyr on `:63` titled `DMC4SE | WinBox`. Keep the authority file private with mode 0600. The viewer expects the game's own Wine window and a visible game surface. It only works with this arrangement. Use a dedicated display and trusted programs. X11 clients with the same authority are not isolated. A window name is a selection aid, not proof of identity. Never remove X11 sockets to free a display.

### Audio on the reference device

Wine logged an unavailable default ALSA device when the original private PulseAudio endpoint stopped accepting connections. The desktop only exposed a null sink. The local launcher now checks for an AAudio output on a private, cookie-authenticated Unix socket before starting Wine. It can select a second private endpoint if the first fails. Selection happens at launch. No changes to the desktop audio server are needed.

Separate 32-bit WinMM and XAudio2 probes produced nonzero samples on the private AAudio sink monitor at 48 kHz stereo. The second probe used the signed Microsoft XAudio2 library from the installed game. The probes did not start the game. Speaker output, real game music and effects still need a listening test. Check Android media volume and the selected output if the game stays silent. The viewer itself carries no audio.
