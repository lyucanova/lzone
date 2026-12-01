# LZone

Team zone-capture battles for **Minecraft 1.20.1 (Forge 47.4+)**.
Two sides (each represented by a country flag) fight for capture zones; zones fill up while players stand in them, flags rise on the poles, and the HUD, minimap and full map show the state of the battle.

> Командные бои за зоны для Minecraft 1.20.1 (Forge). Интерфейс пока на русском языке.

## Features
- Capture zones with progress bars, contested state and score per second
- 36 country flags rendered on a 3D flagpole (base / pole / top blocks)
- 10 HUD styles, 5 zone-border styles, minimap and full map (`J` / `K`)
- Admin Tablet (GUI) and Zone Wand for building zones without commands
- Two capture modes per zone: stand inside the zone, or hold right-click on the flag (progress bar)
- Real players on the map (your own team only), 3D terrain preview of a zone and 6 blocks around it
- Random team split in one click

## Commands (operators, permission level 2)
| Command | What it does |
|---|---|
| `/lzone zone create <name> <pos1> <pos2>` | create a zone |
| `/lzone zone remove <name>` / `zone list` | remove / list zones |
| `/lzone team <red\|blue\|none> <players>` | assign players |
| `/lzone start` / `stop` / `status` | control the battle |
| `/lzone tablet` / `wand` | get the admin tablet / zone wand |
| `/lzone random` | split all online players into teams at random |
| `/lzone flag <name>` | get the flag block for a zone (place it inside the zone) |

## Controls
`]` / `[` — HUD style · `\` — zone borders · `J` — map · `K` — minimap (rebindable in Controls)

## Building
```bash
./gradlew build
```
The jar appears in `build/libs/`. Requires JDK 17.

## License
MIT — see [LICENSE](LICENSE). 3D models are documented in [docs/МОДЕЛИ.md](docs/МОДЕЛИ.md).
