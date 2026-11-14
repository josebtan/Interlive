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

El streamer fija una meta de diamantes y lo inicia desde su menú. Una barra de jefe muestra el progreso y cada mena de diamante que mina suma uno (las que coloque él mismo no cuentan).

**Minado mientras está activo:**
- Mina **al instante**.
- Al romper un bloque corriente rompe un **área de 3x3** (en el plano que mira el streamer) **sin soltar objetos**.
- Los **minerales nunca forman parte del área**: se rompen **uno a uno**, y sueltan sus objetos normalmente.
- El área respeta los plugins de protección y no rompe cofres, hornos, spawners ni bloques indestructibles.

**Acciones para los espectadores:**
```
MODE diamondsearch progress +3      # suma 3 (un número negativo resta)
MODE diamondsearch vein [bloques]   # convierte los bloques que mira el streamer en una veta de diamante
```

Al llegar a la meta muestra un título, puede ejecutar comandos (p. ej. dar un premio) y se detiene.

### `modules/diamondsearch/config.yml`

| Opción | Defecto | Descripción |
| --- | --- | --- |
| `GOAL` / `MIN_GOAL` / `MAX_GOAL` | 10 / 1 / 1000 | Meta por defecto y límites |
| `INSTA_MINING` | `true` | Minado instantáneo |
| `AREA_BREAK` | `true` | Romper un área alrededor del bloque minado |
| `AREA_RADIUS` | 1 | 1 = 3x3, 2 = 5x5 (máximo 3) |
| `AREA_ITEM_DROPS` | `false` | Si los bloques rotos por el módulo sueltan objetos |
| `ORE_ITEM_DROPS` | `true` | Si los minerales que mina el streamer sueltan objetos |
| `BOSSBAR_TITLE`, `BOSSBAR_COLOR`, `BOSSBAR_STYLE` | — | Aspecto de la barra (colores: BLUE, GREEN, PINK, PURPLE, RED, WHITE, YELLOW; estilos: SOLID, SEGMENTED_6/10/12/20) |
| `BOSSBAR_COMPLETE_TITLE`, `BOSSBAR_COMPLETE_COLOR` | — | Aspecto al completar |
| `VEIN_SIZE` | 6 | Bloques de la veta |
| `VEIN_MAX_DISTANCE` | 50 | Distancia máxima de mirada |
| `VEIN_REPLACEABLE` | lista | Bloques que la veta puede sustituir (nunca toca construcciones ni cofres) |
| `COMPLETE_TITLE`, `COMPLETE_SUBTITLE` | — | Texto al completar |
| `COMPLETE_COMMANDS` | `[]` | Comandos de consola, p. ej. `give {streamer} minecraft:diamond_block 1` |
| `STOP_ON_COMPLETE` | `true` | Detiene el módulo al completar |
| `STOP_DELAY` | 10 | Segundos que se mantiene la barra antes de parar |

Los textos aceptan códigos de color (`&a`, `&b`…) y `{CURRENT}`, `{GOAL}`, `{streamer}`. Los cambios se aplican con `/il reload`. Si venías de la versión en la que Diamond Search iba dentro de Interlive (`modes/diamond-search.yml`), el módulo copia esa configuración la primera vez.

## Crear un módulo propio (desarrolladores)

Un módulo es un plugin que depende de Interlive (`depend: [Interlive]` en su `plugin.yml`):

1. Crea una clase que extienda `me.gosdev.chatpointsttv.Modes.Mode` e implemente el nombre, el icono, `isActive`, `stop`, `onAction` (las acciones `MODE`) y `openMenu`.
2. Su configuración se lee con `loadConfig(plugin)`, que usa `plugins/Interlive/modules/<id>/config.yml` y copia el `config.yml` de tu jar la primera vez.
3. Los menús se construyen con `Menus.createModeMenu(...)`, de `me.gosdev.chatpointsttv.GUI.Menus`.
4. En `onEnable` registra el modo con `ModeManager.register(this, mode)` y en `onDisable` con `ModeManager.unregister(mode)`.

El código de Diamond Search (`modules/diamondsearch/` en el repositorio) sirve de ejemplo.
