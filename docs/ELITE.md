# Elite Dangerous on Android Wi-Fi

The 64-bit Odyssey client reached **Continue → Open Play** and **Solo Play** on the reference phone. Its network log reported `ConnectToServerActivity: state=Succeeded`. The initial check stopped at mode selection. Earlier sessions later froze in the menu. With the Box64 CPU limit raised from three to four, a new session stayed connected beyond the earlier freezes. The player reported smooth play. Long-session stability and the cause of the freezes remain unverified. The current launcher uses [automatic CPU detection](GAMES.md#cpu-access-on-dex). The earlier results apply to the fixed limits.

[Galaxy S25 game list and fictional overlay previews](GAMES.md)

The tested path uses the Windows Steam client through Madeira Dock, the Frontier launcher, Wine 11, Box64 and an existing DXVK and Turnip setup. Steam app 359320 must already be installed and licensed. The repository provides the [route helper](../local/elite/routes.py) and [Wine source changes](../local/elite/wine-11.0.patch). It does not redistribute the clients or automate account login.

## Starting an existing installation

1. Connect to Wi-Fi before starting the game. Select the intended Android audio output. Close any other game using the same Steam installation.
2. On the configured desktop, open **Games → Elite Dangerous (Steam)**. Complete any sign-in challenge directly in the official window. If the launcher shows a white rectangle after Steam authentication, move the pointer over the lower centre of the rectangle. Click **Log in with Steam** only when the label appears.
3. Choose **Play** once. Loading and the intro took several minutes under emulation. Open **Continue** and check the text below **Solo Play** and **Open Play**. The orange highlight alone only identifies the selected item. A disabled mode reports a server connection problem.
4. After a network change, exit the game and its launcher and start them again to refresh the snapshot. No desktop restart is needed.

## Fullscreen on Samsung DeX

Maximize the Android Termux:X11 window first. On the configured S25, use the usual Elite shortcut and choose **Play** in Frontier. The updated launcher waits for the 64-bit game window, then requests fullscreen on the X11 desktop. **F11** toggles the viewer. Closing the viewer returns to Xephyr. Exit the game from its own menu before closing Frontier.

Elite originally filled the 1280 × 720 guest display but left part of the 1920 × 984 host desktop visible. The viewer scales the guest image to the host without changing the game resolution. A 16:9 DeX resolution avoids stretching. Android can reserve space outside the X11 window. WinBox Pad still handles the physical controller.

### Set up another existing installation

Use the [shared fullscreen viewer and build requirements](DMC5.md#build-the-fullscreen-viewer) from the repository root in Debian. The viewer lives under `local/dmc5` for compatibility with existing launchers. It does not start Steam, Frontier, Wine or an X server.

```bash
local/dmc5/build
DISPLAY=:1 python3 -IB local/dmc5/watch.py --elite :68 /absolute/private/path/to/xe-68.auth
```

Replace the example display and authority path with those of the running Elite session. The host must be `:1`. The Elite profile accepts `:65` through `:79` and a private, nonempty authority file. It looks for one visible Xephyr window titled `Elite Dangerous | Steam | WinBox` and one mapped `Elite - Dangerous (CLIENT)` window with class `elitedangerous64.exe`. The watcher waits up to about 15 minutes for sign-in and startup. If no match appears, use the original game window and check these names and the display numbers.

For automatic startup, use this pattern in a trusted Python launcher after creating the private display. Keep the parent on the host display. Pass the guest environment only to the existing game command. Use a private log file and substitute your checkout path.

```python
import runpy
import subprocess

viewer = runpy.run_path("/root/steam-arm64-termux/local/dmc5/watch.py")
with viewer["elite_view"](guest_display, guest_authority, private_log):
    result = subprocess.call(game_command, env=guest_env)
```

The viewer exits when the game window is destroyed or the launcher closes the control pipe. The test suite checks the observed window names and the switch from the launcher to the game. A hosted Linux test uses synthetic X11 windows to check the fullscreen request and scaled pixels. Actual Elite fullscreen playback on DeX still needs an in-game check.

## Why training was the only available mode

Android denied the runtime access to the normal Linux route table. An early private table contained the correct interface and subnet but listed a zero next hop. The Windows test could send a local UDP packet and find the interface. It also reported a missing gateway. The game displayed *Unable to initialise network* even though Steam, Frontier sign-in and web requests worked.

With a verified gateway in the default row, the Windows probe returned a gateway, the startup warning disappeared and the game connected to the primary server. The successful attempt required no new router mapping. A successful account login, STUN response or local UDP test alone cannot establish that the game server is reachable.

## Reproducing the route snapshot

Use this only for an existing private PRoot instance on Linux ARM64 where Android hides the real table. Run the helper from Termux before entering that instance. Keep the directory out of shared storage. On first setup, create a private working directory and an empty regular file.

```sh
umask 077
route_dir="$(mktemp -d "$HOME/elite-route.XXXXXXXX")"
touch "$route_dir/route"
python3 -IB local/elite/routes.py "$route_dir"
```

On later starts, reuse the private directory and rerun the Python command. Pass the resulting file to the game's PRoot launch arguments as `--bind "$route_dir/route:/proc/net/route!"`. If the launcher already binds a private network directory, update the route file in that directory instead. Keep IPv6 handling separate. Never write into the kernel's network files. The helper does not change host routing, DNS, firewall or router settings.

The helper checks the outgoing interface. Only on private IPv4 Wi-Fi networks using `wlan0`, it sends one empty UDP datagram toward `1.1.1.1:53` with TTL 1. It waits up to 1.1 seconds for an ICMP time-exceeded response. It accepts a first hop on the active subnet and excludes the device, network and broadcast addresses. It uses this information only for Wine's route listing. The endpoint receives no credentials, game data or DNS query.

Some routers suppress ICMP. When no hop is verified, the helper warns and writes a direct route without reusing a previous gateway. A network change during the check aborts the update. Stop the launch on a nonzero exit. Never guess a router address or publish the generated table.

## Wine compatibility on the reference device

The source patch targets the [Wine 11.0 tree](https://github.com/wine-mirror/wine/tree/wine-11.0). Run `git apply --check /absolute/path/to/wine-11.0.patch` from a clean checkout before applying it. Build the matching x86-64 Unix modules with the same Wine configuration as the runtime. Keep them private to this game and verify their digests before binding them into its PRoot. Other Wine builds can have incompatible module interfaces.

- The nsiproxy change recognizes the loopback interface and Wi-Fi when Android withholds hardware addresses. It leaves the hardware address empty.
- The Winsock change handles the PRoot hostname for the game and a diagnostic executable. The reference launcher copies its hosts file into private storage, appends the outgoing IPv4 address and the alias `winbox-elite`, then binds the copy only for the game session. Preserve all original localhost entries. Steam and the launcher retain their normal computer name. Skip this module if local name resolution already works.
- Both changes were present during the successful run. The hostname change alone had previously left the error in place. The route and hostname tests do not establish which patches other devices need.

## Verification and privacy

Run `python3 -B tests/elite.py` from the repository root for offline fixtures. They use synthetic network values. On the device, check the selected interface and gateway with a Windows adapter probe. Verify the newest game log locally for the final connection state and check the mode descriptions. Avoid posting raw logs, addresses, screenshots of account details or authentication data. Disable temporary diagnostic logging after testing.
