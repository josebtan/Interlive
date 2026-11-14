# Eventos y acciones

Cada evento es una **lista de acciones** que se ejecutan de arriba a abajo. Se definen en `tiktok.yml` y `twitch.yml`. Tras editar: `/il tiktok reload`, `/il twitch reload` o `/il reload`.

## Eventos

### TikTok
| Clave | Condición |
| --- | --- |
| `FOLLOW_EVENTS` | Lista de acciones directamente |
| `LIKE_EVENTS` | Combo mínimo de likes (ej. `150:`) |
| `GIFT_EVENTS` | Nombre del regalo tal como lo llama TikTok, en inglés y sensible a mayúsculas |
| `SHARE_EVENTS` | Lista de acciones directamente |

### Twitch
| Clave | Condición |
| --- | --- |
| `CHANNEL_POINTS_EVENTS` | Nombre exacto de la recompensa |
| `FOLLOW_EVENTS` | Lista de acciones directamente |
| `CHEER_EVENTS` | Bits mínimos |
| `SUB_EVENTS` | `TWITCH_PRIME`, `TIER1`, `TIER2`, `TIER3` |
| `GIFT_EVENTS` | Subs regaladas mínimas |
| `RAID_EVENTS` | Espectadores mínimos |

`FOLLOW_SPAM_PROTECTION` ignora follows de quienes ya seguían el canal.

### Eventos por canal
Para eventos de un canal concreto, pon las acciones dentro de una lista con el nombre del canal. Para todos los canales usa `default`.

## Acciones

```
SPAWN {ENTIDAD} [CANTIDAD] [JUGADOR]
RUN {JUGADOR | TARGET | CONSOLE} {COMANDO}
GIVE {ITEM} [CANTIDAD] [JUGADOR]
EFFECT {EFECTO | RANDOM} {FUERZA} {SEGUNDOS} [JUGADOR]
EFFECT CLEAR [JUGADOR]
DELETE {ALL | HAND | RANDOM} [JUGADOR]
SHUFFLE {ALL | JUGADOR}
FREEZE {SEGUNDOS} [JUGADOR]
SOUND {SONIDO} [JUGADOR]
TNT {CANTIDAD} [TICKS] [JUGADOR]
CUSTOM_MSG {MENSAJE}
WAIT {SEGUNDOS}
MODE {MODO} {ACCIÓN} [ARGUMENTOS]
```
`{}` obligatorio, `[]` opcional.

Notas:
- `RUN CONSOLE` ejecuta como consola; `RUN <jugador>` como ese jugador (necesita sus permisos); `RUN TARGET` como el streamer.
- `RUN` elimina **todas** las `/` del comando.
- La consola ejecuta desde el spawn del mundo. Para sonidos, mobs o partículas junto al streamer usa `execute at {streamer} run ...`.
- La fuerza de `EFFECT` empieza en 0 (0 = nivel I).
- `WAIT` solo pausa ese evento (admite decimales); no bloquea otros eventos ni streamers.
- `CUSTOM_MSG` cambia el texto de la alerta (acepta `{USER}` y `{AMOUNT}`).
- En comandos `title`, envía el subtítulo **antes** que el título.
- Una acción sin jugador objetivo (y `RUN TARGET`, `SHUFFLE ALL`) afecta solo al streamer del evento.

## Etiquetas

| Etiqueta | Valor |
| --- | --- |
| `{USER}` | Nombre del espectador |
| `{AMOUNT}` | Combo, número de regalos, bits, subs o espectadores |
| `{streamer}` | Jugador de Minecraft del streamer que originó el evento |
| `{random:a\|b\|c}` | Una opción al azar cada vez que se ejecuta la acción |
| `{TEXT}` | (Twitch) texto introducido en puntos de canal |

`{EVENT}` solo se puede usar en los textos de `locales.yml`, no en las acciones.

Con `AMOUNT > 1` la opción de `{random:...}` se elige una sola vez para todas las entidades.

## Ejemplo
```yaml
FOLLOW_EVENTS:
  - RUN CONSOLE title {streamer} subtitle {"text":"¡nuevo seguidor!","color":"white"}
  - RUN CONSOLE title {streamer} title {"text":"{USER}","color":"light_purple"}
  - GIVE {random:COOKIE|BREAD|APPLE} 1 {streamer}

GIFT_EVENTS:
  Rose:
    - SPAWN ZOMBIE {AMOUNT} {streamer}
```
