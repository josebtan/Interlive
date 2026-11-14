# Modos (módulos)

Un **modo** es una actividad interactiva que un streamer inicia desde `/il menu` (botón *Modes*). Los modos son **módulos** y cada uno es un **addon aparte**: un `.jar` independiente que depende de Interlive. Así puedes instalar solo los que quieras.

Cada módulo tiene su carpeta de configuración dentro de Interlive:

```
plugins/Interlive/
└── modules/
    └── diamondsearch/
        └── config.yml
```

Para usar un módulo, pon su `.jar` en `plugins/` junto a Interlive y reinicia. Los módulos disponibles por ahora:

| Módulo | Jar | Carpeta |
| --- | --- | --- |
| Diamond Search | `Interlive-DiamondSearch-<versión>.jar` | `modules/diamondsearch/` |

## Acciones para los eventos

Los módulos reciben las interacciones de los espectadores con la acción `MODE`:

```
MODE {módulo} {acción} [argumentos]
```
Se ignora si el módulo no está activo para ese streamer. El nombre del módulo no distingue guiones: `diamondsearch` y `diamond-search` son lo mismo.

## Diamond Search (`diamondsearch`)

El streamer fija una meta de diamantes y lo inicia desde su menú. Una barra de jefe muestra el progreso y los **wins**, y cada mena de diamante que mina suma uno (las que coloque él mismo no cuentan).

**Al activarlo, el streamer recibe:**
- **Modo aventura** (al detenerlo vuelve a su modo anterior).
- **Visión nocturna infinita.**
- **Un pico que no se rompe**, que puede romper bloques en modo aventura. No se puede tirar y desaparece al detener el módulo.
- Minado **instantáneo**.

**Minado mientras está activo:**
- Al romper un bloque corriente rompe un **área de 3x3** (en el plano que mira el streamer).
- Los **minerales nunca forman parte del área**: se rompen **uno a uno**.
- **Nada suelta objetos** (ni minerales, ni bloques, ni experiencia) mientras está activo.
- El área respeta los plugins de protección y no rompe cofres, hornos, spawners ni bloques indestructibles.

**Wins y rondas:**
- Cada vez que se completa la meta suma **un win** y empieza una **nueva ronda** (el progreso vuelve a 0 tras unos segundos).
- Los wins **se reinician al detener el módulo**.

**Acciones para los espectadores:**
```
MODE diamondsearch progress +3      # suma 3 (un número negativo resta)
MODE diamondsearch vein [bloques]   # convierte los bloques que mira el streamer en una veta de diamante
```

### `modules/diamondsearch/config.yml`

| Opción | Defecto | Descripción |
| --- | --- | --- |
| `GOAL` / `MIN_GOAL` / `MAX_GOAL` | 10 / 1 / 1000 | Meta por defecto y límites |
| `INSTA_MINING` | `true` | Minado instantáneo |
| `ADVENTURE_MODE` | `true` | Poner al streamer en modo aventura (necesita el pico). Si la versión del servidor no lo permite, se queda en su modo |
| `NIGHT_VISION` | `true` | Visión nocturna infinita |
| `GIVE_PICKAXE` | `true` | Dar el pico irrompible |
| `PICKAXE_MATERIAL`, `PICKAXE_NAME` | `DIAMOND_PICKAXE`, `&bDiamond Search Pickaxe` | Material y nombre del pico |
| `PICKAXE_CAN_BREAK` | etiquetas de pico, pala y hacha | Bloques o etiquetas (`#minecraft:...`) que el pico puede romper en modo aventura |
| `AREA_BREAK` | `true` | Romper un área alrededor del bloque minado |
| `AREA_RADIUS` | 1 | 1 = 3x3, 2 = 5x5 (máximo 3) |
| `AREA_ITEM_DROPS` | `false` | Si los bloques sueltan objetos y experiencia |
| `ORE_ITEM_DROPS` | `false` | Si los minerales sueltan objetos y experiencia |
| `BOSSBAR_TITLE`, `BOSSBAR_COLOR`, `BOSSBAR_STYLE` | — | Aspecto de la barra (colores: BLUE, GREEN, PINK, PURPLE, RED, WHITE, YELLOW; estilos: SOLID, SEGMENTED_6/10/12/20) |
| `BOSSBAR_COMPLETE_TITLE`, `BOSSBAR_COMPLETE_COLOR` | — | Aspecto al completar |
| `VEIN_SIZE` | 6 | Bloques de la veta |
| `VEIN_MAX_DISTANCE` | 50 | Distancia máxima de mirada |
| `VEIN_REPLACEABLE` | lista | Bloques que la veta puede sustituir (nunca toca construcciones ni cofres) |
| `COMPLETE_TITLE`, `COMPLETE_SUBTITLE` | — | Texto al completar la meta |
| `COMPLETE_COMMANDS` | `[]` | Comandos de consola, uno por cada win, p. ej. `give {streamer} minecraft:diamond_block 1` |
| `NEXT_ROUND_DELAY` | 5 | Segundos hasta la nueva ronda |
| `STOP_ON_COMPLETE` | `false` | `true` = detener el módulo al completar la meta en vez de empezar otra ronda |
| `STOP_DELAY` | 10 | Segundos que se mantiene la barra antes de parar (solo con `STOP_ON_COMPLETE`) |

Los textos aceptan códigos de color (`&a`, `&b`…) y `{CURRENT}`, `{GOAL}`, `{WINS}`, `{streamer}`. Los cambios se aplican con `/il reload`. Si venías de la versión en la que Diamond Search iba dentro de Interlive (`modes/diamond-search.yml`), el módulo copia esa configuración la primera vez; revisa que `ORE_ITEM_DROPS` y `AREA_ITEM_DROPS` estén en `false` si no quieres drops.

## Crear un módulo propio (desarrolladores)

Un módulo es un plugin que depende de Interlive (`depend: [Interlive]` en su `plugin.yml`):

1. Crea una clase que extienda `me.gosdev.chatpointsttv.Modes.Mode` e implemente el nombre, el icono, `isActive`, `stop`, `onAction` (las acciones `MODE`) y `openMenu`.
2. Su configuración se lee con `loadConfig(plugin)`, que usa `plugins/Interlive/modules/<id>/config.yml` y copia el `config.yml` de tu jar la primera vez.
3. Los menús se construyen con `Menus.createModeMenu(...)`, de `me.gosdev.chatpointsttv.GUI.Menus`.
4. En `onEnable` registra el modo con `ModeManager.register(this, mode)` y en `onDisable` con `ModeManager.unregister(mode)`.

El código de Diamond Search (`modules/diamondsearch/` en el repositorio) sirve de ejemplo.
