# Build, verify and release

The fork version is independent of Valve's build number, upstream Termux package versions and the Android app version. The first public fork release is `v0.2.0`. Its app is WinBox Pad 2.0, version code 2, package `io.github.jeffreyrijnsburger.winboxpad`.

## Verify the public Android package

Download `WinBox-Pad-2.apk` and `SHA256SUMS` from the [release](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.2.0). Run the following in a directory containing those files.

```bash
sha256sum --check SHA256SUMS
apksigner verify --verbose --print-certs WinBox-Pad-2.apk
```

| Identity | SHA-256 |
| --- | --- |
| APK | `997363cb2b65415f0210b8bb7790f2e0ee9b7e57205ffa5ac38ae487cb341ded` |
| Signing certificate | `752eb35887cb817d032e05e314985a527589af592274dafe76e5fe367a857503` |

Compare the **certificate** digest, not the public key digest. APK signature schemes v2 and v3 were verified. A new local build uses your own signing identity and will have different digests. The release key and password remain outside Git. Never send a maintainer a private keystore or passphrase.

## Local and CI tests

From the checkout run `bash tests/ci.sh`. Requirements are Python 3.11+, Bash, Git, GCC, glibc, JDK 17, SDL2 2.24+ and libcrypto development files. The suite validates the pinned manifest format, unsafe archive path rejection, the GUI guard, the Android permission list, Wine prefix separation and the live/closed localhost fixture. Java generates a sample frame, C checks it and returns an authenticated acknowledgement for Java to verify. Tests include stale, malformed, tampered and duplicate messages.

The `test` workflow runs on Ubuntu 24.04 with read-only repository access. It does not sign Android releases or authenticate to Steam. A green check does not stand in for a real device test.

## Android and device checks

1. Follow [the APK build guide](../winbox-pad/README.md#build-the-apk). Use a private signing directory and a trusted toolchain. Verify the app ID, version, permissions, certificate and checksum.
2. Check the receiver in Debian with `winbox-pad/build-receiver`. Use an ephemeral pairing code for lab tests. Verify the return to neutral after stopping input.
3. Test the Android activity and tile with a real USB or Bluetooth controller when available. Record Android version, controller model, input path, observed behavior and whether the on-device test was actually run.
4. For Steam changes, run `local/check` and `local/test-loopback` on the configured host. The optional `python3 local/audit.py` requires the matching cached archives and installed client. Stop at a failed sandbox check. Do not sign in as part of CI.
5. On the reference device, verify X11 and LXQt before and after each run. Keep CPU and memory load low. Preserve all unrelated applications.

## Publish from protected main

Use a feature branch and a pull request in this fork. Confirm the correct base, read the final diff and resolve discussions. Wait for the required check on the current head. Squash merge and verify the resulting main commit. Create the tag from that exact commit. Publish the generic APK and checksum file only after checking that neither contains private pairing material. Attach no signing keys, Steam files or device-specific packages. Record known limitations in the release notes.
