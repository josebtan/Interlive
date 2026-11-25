# Menús

Todo se abre con **`/il menu`**. Según los permisos se muestra un menú u otro:

- **`interlive.manage`** (admin): el menú de administración.
- **`interlive.streamer`** (sin `manage`): el menú del propio streamer.

## Menú del streamer

Controla solo la cuenta del streamer que lo abre.

| Opción | Qué hace |
| --- | --- |
| **Estado del live** | ONLINE/OFFLINE, con cada canal y si el jugador está conectado y en un mundo donde funcionan los eventos. Se actualiza al hacer clic. |
| **Eventos** | Entra al submenú de eventos (abajo). Muestra si están ON/OFF y la configuración en uso. |
| **Modes** | Las actividades disponibles (módulos). Se configuran, inician y detienen desde aquí. |
| **Reiniciar conexión** | Reconecta su LIVE de TikTok; si tiene canal de Twitch, se reinicia el módulo de Twitch (unos segundos para todos los de Twitch). |

### Submenú de eventos
- **Configuraciones de eventos**: lista para elegir la que usa el streamer, o volver a seguir la de por defecto. Los streamers **no pueden crear, renombrar ni borrar** configuraciones.
- **Eventos ON/OFF**: pausa solo los eventos de este streamer (su chat y su conexión siguen).
- **Mundos**: los mundos donde funcionan sus eventos (si no elige, se usa `ENABLED_WORLDS`).
- **Probar eventos**: lista directamente los eventos de la configuración en uso (de todos sus canales) y los lanza con tu nombre como espectador. También se abre con `/il test`. Avisa si los eventos se ignorarían ahora (streamer desconectado, mundo no habilitado, eventos apagados).

## Menú de administración

| Opción | Qué hace |
| --- | --- |
| **Streamers** | Lista de los streamers registrados, con sus canales y estado. Al hacer clic abres el menú individual de cada uno (el mismo que ve el streamer). Abajo están los botones para arrancar o parar los módulos de TikTok y Twitch. |
| **Events** | Lista de configuraciones de eventos: **crear** (copia de la de por defecto), **renombrar**, **borrar** (con confirmación), usar como por defecto o usar para todos. También el interruptor de eventos de todos los streamers. |
| **Modes** | Qué está corriendo en cada módulo, con botones para detenerlo. |
| **Restart** | Reinicia todo el plugin (equivale a `/il reload`). |

Los nombres de las configuraciones nuevas o renombradas se escriben en el chat; escribe `cancel` para volver.
