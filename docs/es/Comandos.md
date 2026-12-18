# Comandos

Todo cuelga de `/il` (alias `/interlive`). Los antiguos `/cpttv`, `/twitch` y `/tiktok` ya no existen.

## General

| Comando | Descripción |
| --- | --- |
| `/il help` | Lista de comandos |
| `/il status` | Versión, perfil por defecto y estado de los módulos Twitch y TikTok (con botones de recarga y documentación) |
| `/il reload` | Reinicia el plugin y recarga los archivos |
| `/il menu` | Menú de administrador, o el panel propio del streamer |
| `/il test [streamer]` | Abre directamente el menú para probar eventos. Los streamers prueban los suyos; los admins pueden indicar un streamer |
| `/il set <jugador> <permiso> [true\|false\|unset]` | Asigna un permiso de Interlive (`@s`, `@a` permitidos) |

## Perfiles
Ver [Perfiles](Perfiles.md).

| Comando | Descripción |
| --- | --- |
| `/il profile` | Lista perfiles y el que usa cada streamer |
| `/il profile <nombre>` | Perfil por defecto |
| `/il profile <nombre> <streamer>` | Perfil de un streamer (canal vinculado o nombre del jugador) |
| `/il profile <nombre> all` | Perfil para todos, borrando elecciones individuales |
| `/il profile reset <streamer>` | El streamer vuelve al perfil por defecto |
| `/il profile create <nombre>` | Crea un perfil copiando el por defecto |
| `/il profile rename <nombre> <nuevo>` | Renombra un perfil |
| `/il profile delete <nombre>` | Borra un perfil |

Nombres de perfil: 1–32 caracteres entre letras, números, `-` y `_` (algunas palabras como `default` están reservadas).

## Twitch (`/il twitch ...`)

| Comando | Descripción |
| --- | --- |
| `link` | Vincula un canal de Twitch al jugador que ejecuta el comando |
| `unlink [usuario]` | Quita una cuenta (o todas) y sus credenciales |
| `accounts` | Gestiona las cuentas vinculadas |
| `status` | Estado del módulo Twitch |
| `createreward <usuario>` | Crea una recompensa personalizada de puntos de canal |
| `start` / `stop` / `reload` | Controla el módulo |
| `test <tipo> ...` | Simula un evento |

Tipos de `test`:
```
/il twitch test channelpoints <quien> <canal> <recompensa> [texto]
/il twitch test follow  <usuario> <canal>
/il twitch test cheer   <usuario> <canal> <bits>
/il twitch test sub     <usuario> <canal> <plan>
/il twitch test subgift <usuario> <canal> <cantidad>
/il twitch test raid    <usuario> <canal> <espectadores>
```

## TikTok (`/il tiktok ...`)

| Comando | Descripción |
| --- | --- |
| `link <canal> [jugador]` | Conecta al LIVE de un canal y lo asocia a un jugador |
| `unlink [canal]` | Desconecta un LIVE (o todos) |
| `accounts` | Gestiona las cuentas vinculadas |
| `status` | Estado del módulo TikTok |
| `start` / `stop` / `reload` | Controla el módulo |
| `test <tipo> ...` | Simula un evento |

Tipos de `test`:
```
/il tiktok test follow <espectador> <canal>
/il tiktok test like   <espectador> <canal> <cantidad>
/il tiktok test gift   <espectador> <canal> <regalo> <cantidad>
/il tiktok test share  <espectador> <canal>
```
Los regalos con espacios van entre comillas: `"Heart Me"`.
