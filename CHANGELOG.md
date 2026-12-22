# Changelog

## v0.2.1

- Correct APK alignment before signing WinBox Pad 2.0.1. The v2.0 resource table started at byte 1594 and failed the Android 11 installation requirement. The corrected file passes at byte 1612.
- Check the signed archive for alignment and compression. Add regression tests for both failure modes.
- Preserve the package ID, signing certificate, controller protocol and pairing settings. Installation on a physical device still needs confirmation.

## v0.2.0

First public Adreno and WinBox Pad fork release. The fork uses its own version numbers.

- Add a Debian ARM64 launcher, portable localhost checks, a source-built robust-list adapter and a separate Vulkan hardware query.
- Resolve the earlier “Unexpected Transport Error” in the reference session by validating the live socket identity and actual ports.
- Refuse GUI startup on missing namespace support or a recorded Chromium fallback. The reference phone remains blocked for browser-based sign-in.
- Add a WinBox compatibility tool, prefix preparation, a pinned SteamCMD seed and standalone OpenTTD launcher examples.
- Introduce WinBox Pad 2 with per-installation pairing, authenticated local controller messages, freshness checks and acknowledgements. The original, device-specific controller APK is incompatible with version 2.
- Add bilingual setup notes, security guidance, AI contribution rules and portable tests.

Physical gamepads, long gaming sessions and Steam library gameplay via Proton remain unverified.
