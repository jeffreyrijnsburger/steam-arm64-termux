# Working on this fork

Humans and AI agents may use, modify and redistribute original code under [LICENSE](LICENSE). Respect third-party licenses and the private data rules in [SECURITY.md](SECURITY.md). Read [README.md](README.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) first.

## Development

- Use a feature branch, semantic English commits and a pull request to this fork. Do not push directly to main. Do not change upstream or other repositories as part of a routine fix.
- Run `bash tests/ci.sh` before publishing. Report the exact checks and any missing device coverage. For a release, update `VERSION`, `CHANGELOG.md`, the English guides, and the digest and certificate in [docs/RELEASE.md](docs/RELEASE.md).
- Keep UI and CLI documentation in sync. Write all project documentation, contribution guides and release notes in English. Quote localized UI labels only when needed to identify an on-screen control. Do not mark Steam login, hardware input or gaming as tested on the basis of a socket test.
- Never commit keys, code generated from a device secret, local logs, identifying screenshots, APKs, game files, Wine prefixes or downloaded Valve binaries. Verify a public APK separately before attaching it to a release.

## Desktop operations

Preserve Termux:X11, LXQt and open applications. Use light read-only process and display checks before work affecting the session. Review scripts for indirect effects first. Never remove X11 sockets or shared temporary files, and never issue broad process termination commands. Diagnose connection problems before any repair. Limit concurrent builds and memory use on Android.

## Security

Never automate Steam credentials or weaken browser isolation, package verification or local process checks. Stop when isolation cannot be verified. Use synthetic controller input and ephemeral test keys. Do not read personal account data to debug startup.
