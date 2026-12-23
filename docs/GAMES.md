# Working games on the Samsung Galaxy S25

These two Windows games ran on a Galaxy S25 using **Termux:X11 on Samsung DeX**. The device used Debian ARM64, Box64, Wine 11, DXVK and Turnip on Adreno 830. These are observations from one setup. Results can vary with software versions, cooling and the network.

In **WinBox Pad 2.5**, open **Working games** below the language selector to read the list offline. Launch a game from the Termux desktop, then choose **Start controller** in the app. **Connected** confirms that the local receiver replied. Elite checks its own server connection separately.

| Game | Result | Settings and limits |
| --- | --- | --- |
| [Devil May Cry 4 Special Edition](DMC4SE.md) | Playable with Xbox controls. Performance was uneven. | Windowed at 960 × 540 and 60 Hz. The Box64 limit was later raised from three CPUs to four. No comparative frame rate measurement yet. |
| [Elite Dangerous](ELITE.md) | The 64-bit client reached online mode selection. The player reported smooth play. | Wi-Fi with a verified gateway and a four-CPU Box64 limit. Earlier runs froze in the menu. Long sessions remain unverified. |

The player also confirmed **physical controller vibration** on this setup. The report did not identify a particular game, connection type or controller model. See [vibration setup](../winbox-pad/README.md#controller-vibration) for a local motor test.

## Controller previews

These are fictional mock-ups. The backgrounds are AI-generated illustrations. The button placement, stick markers and input colors come from the WinBox Pad drawing code with simulated input. The status chips are illustrative. No actual game footage, account information or device screenshots appear here.

### Devil May Cry 4 SE · Xbox controls

![Fictional sword fight with Xbox touch controls and the X button pressed](images/dmc4se-mockup.jpg)

### Elite Dangerous · PlayStation symbols

![Fictional spaceflight with PlayStation touch controls and an active right trigger](images/elite-mockup.jpg)

Choose **PlayStation symbols** to change the legends. Games still receive the same input mapping. Tap **OSD off** to hide the controls while leaving a physical gamepad active.
