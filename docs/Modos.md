# Modos

Un **modo** es una actividad interactiva que un streamer inicia desde `/il menu > Modes`. Cada modo tiene su archivo en `plugins/Interlive/modes/`, su menú y sus acciones para los eventos:

```
MODE {nombre del modo} {acción} [argumentos]
```
Las acciones se ignoran si el modo no está activo para ese streamer.

## Diamond Search (`diamond-search`)

El streamer fija una meta de diamantes y lo inicia desde el menú. Una barra de jefe muestra el progreso; cada mena de diamante minada suma uno y, mientras está activo, **mina al instante**.

Acciones para los espectadores:
```
MODE diamond-search progress +3      # suma 3 (negativo resta)
MODE diamond-search vein [bloques]   # convierte los bloques que mira el streamer en una veta de diamante
```

Al llegar a la meta muestra un título, puede ejecutar comandos (p. ej. dar premio) y se detiene.

### `modes/diamond-search.yml`
| Opción | Defecto | Descripción |
| --- | --- | --- |
| `GOAL` / `MIN_GOAL` / `MAX_GOAL` | 10 / 1 / 1000 | Meta por defecto y límites |
| `INSTA_MINING` | `true` | Minado instantáneo |
| `BOSSBAR_TITLE`, `BOSSBAR_COLOR`, `BOSSBAR_STYLE` | — | Aspecto de la barra (colores: BLUE, GREEN, PINK, PURPLE, RED, WHITE, YELLOW; estilos: SOLID, SEGMENTED_6/10/12/20) |
| `BOSSBAR_COMPLETE_TITLE`, `BOSSBAR_COMPLETE_COLOR` | — | Aspecto al completar |
| `VEIN_SIZE` | 6 | Bloques de la veta |
| `VEIN_MAX_DISTANCE` | 50 | Distancia máxima de mirada |
| `VEIN_REPLACEABLE` | lista | Bloques que la veta puede sustituir (nunca toca construcciones ni cofres) |
| `COMPLETE_TITLE`, `COMPLETE_SUBTITLE` | — | Texto al completar |
| `COMPLETE_COMMANDS` | `[]` | Comandos de consola, p. ej. `give {streamer} minecraft:diamond_block 1` |
| `STOP_ON_COMPLETE` | `true` | Detiene el modo al completar |
| `STOP_DELAY` | 10 | Segundos que se mantiene la barra antes de parar |

Los textos aceptan códigos de color (`&a`, `&b`…) y `{CURRENT}`, `{GOAL}`, `{streamer}`. Los cambios se aplican con `/il reload`.
