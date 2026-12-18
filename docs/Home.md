# Interlive Wiki

**Interlive** connects **Twitch** and **TikTok LIVE** to a Minecraft server (Spigot / Paper, API 1.13+). Viewers' follows, likes, gifts, subs, cheers, raids and channel-point rewards trigger things in the game: spawn mobs, give items, apply effects or run any command.

It is built for servers where **several streamers play at the same time**. Each streamer is fully independent: their chat, alerts and event actions only reach their own Minecraft player, and each one can use a different set of events.

> **Interlive is an unofficial fork of [ChatPointsTTV 3.1](https://github.com/GospelBG/ChatPointsTTV) by GosDev.** It is not affiliated with, endorsed or supported by the original author, Twitch, TikTok or Mojang. Both projects are licensed under GPL-3.0. Current version: `1.0.0-beta`.

🌐 **Languages:** English (this wiki) · [Español](es/Home.md)

## Start here

| I want to... | Go to |
| --- | --- |
| Get a working setup in 10 minutes | [Quick Start](Quick-Start.md) |
| Install the plugin and link streamers | [Installation](Installation.md) |
| See every command | [Commands](Commands.md) |
| Understand permissions | [Permissions](Permissions.md) |
| Tune `config.yml` | [Configuration](Configuration.md) |
| Define what happens on follows, gifts, likes... | [Events and Actions](Events-and-Actions.md) |
| Copy ready-made examples | [Cookbook](Cookbook.md) |
| Give each streamer different events | [Profiles](Profiles.md) |
| Manage everything from in-game menus | [Menus](Menus.md) |
| Run interactive activities (Diamond Search) | [Modes](Modes.md) |
| Replace ChatPointsTTV | [Migration from ChatPointsTTV](Migration-from-ChatPointsTTV.md) |
| Fix a problem | [Troubleshooting and FAQ](Troubleshooting-and-FAQ.md) |
| Know what external services it uses | [External Services and Privacy](External-Services-and-Privacy.md) |
| Build it or write a module | [Development](Development.md) |

## What Interlive adds over ChatPointsTTV

- **Independent streamers:** chat, alerts and actions only reach the streamer whose LIVE triggered them.
- **New tags:** `{streamer}` and `{random:a|b|c}`.
- **Event profiles:** a complete set of events per streamer (survival, minigame A, minigame B...).
- **In-game menus** for admins and streamers (`/il menu`).
- **Worlds per streamer:** choose where events are allowed.
- **Modes:** interactive activities as separate addon modules (first one: Diamond Search).
- **SPAWN options:** `LIFETIME`, `TAME`, `AGE` and `COLLAR`, with persistent lifetimes that survive restarts.
- **One command:** everything under `/il`.
- **No update checker and no usage statistics.**

## Status

Interlive is in **beta**. The multi-streamer features are built to be safe by design, but have had limited testing with many simultaneous streamers. Please [open an issue](https://github.com/josebtan/Interlive/issues) if you find a problem.
