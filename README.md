<img src="icon.png" alt="Interlive icon" style="width: 3vw; float: left"/>

<h1>Interlive</h1>

> **Interlive is an unofficial fork of [ChatPointsTTV 3.1](https://github.com/GospelBG/ChatPointsTTV) by GosDev**, renamed and extended for servers with several streamers. It is not affiliated with, endorsed or supported by the original author. For the original plugin, use the [original repository](https://github.com/GospelBG/ChatPointsTTV).

## Documentation

The documentation lives in the [`docs/`](docs/Home.md) folder (English, with a [Spanish version](docs/es/Home.md)): [quick start](docs/Quick-Start.md), [installation](docs/Installation.md), [commands](docs/Commands.md), [permissions](docs/Permissions.md), [configuration](docs/Configuration.md), [events and actions](docs/Events-and-Actions.md), [cookbook](docs/Cookbook.md), [profiles](docs/Profiles.md), [modes](docs/Modes.md) and [troubleshooting](docs/Troubleshooting-and-FAQ.md).

## About the original project

ChatPointsTTV is a Spigot plugin that connects a Twitch channel or a TikTok LIVE with a Minecraft server. You set up what happens in the game when something happens on the stream (follows, subscriptions, cheers, raids, channel point rewards, likes, gifts, shares...): spawn mobs, give items, apply effects or run any command. The [documentation of the original project](https://gosdev.me/chatpointsttv/install/) covers the basics, and most of it also applies to Interlive.

## What Interlive changes

Interlive is made for servers where **several streamers play at the same time** and share one set of event rules, each one being fully independent from the others.

### Independent streamers

- The stream chat, the in-game alerts and the event actions only reach the streamer whose channel triggered them. Before, they went to every player with a permission.
- Each channel is linked to its Minecraft player when you link the account, and it is saved in the `accounts` file:
  - `/il twitch link`: the player running the command is the streamer.
  - `/il tiktok link <channel> [player]`: the player running the command, or the one given.
  - Without a saved link, the player named like the channel is used. Accounts that were already linked keep working: link them again (`/il tiktok link <channel> <player>`) or add the `streamers` section to `accounts`.
- Actions without a target player (and `RUN TARGET`, `SHUFFLE ALL`) affect the streamer of the event only.
- If the streamer isn't online, the event is ignored (and logged in the console).

### New tags

- `{streamer}`: the Minecraft player of the streamer whose LIVE triggered the event. Works in every action, e.g. `RUN CONSOLE give {streamer} diamond`.
- `{random:a|b|c}`: one of the options, picked at random each time an action runs, e.g. `SPAWN {random:ZOMBIE|SPIDER|CREEPER} {AMOUNT} {streamer}`.

### Event profiles

- A profile is a complete set of event files (`tiktok.yml` and `twitch.yml`). Every profile, including `default`, lives in `plugins/Interlive/profiles/<name>/` (an existing `tiktok.yml` and `twitch.yml` in the plugin folder are moved to `profiles/default/` automatically).
- The list of profiles is shared, but **each streamer can have a different one active** (survival, a minigame, another minigame...). Streamers without their own use the default profile.
- A profile also brings its own `MOB_GLOW`, `DISPLAY_NAME_ON_MOB`, `INGAME_ALERTS` and `CHAT_BLACKLIST`.
- TikTok applies a profile change right away; the Twitch module restarts to apply it.

### In-game menus (`/il menu`)

`/il test` opens the test menu directly: the events of the configuration the streamer uses, ready to fire.

One command, two menus depending on the permissions:

- **Admin menu** (`interlive.manage`):
  - **Streamers**: every registered streamer with their channels and live status. Click one to open their individual menu. It also has the buttons to start or stop the TikTok and Twitch modules.
  - **Events**: the list of event configurations. Create new ones (a copy of the default), rename, delete, choose the default one or use one for everyone, and switch the events of every streamer on or off.
  - **Modes**: what is running in each mode, with buttons to stop them.
  - **Restart**: restarts the whole plugin.
- **Streamer menu** (`interlive.streamer`): the individual menu of the streamer's own account only:
  - **Live status**: online or offline, with each channel.
  - **Events**: on/off, the list of event configurations to choose from, the worlds where their events work, and a test menu. Streamers can't create, rename or delete configurations: that is up to the admins.
  - **Modes**: the activities they can do (Diamond Search), to configure, start and stop.
  - **Restart connection**: reconnects the streamer's TikTok LIVE (and restarts the Twitch module if they have a Twitch channel).

Admins can open the individual menu of any streamer. The test menu lists the events of the configuration in use and fires them with your name as the viewer. Names for new or renamed configurations are typed in the chat.

### Worlds

`ENABLED_WORLDS` in `config.yml` is the default list of worlds where events work (default: `world`; `"*"` allows every world). **Each streamer can choose their own worlds** in their menu (Events > Worlds). An event only happens if the streamer is in one of their worlds. The stream chat isn't affected.

### Modes (modules)

A mode is an interactive activity a streamer can do, started from the menu (Modes). **Modes are modules delivered as addons**: separate jars that depend on Interlive, so you install only the ones you want. Each module has its own folder in `plugins/Interlive/modules/<module>/` with its configuration, its own menu, and its own actions for the events:

```
MODE {module} {action} [arguments]
```

The actions are ignored if the module isn't running for the streamer.

**Diamond Search** (`Interlive-DiamondSearch.jar`, `modules/diamondsearch/`):
- The streamer sets a goal of diamonds to find, and starts it from the menu.
- A boss bar shows the progress and the **wins**. Every diamond ore the streamer mines adds one. Every time the goal is completed the wins go up and a new round starts; the wins are reset when the module stops.
- While it's on, the streamer keeps their game mode (it is never changed) and gets infinite night vision and an unbreakable pickaxe, and mines instantly, breaking a 3x3 area. Ores are never part of the area: they are mined one by one. Nothing drops any items. Everything is given back when it stops.
- The viewers can interact through the events:
  - `MODE diamondsearch progress +3`: adds to the progress (a negative number removes).
  - `MODE diamondsearch vein [blocks]`: turns the blocks the streamer is looking at into a diamond vein.
- Everything is configurable in `modules/diamondsearch/config.yml` (rewards per win, bar, vein, drops...).

### Configuration

- The default `tiktok.yml` is a fully documented example that only uses vanilla commands and every tag. `twitch.yml` and `config.yml` explain the new options too.
- Settings that affect a whole module (like the EulerStream API key) are read from the default profile.

### One command

Everything is under `/il` (alias `/interlive`), including `/il twitch ...` and `/il tiktok ...`. The old `/cpttv`, `/twitch` and `/tiktok` commands no longer exist, so they can't clash with other plugins.

### Fixes

- `SOUND` ignored its target player.
- `SPAWN` with a target player spawned mobs around every online player.
- `TNT` failed when no fuse time was given.

## Commands and permissions

| Command | What it does |
| --- | --- |
| `/il menu` | Opens the admin menu, or the streamer's own panel for streamers |
| `/il test [streamer]` | Opens the menu to test events directly (streamers test their own) |
| `/il profile` | Lists the profiles and the one each streamer uses |
| `/il profile <name>` | Sets the default profile |
| `/il profile <name> <streamer>` | Sets the profile of one streamer (a linked channel or their player name) |
| `/il profile <name> all` | Sets the profile for everyone, resetting individual choices |
| `/il profile reset <streamer>` | Makes a streamer follow the default profile again |
| `/il profile create <name>` | Creates a profile as a copy of the default one |
| `/il profile rename <name> <new name>` | Renames a profile |
| `/il profile delete <name>` | Deletes a profile (its streamers go back to the default one) |
| `/il tiktok link <channel> [player]` | Links a TikTok LIVE and its streamer |
| `/il twitch link` | Links a Twitch channel to the player running the command |
| `/il help` | Lists every command |

| Permission | Use |
| --- | --- |
| `interlive.manage` | Admin: every command and the admin menu (default: operators) |
| `interlive.streamer` | `/il menu` for the streamer's own panel (`/il set <player> streamer true`) |
| `interlive.target`, `interlive.broadcast` | No longer used |

The permissions of ChatPointsTTV (`chatpointsttv.manage` and `chatpointsttv.streamer`) still work: they grant the new ones.

## Upgrading from ChatPointsTTV

1. Remove the ChatPointsTTV jar and add the Interlive one. Don't run both: they would connect to the same streams twice.
2. On the first start, Interlive copies `plugins/ChatPointsTTV` (config, events, `accounts` and profiles) to `plugins/Interlive`. The old folder is left untouched. Your `tiktok.yml` and `twitch.yml` become the default profile.
3. Link each streamer to their player (see above).
4. Add `ENABLED_WORLDS` to your `config.yml` if your main world isn't called `world`. Until then, events only work in `world`.
5. Review your events: actions without a target now affect the streamer of the event, and you can use `{streamer}` instead of a fixed player name.
6. Update scripts and permission groups that use `/cpttv`, `/twitch` or `/tiktok`.

Interlive is built against the Spigot API 1.13.1, like the original. It has no update checker and doesn't send usage statistics.

## Building

Pushes to the `streamer-mode` branch are built by GitHub Actions and published as a release. To build it yourself you need Java 11 or newer and Maven: `mvn package`.

## Status

Beta (1.0.0-beta). Everything compiles and was reviewed, but the multi-streamer features haven't been tested on a live server with simultaneous streamers yet. Please report any problem in the issues.

## Credits and license

- [GosDev](https://github.com/GospelBG) - author of the original [ChatPointsTTV](https://github.com/GospelBG/ChatPointsTTV). If you find the plugin useful, consider supporting the original project on [Ko-fi](https://ko-fi.com/gosdev).
- [Twitch4J](https://twitch4j.github.io/) - Twitch API Support
- [TikTokLiveJava](https://github.com/jwdeveloper/TikTokLiveJava) - TikTok API Support

Licensed under the [GNU GPLv3](LICENSE), like the original project.
