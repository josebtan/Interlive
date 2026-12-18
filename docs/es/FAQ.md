# Preguntas frecuentes

**Los eventos no hacen nada.**
Comprueba que: el canal esté vinculado a un jugador conectado; el streamer esté en uno de sus mundos habilitados (`ENABLED_WORLDS`); los eventos no estén desactivados en el menú; y que el nombre del regalo o recompensa coincida exactamente. Revisa la consola: avisa cuando se ignora un evento porque el streamer está desconectado o en un mundo no habilitado. Cuando los eventos están apagados (los de todos o los de ese streamer) se ignoran sin avisar.

**¿Cómo pruebo sin hacer un directo?**
Con `/il tiktok test ...` o `/il twitch test ...` (ver [Comandos](Comandos.md)), o desde el menú del streamer (Events > Test).

**El streamer no puede usar comandos.**
Solo puede usar `/il menu`. Para el resto necesita `interlive.manage`.

**Un regalo de TikTok no se detecta.**
El nombre debe ser el que usa TikTok, en inglés y respetando mayúsculas.

**Me limita TikTok.**
Usa tu propia clave de EulerStream (`EULERSTREAM_API_KEY` en `tiktok.yml`).

**¿Puedo usar el plugin en una versión antigua?**
Está compilado contra la API de Spigot 1.13.1. Algunos comandos de los ejemplos (variantes de lobo, `warden`, `deepslate`) requieren versiones más recientes de Minecraft.

**¿Dónde reporto un problema?**
En los *Issues* del repositorio. El proyecto está en beta y las funciones multi-streamer aún no se han probado en un servidor real con streamers simultáneos.

**El módulo Diamond Search no aparece en el menú.**
Es un addon aparte: pon `Interlive-DiamondSearch-<versión>.jar` en `plugins/` junto a Interlive y reinicia. Se ve en *Modes*.
