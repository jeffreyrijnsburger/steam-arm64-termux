# Contributing

People and AI agents are welcome to contribute code, documentation, tests, translations and reviews. AI assistance is explicitly allowed. The person submitting a change remains responsible for the result, its licenses and its test evidence.

## Before opening a pull request

1. Read [README.md](README.md), [SECURITY.md](SECURITY.md) and [AGENTS.md](AGENTS.md). Use a feature branch in this fork. Check the base repository before submitting a PR. GitHub may otherwise suggest the original project.
2. Keep the change focused. Use an English semantic title such as `fix(pad): drain delayed acknowledgements`. Explain the user-visible difference and what you tested. Distinguish a device test from a simulation. List untested hardware.
3. Run `bash tests/ci.sh` with Bash, Python 3.11+, JDK 17, GCC, SDL2 development headers and OpenSSL development headers. This uses synthetic data. No Steam account, Android device or signing key is needed. Hardware-specific changes need the relevant manual checks described in [docs/RELEASE.md](docs/RELEASE.md).
4. Update English and Dutch guides for user-facing changes. Keep command names, file paths and security warnings consistent. Do not copy upstream installation advice into this fork without checking it against the current launcher.
5. Review the diff for tokens, cookies, personal paths, APKs and private material. Never upload captures of login screens. Use [private reporting](SECURITY.md) for security issues.

## Protected main

Every change goes through a pull request, including changes by admins. The branch must be current with main. The GitHub Actions `test` job must succeed and conversations must be resolved. Squash merge keeps history linear. No second person's approval is required by the branch rule. Force pushes and branch deletion are disabled. Do not bypass these settings or weaken the checks to land a change.

## Licensing and account integrity

Contributions to original code follow the [MIT license](LICENSE). Keep original third-party notices and the [licensing map](LICENSING.md). Do not publish Valve client binaries, Steamworks SDKs, game files, Wine prefixes, system packages or private runtime dumps. Do not fabricate game ownership, tickets, entitlements, process ownership or anti-cheat state. Changes to the Steam bridge require independent review. The bridge remains disabled in this fork.

## Nederlands

Bijdragen met AI zijn toegestaan. Controleer zelf de wijzigingen, licenties en tests. Werk op een aparte branch en open een pull request naar deze fork. Beschrijf duidelijk wat er verandert en wat je op een toestel of met simulatie hebt getest. De beveiliging van `main` geldt ook voor beheerders.
