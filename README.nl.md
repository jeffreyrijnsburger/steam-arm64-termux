# Steam ARM64 voor Termux · Adreno en WinBox Pad

[English](README.md) · [Controller koppelen](winbox-pad/README.md) · [Installatie](docs/SETUP.md) · [Beveiliging](SECURITY.md)

Deze onafhankelijke fork onderzoekt hoe je Windows-games op een ARM64-telefoon speelt. Je kunt een vertrouwd Windows-programma met Box64 en Wine starten. Een tweede route verbindt de Linux ARM64-client van Steam met die omgeving. WinBox Pad 2 geeft aanrakingen en de invoer van één Android-controller door aan Wine.

**Begin met een losse game of de controller.** Steam bereikte het aanmeldvenster en de verbindingsfout is verholpen. Daarna bleek dat Steam zelf de Chromium-sandbox had uitgeschakeld. Daarom blokkeert de starter de grafische client op het geteste toestel. Een afzonderlijke Windows-client via Madeira Dock bereikte het menu van [Devil May Cry 4 SE](docs/DMC4SE.md#nederlands). De nieuwe schermweergave is beschikbaar voor bestaande installaties. Proton is niet getest. Deze fork vereist een bestaande WinBox-omgeving en wordt niet door Valve onderhouden.

**Installatie op Android** — Kies `WinBox-Pad-2.3.0.apk`. In versie 2.0 stond de resourcetabel op de verkeerde positie. Je koppelcode blijft geldig. Met de eerdere ontvanger blijven de knoppen werken. Laat de beveiliging van je toestel aan.

**WinBox Pad 2.3.0** opent het paneel rechtstreeks vanuit de Android-app. Open op DeX **WinBox Pad 2** en kies **Controller starten**. Je opgeslagen code blijft geldig. Werk de APK bij en bouw de ontvanger opnieuw. Zet **Controllertrilling** aan en tik op **Trilling testen**. Android moet de trilmotor van je controller herkennen. De telefoon zelf trilt niet.

De aanraakknoppen werken ook zonder fysieke controller. De knop in de snelle instellingen is optioneel. Tik op **OSD** om te spelen of de invoer van je controller te zien. **OSD uit** verbergt de knoppen en houdt je fysieke controller verbonden. [Bediening en beperkingen](winbox-pad/README.md#nederlands).

[Geluid via Android](docs/AUDIO.md#nederlands) · [Xbox-knoppen 150 seconden testen](winbox-pad/README.md#xbox-knoppen-testen)

Gebruik [WinBox Pad 2 met PPSSPP](docs/PPSSPP.md#nederlands) voor een Bluetooth- of USB-controller in de Linux-emulator. De gids behandelt ook geluid en wisselen naar Windows-games.

## Wat is er anders en wat heb ik eraan?

| Onderdeel | Wat verandert er? | Wat merk je daarvan? |
| --- | --- | --- |
| Debian in Termux | De oorspronkelijke port bouwt op een eigen glibc-omgeving voor Termux. Deze fork werkt in Debian ARM64 via PRoot en compileert de nodige aanpassingen lokaal. | Je behoudt je bestaande LXQt-desktop. Steam krijgt aparte mappen voor instellingen, bibliotheken en tijdelijke bestanden. |
| Verbinding met Steam | De oorspronkelijke controle noemt een vaste doelpoort. De nieuwe controle gebruikt de echte lokale poorten en controleert het proces, de gebruiker en de geopende verbinding. | De melding “Unexpected Transport Error” verdween en beide delen van de Steam-interface kregen verbinding. |
| Opstarten | De fork bouwt de vervanging voor de ontbrekende Linux-functie voor robuuste vergrendelingen uit de broncode. | De client komt voorbij de eerdere crash. |
| Adreno 830 | Het hulpprogramma waarmee Steam de GPU opvraagt gebruikt de nieuwere bibliotheken van WinBox. DXVK vertaalt Direct3D naar Vulkan. Zink verzorgt OpenGL via Vulkan. | De GPU-test herkende de Adreno 830. De browser en het spel kunnen verschillende grafische instellingen gebruiken. |
| Beveiliging | De oude installatiepaden met een vertrouwde externe pakketbron en uitgeschakelde controles zijn geblokkeerd. De basisbestanden van Valve worden gecontroleerd. | Bij ontbrekende browserisolatie stopt de starter met code 78. Voer geen accountgegevens in als Steam de sandbox uitschakelt. |
| Windows-games | De nieuwe startoptie geeft een lokaal Windows-programma door aan WinBox. De oorspronkelijke Steamworks-brug blijft uit. | Losse games kunnen werken. Spellen die Steam, DRM of anti-cheat vereisen kunnen weigeren. |
| Controller | De Android-app en Linux-ontvanger gebruiken een eigen koppelcode en controleren de herkomst en ouderdom van berichten. | Eén USB- of Bluetooth-controller kan via Android als virtuele controller in Wine verschijnen. De APK bevat geen persoonlijke koppelcode. |

De eerste proeven waren gebaseerd op [v0.1.5](https://github.com/moio9/steam-arm64-termux/releases/tag/v0.1.5). De gepubliceerde fork bouwt voort op [commit 9782c51](https://github.com/moio9/steam-arm64-termux/commit/9782c5154cf6217661b05bed30b160556f8c7885). De [oorspronkelijke handleiding](UPSTREAM.md) is bewaard ter vergelijking. Gebruik voor deze fork de [nieuwe installatiehandleiding](docs/SETUP.md).

## Zo begin je

1. Controleer in Debian met `winbox --info` en `winbox --test` of de bestaande WinBox-omgeving de GPU ziet. De fork bevat geen Wine, Box64, stuurprogramma's of games.
2. Start een vertrouwd Windows-spel met `winbox "/sdcard/Download/Spel/Spel.exe"`. Pak eerst alle bestanden van het spel uit.
3. Wil je een gamepad gebruiken, volg dan [de Nederlandse stappen voor WinBox Pad 2](winbox-pad/README.md#nederlands). Je hebt zowel de [APK](https://github.com/jeffreyrijnsburger/steam-arm64-termux/releases/tag/v0.5.0) als de nieuwe ontvanger nodig.
4. Met `steam-arm64 --status` controleer je de lokale Steam-verbinding. Bij een blokkade kun je met `steamcmd-winbox` de console gebruiken als die al is ingericht. Gasttoegang geeft geen recht op alle downloads.

## Resultaten en beperkingen

De Windows-tests voor Direct3D 11 werkten in 32 en 64 bits. De losse 32-bits Windows-versie van OpenTTD 16.0 gaf met OpenGL een goed leesbaar menu. De eerste sessies eindigden onverwacht. Langdurig spelen is niet aangetoond. De game kwam van het OpenTTD-project zelf. SteamCMD gaf voor de anonieme download “No subscription”.

De XInput-tests ontvingen gesimuleerde knoppen en assen in 32 en 64 bits. Een fysieke controller gaf in de Wine-sessie A, B, X, Start, de linkerstick en de rechtertrigger door. Het verbindingstype is niet vastgesteld. Trilling op een fysieke controller is nog niet bevestigd. De ontvanger ondersteunt één controller tegelijk.

Zie [de technische uitleg](docs/ARCHITECTURE.md), [problemen oplossen](docs/TROUBLESHOOTING.md) en [beveiliging](SECURITY.md). Mensen en AI-assistenten zijn welkom volgens de [bijdragerichtlijnen](CONTRIBUTING.md). Ook beheerders werken via een pull request naar de beschermde branch `main`.
