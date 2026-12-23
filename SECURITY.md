# Security and privacy

**Do not log in through an unsandboxed Steam browser.** The Linux reference client disabled its own Chromium sandbox after a failed browser start. The transport fix did not fix that isolation problem. We stopped the client before login and blocked subsequent graphical starts on the reference device.

In the [Windows Steam experiment](docs/WINDOWS-STEAM.md), Wine 11 accepted a request to lower a test program’s integrity level and still reported High. [The test and source references](docs/ARCHITECTURE.md#graphical-steam-on-the-galaxy-s25) explain why this leaves isolation unverified. It does not show a Windows Steam sandbox fallback. A separate prefix and X11 window keep settings and displays apart. They cannot provide an operating-system security boundary. Keep account information out of scripts and use a supported device for sensitive account operations.

The [optional S25 example](docs/S25-RUNTIME.md) downloads third-party archives, checks pinned hashes and executes the AppImage extractor, Box64 and Wine locally. Review the sources, versions and local modifications before use. Pinning a package does not provide security updates. It is the user's responsibility to review newer releases before using this setup for sensitive data.

## Reporting an issue

Use [GitHub private vulnerability reporting](https://github.com/jeffreyrijnsburger/steam-arm64-termux/security/advisories/new). Include the affected release, platform, expected behavior, observed impact and a minimal reproduction with synthetic data. Report the latest 0.x release or current main. This community project cannot guarantee a response deadline.

Do not post account credentials, QR codes, auth tickets, SteamIDs, pairing codes, private APK builds, private signing keys, password files or full logs. If a pairing code is shared, rotate it and retire the old receiver session. For an exposed Steam credential, use a trusted Steam client or the official account recovery site.

## Trust boundaries

- **Steam UI.** [Chromium's Linux sandbox](https://chromium.googlesource.com/chromium/src/+/HEAD/sandbox/linux/README.md) relies on several kernel mechanisms. PRoot can simulate an operation succeeding without a real namespace change. This fork checks that the namespace identifiers change in a child. It refuses startup on missing support or recorded fallback. This is a conservative preflight, not a guarantee of effective isolation on other devices. A Steam update or direct execution of Valve binaries can bypass launcher assumptions. Never use browser sandbox disabling flags or turn on a setuid helper as a workaround.
- **Files and processes.** Private directories, separate prefixes and a nonzero UID reduce accidental interference. Termux processes under the same Android app UID are not mutually isolated. Wine can access the host filesystem, particularly through the games prefix's `Z:` mapping. Only launch code you trust. Do not place keys in public storage.
- **Network.** The loopback helper reads connection metadata only for the local Steam checks. It is private to this installation. It is not a firewall. Steam and SteamCMD communicate with Valve. The APK sends controller events to localhost only. An HMAC protects message authenticity and includes the timestamp. It does not encrypt the event data.
- **Distribution.** The repository contains source, build instructions and pinned references. Valve's proprietary clients, third-party runtime archives, game files, personal APKs and Wine prefixes must remain outside it. A checksum identifies content but does not prove that the contents are benign. A valid APK signature does not establish that a third-party mirror is trustworthy.
- **Updates.** Review changed checksums against trusted sources. Steam updates itself after bootstrap. The local audit covers a subset of files from a particular build. It is not an audit of every dependency or future update.

The Android app's setup field is masked, excluded from autofill and saved instance state, and protected against ordinary screenshots. Backup is disabled. Pairing data lives in private Android preferences and a mode-0600 file on Debian. Rooted or compromised devices and other code running with the same UID can still expose these files.
