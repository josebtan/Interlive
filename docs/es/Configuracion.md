# Configuración (`config.yml`)

| Opción | Por defecto | Descripción |
| --- | --- | --- |
| `ENABLE_TWITCH` | `true` | Inicia el módulo de Twitch al arrancar |
| `ENABLE_TIKTOK` | `true` | Inicia el módulo de TikTok al arrancar |
| `HIDE_LOGIN_CODES` | `false` | Oculta los códigos de login del chat (solo se ven al pasar el ratón) |
| `IGNORE_OFFLINE_STREAMERS` | `false` | Ignora eventos si el streamer no está en directo |
| `ENABLED_WORLDS` | `[world]` | Mundos donde funcionan los eventos. `"*"` = todos |
| `SHOW_CHAT` | `true` | Muestra el chat del directo en el chat del juego (solo al streamer correspondiente) |
| `LOG_EVENTS` | `true` | Imprime los eventos en la consola |
| `INGAME_ALERTS` | `chat` | `none`, `chat`, `title` o `all` |
| `MOB_GLOW` | `true` | Los mobs generados brillan |
| `DISPLAY_NAME_ON_MOB` | `true` | El mob lleva el nombre del espectador |

## Mundos
Un evento solo ocurre si el streamer está en uno de sus mundos. `ENABLED_WORLDS` es la lista por defecto; cada streamer puede elegir los suyos en `/il menu > Events > Worlds`. El chat del directo no se ve afectado.

> Si tu mundo principal no se llama `world`, añade `ENABLED_WORLDS` o los eventos no funcionarán.

## `locales.yml`
Contiene todos los textos que imprime el plugin (registro de eventos, títulos, subtítulos). Edítalo para traducir o personalizar. Si lo borras se regenera al reiniciar.

## Otros ajustes
- `EULERSTREAM_API_KEY` (en `tiktok.yml`): tu propia clave de EulerStream para evitar límites de uso. Se lee del perfil por defecto.
- `CHAT_BLACKLIST`, `MOB_GLOW`, `DISPLAY_NAME_ON_MOB` e `INGAME_ALERTS` pueden sobreescribirse dentro de cada perfil.
- `MANAGE_CHANNEL_POINT_REWARDS` (en `twitch.yml`): muestra/oculta y completa automáticamente las recompensas creadas por el plugin.
