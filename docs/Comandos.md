# Comandos

Todo cuelga de `/il` (alias `/interlive`). Los antiguos `/cpttv`, `/twitch` y `/tiktok` ya no existen.

## General

| Comando | Descripción |
| --- | --- |
| `/il help` | Lista de comandos |
| `/il status` | Versión, perfil por defecto y estado de los módulos Twitch y TikTok (con botones de recarga y documentación) |
| `/il reload` | Reinicia el plugin y recarga los archivos |
| `/il menu` | Menú de administrador, o el panel propio del streamer |
| `/il set <jugador> <permiso> [true\|false\|unset]` | Asigna un permiso de Interlive (`@s`, `@a` permitidos) |
| `/il test [tiktok\|twitch]` | **Acceso directo a las pruebas** de eventos de tu propio canal (también para streamers). Ver [Pruebas de eventos](#pruebas-de-eventos) |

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
Los regalos con espacios van entre comillas: `"Heart Me"`. También se admiten comillas en regalos de una palabra: `"Rose"`.

## Pruebas de eventos

Sirven para probar tus eventos sin estar en directo.

**Para streamers:** `/il test` abre directamente la lista de eventos de tu canal (si tienes TikTok y Twitch vinculados, primero eliges el canal). `/il test tiktok` o `/il test twitch` abre ese canal. Haz clic en un evento para lanzarlo; en los regalos de TikTok, clic izquierdo = x1, derecho = x5, Shift + clic = x10. Un administrador puede usar `/il test <jugador>` para probar los canales de otro streamer. Solo requiere el permiso `interlive.streamer`.

**Qué ocurre al probar:**
- Los likes de TikTok se disparan **al instante** (no esperan 5 segundos) y cada prueba es independiente.
- Los eventos de prueba de Twitch se ejecutan aunque el canal no esté en directo (`IGNORE_OFFLINE_STREAMERS` no les afecta).
- El plugin te dice por qué algo no se ejecutó, en lugar de no hacer nada: el jugador del canal no está conectado, tus eventos están apagados, estás en un mundo no habilitado, ningún evento coincide (por ejemplo, 15 likes cuando el mínimo es 150) o el nombre del regalo no está configurado. En este último caso te lista los que sí lo están.
- Si tienes un menú abierto, el resultado también aparece en la barra de acción.
