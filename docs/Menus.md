# Menus

Everything opens with **`/il menu`**. Depending on permissions, you see one menu or another:

- **`interlive.manage`** (admin): the administration menu.
- **`interlive.streamer`** (without `manage`): the streamer's own menu.

## Streamer menu
Controls only the account of the streamer who opens it.

| Option | What it does |
| --- | --- |
| **Live status** | ONLINE/OFFLINE, with each channel and whether the player is online and in a world where events work. Updates when clicked |
| **Events** | Opens the events submenu (below). Shows ON/OFF and the configuration in use |
| **Modes** | The available activities ([modules](Modes.md)). Configure, start and stop them here |
| **Restart connection** | Reconnects their TikTok LIVE; with a Twitch channel, the Twitch module restarts (a few seconds for all Twitch streamers) |

### Events submenu
- **Event configurations:** a list to choose the one the streamer uses, or to follow the default again. Streamers **cannot create, rename or delete** configurations.
- **Events ON/OFF:** pauses only this streamer's events (their chat and connection keep working).
- **Worlds:** the worlds where their events work (if none is chosen, `ENABLED_WORLDS` is used).
- **Test events:** lists the events of the configuration in use (from all their channels) and triggers them using your name as the viewer. Also opens with `/il test`. It warns you if the events would be ignored right now (streamer offline, world not enabled, events off).

## Admin menu

| Option | What it does |
| --- | --- |
| **Streamers** | Registered streamers with their channels and status. Click one to open their individual menu (the same one the streamer sees). At the bottom, buttons to start or stop the TikTok and Twitch modules |
| **Events** | Event configurations: **create** (a copy of the default one), **rename**, **delete** (with confirmation), use as default or use for everyone. Also the events switch for all streamers |
| **Modes** | What is running in each module, with buttons to stop it |
| **Restart** | Restarts the whole plugin (same as `/il reload`) |

Names of new or renamed configurations are typed in the chat. Type `cancel` to go back.
