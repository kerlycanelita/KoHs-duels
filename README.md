# KoHs Duels

Minecraft duels plugin split into two modules:
- `paper`: duel gameplay system (commands, arenas, economy integration, loot handling).
- `velocity`: cross-server duel broadcast bridge.

## Development Status

## BETA 1.0 - UNDER ACTIVE DEVELOPMENT

This project is **not final** and is currently under active development.

- Features, config keys and commands can change without notice.
- Breaking changes are expected between beta updates.
- Use in production only if you accept beta instability risk.

## Features (Current)

- Player-vs-player duel requests with expiration and cooldown.
- Duel arenas with warning phase + fight phase teleports.
- Optional Vault economy penalty on duel loss.
- Loot shulker generation from loser inventory.
- Duel restrictions (commands/teleport/game mode checks).
- Paper plugin messaging channel for Velocity-wide broadcast.

## Commands (Paper)

- `/kohsduel <player|help>`
- `/kohsacept <player>`
- `/kohsdeny <player>`
- `/kohsreload`
- `/kohssetup <help|arena|reload|save>`

## Requirements

- Java 21
- Paper API `1.21.4-R0.1-SNAPSHOT` (for Paper module)
- Velocity API `3.3.0-SNAPSHOT` (for Velocity module)
- Optional: Vault + economy provider

## Build

Build Paper module:

```powershell
cd paper
.\gradlew.bat clean build
```

Build Velocity module:

```powershell
cd velocity
.\gradlew.bat clean build
```

Build outputs:
- `paper/build/libs/DuelsKoHs-1.0.0.jar`
- `velocity/build/libs/DuelsKoHs-Velocity-1.0.0.jar`

## Install

1. Put `DuelsKoHs-1.0.0.jar` in your Paper server `plugins/` folder.
2. Put `DuelsKoHs-Velocity-1.0.0.jar` in your Velocity proxy `plugins/` folder (if using proxy broadcast).
3. Start server/proxy and configure `paper/src/main/resources/config.yml` values for arenas/messages.

## Repository Scope

This repository is the **BETA 1.0** codebase for KoHs Duels.
