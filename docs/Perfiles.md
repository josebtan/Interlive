# Perfiles

Un **perfil** es un conjunto completo de archivos de eventos (`tiktok.yml` y `twitch.yml`). Tus archivos actuales son el perfil `default`; los demás viven en `plugins/Interlive/profiles/<nombre>/`.

La lista de perfiles es común, pero **cada streamer puede tener uno activo distinto** (supervivencia, minijuego A, minijuego B…). Quien no elige usa el perfil por defecto.

Un perfil también trae sus propios `MOB_GLOW`, `DISPLAY_NAME_ON_MOB`, `INGAME_ALERTS` y `CHAT_BLACKLIST`. Los ajustes de todo el módulo (como la clave de EulerStream) se leen del perfil por defecto.

## Flujo típico
```
/il profile create minijuego
# edita plugins/Interlive/profiles/minijuego/tiktok.yml y twitch.yml
/il profile minijuego NombreStreamer
/il profile reset NombreStreamer
```

- TikTok aplica el cambio al instante; el módulo de Twitch se reinicia.
- Si un perfil no tiene `tiktok.yml` (o `twitch.yml`), no ocurre nada en esa plataforma mientras se use.
- Borrar un perfil devuelve a sus streamers al perfil por defecto.
- Las elecciones se guardan en `accounts` (edítalo solo con el servidor apagado).
- Los admins gestionan perfiles también desde `/il menu > Events`; los streamers solo pueden **elegir**, no crear, renombrar ni borrar.
