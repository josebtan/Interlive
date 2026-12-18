# Commands

Everything hangs from `/il` (alias `/interlive`). The old `/cpttv`, `/twitch` and `/tiktok` commands no longer exist.

## General

| Command | Description |
| --- | --- |
| `/il help` | List of commands |
| `/il status` | Version, default profile and state of the Twitch and TikTok modules (with reload and documentation buttons) |
| `/il reload` | Restarts the plugin and reloads all files |
| `/il menu` | Admin menu, or the streamer's own panel. See [Menus](Menus.md) |
| `/il test [streamer]` | Opens the event test menu directly. Streamers test their own events; admins can name a streamer |
| `/il set <player> <permission> [true\|false\|unset]` | Sets an Interlive permission (`@s` and `@a` are allowed) |

## Profiles
See [Profiles](Profiles.md).

| Command | Description |
| --- | --- |
| `/il profile` | Lists profiles and the one each streamer uses |
| `/il profile <name>` | Sets the default profile |
| `/il profile <name> <streamer>` | Sets a streamer's profile (linked channel or player name) |
| `/il profile <name> all` | Sets the profile for everyone, clearing individual choices |
| `/il profile reset <streamer>` | The streamer goes back to the default profile |
| `/il profile create <name>` | Creates a profile by copying the default one |
| `/il profile rename <name> <new>` | Renames a profile |
| `/il profile delete <name>` | Deletes a profile |

Profile names: 1 to 32 characters among letters, numbers, `-` and `_` (some words such as `default` are reserved).

## Twitch (`/il twitch ...`)

| Command | Description |
| --- | --- |
| `link` | Links a Twitch channel to the player running the command |
| `unlink [user]` | Removes an account (or all of them) and its credentials |
| `accounts` | Manage linked accounts |
| `status` | State of the Twitch module |
| `createreward <user>` | Creates a custom channel-point reward |
| `start` / `stop` / `reload` | Controls the module |
| `test <type> ...` | Simulates an event |

`test` types:
```
/il twitch test channelpoints <who> <channel> <reward> [text]
/il twitch test follow  <user> <channel>
/il twitch test cheer   <user> <channel> <bits>
/il twitch test sub     <user> <channel> <plan>
/il twitch test subgift <user> <channel> <amount>
/il twitch test raid    <user> <channel> <viewers>
```

## TikTok (`/il tiktok ...`)

| Command | Description |
| --- | --- |
| `link <channel> [player]` | Connects to a channel's LIVE and links it to a player |
| `unlink [channel]` | Disconnects a LIVE (or all of them) |
| `accounts` | Manage linked accounts |
| `status` | State of the TikTok module |
| `start` / `stop` / `reload` | Controls the module |
| `test <type> ...` | Simulates an event |

`test` types:
```
/il tiktok test follow <viewer> <channel>
/il tiktok test like   <viewer> <channel> <amount>
/il tiktok test gift   <viewer> <channel> <gift> <amount>
/il tiktok test share  <viewer> <channel>
```
Gifts with spaces go between quotes: `"Heart Me"`.
