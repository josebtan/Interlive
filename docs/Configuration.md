# Configuration (`config.yml`)

| Option | Default | Description |
| --- | --- | --- |
| `ENABLE_TWITCH` | `true` | Starts the Twitch module on boot |
| `ENABLE_TIKTOK` | `true` | Starts the TikTok module on boot |
| `HIDE_LOGIN_CODES` | `false` | Hides login codes in the chat (visible only on hover) |
| `IGNORE_OFFLINE_STREAMERS` | `false` | Ignores events while the streamer is not live |
| `ENABLED_WORLDS` | `[world]` | Worlds where events work. `"*"` = all of them |
| `SHOW_CHAT` | `true` | Shows the LIVE chat in the in-game chat (only to the matching streamer) |
| `LOG_EVENTS` | `true` | Prints events to the console |
| `INGAME_ALERTS` | `chat` | `none`, `chat`, `title` or `all` |
| `MOB_GLOW` | `true` | Spawned mobs glow |
| `DISPLAY_NAME_ON_MOB` | `true` | The mob carries the viewer's name |

## Worlds
An event only happens if the streamer is in one of their enabled worlds. `ENABLED_WORLDS` is the default list; each streamer can choose their own in `/il menu > Events > Worlds`. The LIVE chat is not affected.

> If your main world is not called `world`, set `ENABLED_WORLDS`, or events will not work.

## `locales.yml`
Contains every text the plugin prints (event log, titles, subtitles). Edit it to **translate** or customize. If you delete it, it is regenerated on the next restart. To translate the plugin, copy the messages and replace the text, keeping the `{USERNAME}`, `{CHANNEL}`, `{AMOUNT}` and `{EVENT}` placeholders and the `§` color codes.

## Other settings
- `EULERSTREAM_API_KEY` (in `tiktok.yml`): your own EulerStream key to avoid usage limits. It is read from the default profile. See [External Services](External-Services-and-Privacy.md).
- `CHAT_BLACKLIST`, `MOB_GLOW`, `DISPLAY_NAME_ON_MOB` and `INGAME_ALERTS` can be overridden inside each [profile](Profiles.md).
- `MANAGE_CHANNEL_POINT_REWARDS` (in `twitch.yml`): shows/hides and automatically completes the rewards created by the plugin.
