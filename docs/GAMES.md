# Working games on the Samsung Galaxy S25

These three Windows games ran on a Galaxy S25 using **Termux:X11 on Samsung DeX**. The device used Debian ARM64, Box64, Wine 11, DXVK and Turnip on Adreno 830. These are observations from one setup. Results can vary with software versions, cooling and the network.

Open **Working games** below the language selector to read the offline list. WinBox Pad 2.6.0 includes all three entries. With a DeX keyboard attached, select the gamepad under **Choose controller**. Launch a game from the Termux desktop, then choose **Start controller** in the app. **Connected** confirms that the local receiver replied. Elite checks its own server connection separately.

| Game | Result | Settings and limits |
| --- | --- | --- |
| [Devil May Cry 4 Special Edition](DMC4SE.md) | Playable with Xbox controls. Performance was uneven. | Windowed at 960 × 540 and 60 Hz. The Box64 limit was later raised from three CPUs to four. No comparative frame rate measurement yet. |
| [Devil May Cry 5](DMC5.md) | The x64 game reached its menu and rendered a loading screen with DXVK on Adreno 830. | DirectX 11 and fullscreen scaling on DeX. The menu test used a Box64 limit of eight. No FPS comparison or verified cloud upload. |
| [Elite Dangerous](ELITE.md) | The 64-bit client reached online mode selection. The player reported smooth play. | Wi-Fi with a verified gateway and a four-CPU Box64 limit. Earlier runs froze in the menu. Long sessions remain unverified. [Fullscreen setup](ELITE.md#fullscreen-on-samsung-dex). |

The player confirmed that WinBox Pad 2.6.0 recognized a Bluetooth DualSense while a DeX keyboard remained connected and separate. The player also confirmed **physical controller vibration** on this setup. The report did not identify a particular game, connection type or controller model. See [vibration setup](../winbox-pad/README.md#controller-vibration) for a local motor test.

## CPU access on DeX

The current WinBox game launchers set [`BOX64_MAXCPU=0`](https://github.com/ptitSeb/box64/blob/main/docs/USAGE.md#box64_maxcpu) to detect the CPU count automatically. The table above describes earlier test runs. For an existing custom launcher, replace any fixed `BOX64_MAXCPU` assignment **after** loading `env.sh` and **before** starting Box64. This applies on the next launch. The separate SteamCMD installer retains its own limit.

On the test S25, a small x86-64 program reported eight online CPUs in automatic mode, even when its Linux affinity allowed only six. Android can change the allowed CPUs while the game runs. The device has eight physical cores with one hardware thread each. The two fastest cores are numbered 6 and 7.

1. In DeX, bring the **Termux terminal** to the front for about ten seconds. Switch back to **Termux:X11** and keep the terminal open. This sequence temporarily gave the test process access to all eight CPUs. It is not a permanent setting.
2. In Debian, run `ps -Ao pid,comm` to find the game process. Replace `PID` below with its number. Read the values again after changing window focus or opening the controller panel.

```bash
cat /proc/PID/cpuset
grep Cpus_allowed_list /proc/PID/status
```

On this device the probe went from `/foreground` with `0-5` to `/top-app` and then `/foreground-boost` with `0-7`. A request for all eight CPUs from the restricted group still returned six. The list shows where that thread can run. Other threads may differ. These checks do not measure frame rate.

## Controller previews

These are fictional mock-ups. The backgrounds are AI-generated illustrations. The button placement, stick markers and input colors come from the WinBox Pad drawing code with simulated input. The status chips are illustrative. No actual game footage, account information or device screenshots appear here.

### Devil May Cry 4 SE · Xbox controls

![Fictional sword fight with Xbox touch controls and the X button pressed](images/dmc4se-mockup.jpg)

### Elite Dangerous · PlayStation symbols

![Fictional spaceflight with PlayStation touch controls and an active right trigger](images/elite-mockup.jpg)

Choose **PlayStation symbols** to change the legends. Games still receive the same input mapping. Tap **OSD off** to hide the controls while leaving a physical gamepad active.
