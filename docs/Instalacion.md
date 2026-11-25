# Instalación

## Requisitos
- Servidor Spigot/Paper compatible con la API **1.13** o superior.
- Java 11 o superior (para compilar: Java 11+ y Maven).
- Una cuenta de Twitch y/o un canal de TikTok con LIVE.

## Pasos
1. Descarga los `.jar` desde la sección *Releases* del repositorio (cada push a la rama `streamer-mode` genera una release automática): `Interlive-<versión>.jar` es el plugin y `Interlive-DiamondSearch-<versión>.jar` es el módulo Diamond Search (opcional). También puedes compilarlos con `mvn install` y `mvn -f modules/diamondsearch/pom.xml package`.
2. Copia el plugin (y los módulos que quieras) a `plugins/` y **reinicia** el servidor. Los módulos son addons aparte y necesitan que Interlive esté instalado.
3. Se crean los archivos en `plugins/Interlive/`: `config.yml`, `locales.yml`, la carpeta `profiles/default/` (con `tiktok.yml` y `twitch.yml`) y la carpeta `modules/`, donde cada módulo guarda su configuración (por ejemplo `modules/diamondsearch/config.yml`).
4. **No** uses a la vez ChatPointsTTV e Interlive: conectarían dos veces a los mismos directos. Ver [Migración](Migracion.md).

## Vincular a un streamer

| Plataforma | Comando | Quién es el streamer |
| --- | --- | --- |
| Twitch | `/il twitch link` | El jugador que ejecuta el comando |
| TikTok | `/il tiktok link <canal> [jugador]` | Quien ejecuta el comando, o el jugador indicado |

- En TikTok el canal va en minúsculas y sin `@`.
- Desde la consola hay que indicar siempre el jugador.
- El vínculo se guarda en el archivo `accounts`. Sin vínculo se usa el jugador que se llame igual que el canal.
- Si el streamer no está conectado, sus eventos se ignoran (y se registra en consola).

## Primera prueba
```
/il tiktok test follow espectador micanal
/il twitch test follow espectador micanal
```
El canal debe estar vinculado a un jugador **conectado** o el evento se ignora.
