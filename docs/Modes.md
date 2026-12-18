# Modes (modules)

A **mode** is an interactive activity that a streamer starts from `/il menu` (the *Modes* button). Modes are **modules**, and each one is a **separate addon**: an independent `.jar` that depends on Interlive. You install only the ones you want.

Every module has its configuration folder inside Interlive:

```
plugins/Interlive/
└── modules/
    └── diamondsearch/
        └── config.yml
```

To use a module, put its `.jar` in `plugins/` next to Interlive and restart. Available modules:

| Module | Jar | Folder |
| --- | --- | --- |
| Diamond Search | `Interlive-DiamondSearch-<version>.jar` | `modules/diamondsearch/` |

## Actions for events
Modules receive viewer interactions through the `MODE` action:

```
MODE {module} {action} [arguments]
```
It is ignored if the module is not active for that streamer. Module names ignore hyphens: `diamondsearch` and `diamond-search` are the same.

## Diamond Search (`diamondsearch`)

The streamer sets a diamond goal and starts it from their menu. A boss bar shows the progress and the **wins**, and each diamond ore they mine adds one (ores they placed themselves do not count).

**When started, the streamer keeps their game mode** (survival stays survival; the module never changes it) **and receives:**
- **Infinite night vision.**
- **An unbreakable pickaxe.** It cannot be dropped and disappears when the module stops.
- **Instant** mining.

**Mining while active:**
- Breaking an ordinary block breaks a **3x3 area** (on the plane the streamer faces).
- **Ores are never part of the area**: they break **one by one**.
- **Nothing drops items** (no ores, no blocks, no experience) while active.
- The area respects protection plugins and does not break chests, furnaces, spawners or unbreakable blocks.

**Wins and rounds:**
- Every time the goal is completed it adds **one win** and a **new round** starts (progress goes back to 0 after a few seconds).
- Wins **reset when the module stops**.

**Actions for viewers:**
```
MODE diamondsearch progress +3      # adds 3 (a negative number subtracts)
MODE diamondsearch vein [blocks]    # turns the blocks the streamer looks at into a diamond vein
```

### `modules/diamondsearch/config.yml`

| Option | Default | Description |
| --- | --- | --- |
| `GOAL` / `MIN_GOAL` / `MAX_GOAL` | 10 / 1 / 1000 | Default goal and limits |
| `INSTA_MINING` | `true` | Instant mining |
| `NIGHT_VISION` | `true` | Infinite night vision |
| `GIVE_PICKAXE` | `true` | Give the unbreakable pickaxe |
| `PICKAXE_MATERIAL`, `PICKAXE_NAME` | `DIAMOND_PICKAXE`, `&bDiamond Search Pickaxe` | Material and name of the pickaxe |
| `AREA_BREAK` | `true` | Break an area around the mined block |
| `AREA_RADIUS` | 1 | 1 = 3x3, 2 = 5x5 (maximum 3) |
| `AREA_ITEM_DROPS` | `false` | Whether the blocks drop items and experience |
| `ORE_ITEM_DROPS` | `false` | Whether ores drop items and experience |
| `BOSSBAR_TITLE`, `BOSSBAR_COLOR`, `BOSSBAR_STYLE` | n/a | Boss bar look (colors: BLUE, GREEN, PINK, PURPLE, RED, WHITE, YELLOW; styles: SOLID, SEGMENTED_6/10/12/20) |
| `BOSSBAR_COMPLETE_TITLE`, `BOSSBAR_COMPLETE_COLOR` | n/a | Look when completed |
| `VEIN_SIZE` | 6 | Blocks in the vein |
| `VEIN_MAX_DISTANCE` | 50 | Maximum look distance |
| `VEIN_REPLACEABLE` | list | Blocks the vein can replace (it never touches builds or chests) |
| `COMPLETE_TITLE`, `COMPLETE_SUBTITLE` | n/a | Text when the goal is completed |
| `COMPLETE_COMMANDS` | `[]` | Console commands, one per win, e.g. `give {streamer} minecraft:diamond_block 1` |
| `NEXT_ROUND_DELAY` | 5 | Seconds until the new round |
| `STOP_ON_COMPLETE` | `false` | `true` = stop the module when the goal is completed instead of starting another round |
| `STOP_DELAY` | 10 | Seconds the bar stays before stopping (only with `STOP_ON_COMPLETE`) |

Texts accept color codes (`&a`, `&b`...) and `{CURRENT}`, `{GOAL}`, `{WINS}`, `{streamer}`. Apply changes with `/il reload`. If you come from the version where Diamond Search was inside Interlive (`modes/diamond-search.yml`), the module copies that configuration the first time; check that `ORE_ITEM_DROPS` and `AREA_ITEM_DROPS` are `false` if you do not want drops.

## Writing your own module
See [Development](Development.md#writing-a-module).
