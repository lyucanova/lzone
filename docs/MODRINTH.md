# Описание для Modrinth (вставлять в Description, формат Markdown)

## LZone

Team zone-capture battles for **Minecraft 1.20.1 (Forge)**.
Two sides, each with its own country flag, fight for capture zones. Zones fill up while players hold them, flags rise on the poles, and the HUD, minimap and full map show the whole battle.

### Features
- **Capture zones** with progress bars, contested state and points per second
- **Two capture modes per zone:** stand inside the zone, or hold right-click on the flag (with a progress bar)
- **36 country flags** on real 3D flagpoles
- **Admin Tablet** (GUI): start/stop the battle, pick countries and colors, assign players, create and tune zones
- **Random team split** in one click (or `/lzone random`)
- **Zone Wand:** select an area, resize it with Shift + mouse wheel before creating the zone
- **Minimap and full map** (`K` / `J`) with your teammates in real time, plus a 3D terrain preview of any zone
- **10 HUD styles** and 5 zone-border styles (`]` `[` `\`)

### Quick start
1. Give yourself the tools: `/lzone tablet` and `/lzone wand` (operator permission required).
2. Select an area with the wand, right-click the air, name the zone. You receive a **Zone Flag** block: place it inside the zone, the pole grows by itself.
3. Open the tablet, assign players to teams (or press **Randomize teams**), press **Start**.

### Commands (operators)
`/lzone zone create|remove|list`, `/lzone team <red|blue|none> <players>`, `/lzone start|stop|status`, `/lzone random`, `/lzone flag <zone>`, `/lzone tablet`, `/lzone wand`

### Requirements
Minecraft 1.20.1, Forge 47.4+. Must be installed on **both the server and the clients**.

---

## Описание (по-русски)

Командные бои за зоны для Minecraft 1.20.1 (Forge). Две стороны со своими флагами стран борются за зоны захвата; зоны заполняются, флаги поднимаются, а HUD, мини-карта и большая карта показывают ход боя.

Есть планшет администратора, палочка зон, рандомайзер команд, два режима захвата (стоя в зоне или удержанием ПКМ на флаге), 36 флагов стран и 3D-просмотр рельефа зоны на карте. Мод нужен и на сервере, и у игроков.
