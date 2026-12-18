# Interlive — Documentación

🌐 **Idiomas:** [English](../Home.md) · Español (esta wiki)

Interlive conecta **Twitch** y **TikTok LIVE** con un servidor de Minecraft (Spigot, API 1.13+), pensado para servidores donde **varios streamers juegan a la vez**, cada uno con sus propios eventos, alertas y chat.

> Interlive es un fork no oficial de [ChatPointsTTV 3.1](https://github.com/GospelBG/ChatPointsTTV) de GosDev. Versión actual: `1.0.0-beta`.

## Índice

1. [Instalación](Instalacion.md)
2. [Comandos](Comandos.md)
3. [Permisos](Permisos.md)
4. [Configuración (`config.yml`)](Configuracion.md)
5. [Eventos y acciones](Eventos-y-acciones.md)
6. [Perfiles](Perfiles.md)
7. [Menús](Menus.md)
8. [Modos (módulos y Diamond Search)](Modos.md)
9. [Migrar desde ChatPointsTTV](Migracion.md)
10. [Preguntas frecuentes](FAQ.md)

## Inicio rápido

1. Pon el `.jar` en `plugins/` y arranca el servidor.
2. Da permiso de administrador (`interlive.manage`, por defecto solo operadores).
3. Cada streamer vincula su canal: `/il twitch link` o `/il tiktok link <canal> [jugador]`.
4. Dale a cada streamer `interlive.streamer` con `/il set <jugador> streamer true`.
5. Edita `profiles/default/tiktok.yml` / `twitch.yml` y recarga con `/il reload`.
6. Prueba sin estar en directo: `/il tiktok test follow <espectador> <canal>`.

Abre `/il menu` para gestionarlo todo desde el juego.
