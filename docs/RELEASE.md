# Build, verify and release

The fork version is independent of Valve's build number, upstream Termux package versions and the Android app version. Release `v0.9.0` ships WinBox Pad 2.7.0, version code 11, package `io.github.jeffreyrijnsburger.winboxpad`.

The certificate matches 2.6.0. The resource table starts at byte 4256. The app ID and pairing format are unchanged. Permissions are unchanged from 2.6.0. Open the app and choose **Start controller** to test panel launch on DeX. A Galaxy S25 user confirmed that the Bluetooth DualSense worked alongside a separate keyboard on DeX after the 2.6.0 update. The 2.7.0 layout, USB and Bluetooth input, reconnect behavior and vibration still need a device check. Game vibration is off by default. In separate Wine tests, 32-bit and 64-bit XInput programs produced two distinct motor values and a stop command at a simulated receiver peer. The player confirmed physical controller feedback on the earlier Galaxy S25 setup. See the [test steps](../winbox-pad/README.md#controller-vibration).

## Verify the public Android package

Download `WinBox-Pad-2.7.0.apk` and `SHA256SUMS` from the [release](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.9.0). Run the following in a directory containing those files.

```bash
sha256sum --check SHA256SUMS
zipalign -c -v 4 WinBox-Pad-2.7.0.apk
apksigner verify --verbose --print-certs WinBox-Pad-2.7.0.apk
```

| Identity | SHA-256 |
| --- | --- |
| APK | `115d11dcb783c9da248b4ace3356b7e4c7b4aec843d547ffc40e49cf8b9df122` |
| Signing certificate | `752eb35887cb817d032e05e314985a527589af592274dafe76e5fe367a857503` |

Compare the **certificate** digest. Check the final signed APK with `python3 winbox-pad/android/check_resources.py /path/to/WinBox-Pad-2.7.0.apk` from the checkout. The table must be uncompressed and aligned on a four-byte boundary. [Android 11 installation requirements](https://developer.android.com/about/versions/11/behavior-changes-11#compressed-resource-file) explain why a valid signature alone is insufficient. Run these checks before publishing, then repeat them on the downloaded release. APK signature schemes v2 and v3 were verified. A new local build uses your own signing identity and will have different digests. The release key and password remain outside Git. Never send a maintainer a private keystore or passphrase.

## Local and CI tests

From the checkout run `bash tests/ci.sh`. Requirements are Python 3.11+, Bash, Git, GCC, glibc, JDK 17, SDL2 2.24+ and libcrypto, X11, XRender, XComposite, XDamage and XTest development files. The suite validates the pinned manifest format, unsafe archive path rejection, the GUI guard, the Android permission list, Wine prefix separation and the live/closed localhost fixture. Java generates a sample frame, C checks it and returns an authenticated acknowledgement for Java to verify. Tests include stale, malformed, tampered and duplicate messages.

The audio tests create private fixtures and simulate a silent sink, timeout and fallback. The workflow also runs `winbox-pad/build-xinput-check` with Clang, LLVM and LLD.

The `test` workflow runs on Ubuntu 24.04 with read-only repository access. It does not sign Android releases or authenticate to Steam. A green check does not stand in for a real device test.

## Android and device checks

For 2.7.0, check that a clean installation starts in English even with Android set to Dutch. Choose **Settings → Language → Nederlands** and verify all three entries under **Games**. Resize the window between narrow and wide layouts. Check that the selected tab stays visible. Open the replacement form, enter a dummy draft and press Back. Confirm the saved code still works and the draft is gone. Reopen the app and check the remembered language, connection state and OSD. Return to **English** and check the Quick Settings path. On upgrade, verify saved pairing, vibration and controller labels. Keep a DeX keyboard attached, connect a DualSense, select it under **Play → Choose controller** and move both sticks. Check the preview and button highlights with both sets of symbols. Press keyboard arrows and check that they do not activate gamepad buttons. Unplug the pad, verify that no other device takes over, then reconnect and check input and vibration.

1. Follow [the APK build guide](../winbox-pad/README.md#build-the-apk). Use a private signing directory and a trusted toolchain. Verify the app ID, version, permissions, certificate and checksum.
2. Check the receiver in Debian with `winbox-pad/build-receiver`. Use an ephemeral pairing code for lab tests. Verify the return to neutral after stopping input.
3. Test the Android activity and tile with a real USB or Bluetooth controller when available. Record Android version, controller model, input path, observed behavior and whether the on-device test was actually run.
4. For Steam changes, run `local/check` and `local/test-loopback` on the configured host. The optional `python3 local/audit.py` requires the matching cached archives and installed client. Stop at a failed sandbox check. Do not sign in as part of CI.
5. On the reference device, verify X11 and LXQt before and after each run. Keep CPU and memory load low. Preserve all unrelated applications.

## Publish from protected main

Use a feature branch and a pull request in this fork. Confirm the correct base, read the final diff and resolve discussions. Wait for the required check on the current head. Squash merge and verify the resulting main commit. Create the tag from that exact commit. Publish the generic APK and checksum file only after checking that neither contains private pairing material. Attach no signing keys, Steam files or device-specific packages. Record known limitations in the release notes.
