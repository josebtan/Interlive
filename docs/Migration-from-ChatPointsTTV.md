# Migration from ChatPointsTTV

1. Remove the ChatPointsTTV `.jar` and add the Interlive one. **Do not** run both.
2. On first boot, Interlive copies `plugins/ChatPointsTTV` (config, events, `accounts` and profiles) to `plugins/Interlive`. The old folder is not touched. Your `tiktok.yml` and `twitch.yml` become the `default` profile.
3. Link each streamer to their player (`/il twitch link`, `/il tiktok link <channel> <player>`).
4. Add `ENABLED_WORLDS` to `config.yml` if your main world is not called `world`.
5. Review your events: actions without a target now affect the streamer of the event, and you can use `{streamer}` instead of a fixed name.
6. Update scripts and permission groups that use `/cpttv`, `/twitch` or `/tiktok`.

## What changes compared with the original
- Chat, alerts and actions only reach the streamer whose channel triggered them.
- New tags: `{streamer}` and `{random:a|b|c}`.
- Per-streamer event [profiles](Profiles.md) and in-game [menus](Menus.md).
- Configurable worlds per streamer.
- A [modes](Modes.md) system (Diamond Search).
- A single command, `/il`.
- Fixes: `SOUND` ignored its player; `SPAWN` with a player spawned mobs around everyone; `TNT` failed without a fuse time.
- No update checker and no usage statistics.

## If you already used Interlive: the `default` profile moved
The default profile used to be `tiktok.yml` and `twitch.yml` in the plugin folder. It now lives with the other profiles in `plugins/Interlive/profiles/default/`. On boot Interlive **moves those files by itself**; you do not have to do anything. If you edit by hand, use the new path.

## Credits
Interlive is based on ChatPointsTTV 3.1 by GosDev and keeps its GPL-3.0 license. If you only need a single streamer and the original features, the [original project](https://github.com/GospelBG/ChatPointsTTV) may be all you need.
