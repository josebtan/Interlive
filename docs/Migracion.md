# Migrar desde ChatPointsTTV

1. Quita el `.jar` de ChatPointsTTV y añade el de Interlive. **No** ejecutes ambos.
2. En el primer arranque, Interlive copia `plugins/ChatPointsTTV` (config, eventos, `accounts` y perfiles) a `plugins/Interlive`. La carpeta antigua no se toca. Tus `tiktok.yml` y `twitch.yml` pasan a ser el perfil `default`.
3. Vincula a cada streamer con su jugador (`/il twitch link`, `/il tiktok link <canal> <jugador>`).
4. Añade `ENABLED_WORLDS` a `config.yml` si tu mundo principal no se llama `world`.
5. Revisa tus eventos: las acciones sin objetivo afectan al streamer del evento; puedes usar `{streamer}` en vez de un nombre fijo.
6. Actualiza scripts y grupos de permisos que usen `/cpttv`, `/twitch` o `/tiktok`.

## Qué cambia respecto al original
- Chat, alertas y acciones llegan solo al streamer cuyo canal los originó.
- Etiquetas nuevas: `{streamer}` y `{random:a|b|c}`.
- Perfiles de eventos por streamer y menús dentro del juego.
- Mundos configurables por streamer.
- Sistema de modos (Diamond Search).
- Un único comando `/il`.
- Correcciones: `SOUND` ignoraba su jugador; `SPAWN` con jugador generaba mobs alrededor de todos; `TNT` fallaba sin tiempo de mecha.
- Sin comprobador de actualizaciones ni estadísticas de uso.

## Si ya usabas Interlive: el perfil `default` ahora vive en `profiles/default/`

Antes el perfil por defecto eran `tiktok.yml` y `twitch.yml` en la carpeta del plugin. Ahora está junto a los demás perfiles, en `plugins/Interlive/profiles/default/`. Al arrancar, Interlive **mueve esos archivos solo**; no tienes que hacer nada. Si editas a mano, usa la ruta nueva.
