# Troubleshooting

| Symptom | First check | Next step |
| --- | --- | --- |
| Android says “App not installed” | Use WinBox-Pad-2.7.0.apk from v0.9.0. The old 2.0 release failed resource alignment checks. | Verify the [digest, signature and alignment](RELEASE.md). Keep device protections enabled. If installation fails, record the exact message and Android version. |
| “Unexpected Transport Error” | Run `steam-arm64 --status`. When running, the reference client showed two confirmed local sockets and `connected`. | Check `local/test-loopback` and the private helper in `/root/.local/opt/steam-arm64/bin/lsof`. Never install a fake system-wide lsof or replace every response with a fixed port. |
| The command stops with exit 78 | Read the terminal message. Missing user or PID namespaces or a previous sandbox fallback are blockers. | Keep the GUI closed. Use the independent game path or SteamCMD for public metadata. More browser launch flags will not provide missing kernel isolation. |
| SteamCMD prints “No subscription” | Check whether the session is anonymous. | Respect the title's entitlement rules. For free projects, check their official standalone download. |
| Missing `GLIBC_2.38` | Check which executable is loading which Vulkan library. | Keep the newer loader and its matching libraries together in WinBox. Do not replace Debian's glibc. |
| Broken letters in OpenTTD | Check the selected video driver and blitter. | On the reference build use `openttd-winbox --opengl` or `--software` at the next normal launch. Avoid a second concurrent session. |
| A window is wider than the phone | The Steam sign-in window requested 700 by 440 pixels. | Rotate the device or use a wider view without restarting the current desktop. |
| Quick Settings missing on DeX | Open the app and choose **Start controller**. | A saved code works after an update signed with the same key. |
| Reconnecting… | The sender is retrying the local connection. | Check the game receiver first. Leave the saved code in place. |
| Touch goes to the panel | Tap **OSD off** to hide the buttons. | Use **Stop** to close the panel. Choose **Start controller** in the app. |
| DeX keyboard shown as the controller | Update to WinBox Pad 2.7.0 and open **Play → Choose controller**. | Select the physical pad and move a stick. Leave the keyboard connected. If the selected pad is offline, reconnect it or switch back to automatic selection. |
| No controller response | Check the version, pairing key, focus and receiver. | Use the [pairing checklist](../winbox-pad/README.md). A running Wine session may still have the previous controller driver or key. |
| A session exits with status 143 | The process received a termination signal. This alone does not identify who sent it. | Check available memory, application logs and process state. Do not attribute it to a GPU fault without evidence. |

## Read-only checks

```bash
timeout 3 xdpyinfo -display :1 | head -2
ps -eo pid,comm,args | grep -E '[t]ermux-x11|[l]xqt-session'
grep MemAvailable /proc/meminfo
local/steam-arm64 --status
```

The private client log directory is `/root/.local/opt/steam-arm64/client/logs`. Inspect the latest timestamps in `transport_client.txt`, `transport_steamui.txt`, `webhelper_js.txt` and `webhelper.txt`. Old errors remain in these logs after the repair. Look for connection acceptance and the UI's connected state in the **same** session. Never post raw logs, account names, QR codes, cookies or tickets.

The test device reported a failed Steam launch service when its session bus was absent. The login window could still appear. This does not establish that the Steam runtime, controller hardware, overlay or game launch services work.

If the desktop becomes unresponsive, inspect the display and process state first. Do not replace packages during that diagnosis. Preserve the desktop, shared temporary files, sockets and other applications.
