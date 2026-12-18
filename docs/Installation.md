# Installation

## Requirements
- A **Spigot** or **Paper** server compatible with API **1.13 or newer**.
- **Java 11** or newer (to build from source: Java 11+ and Maven).
- A Twitch account and/or a TikTok channel that can go LIVE.

## Steps
1. Download the `.jar` files from the **Releases** page of the repository:
   - `Interlive-<version>.jar` is the plugin.
   - `Interlive-DiamondSearch-<version>.jar` is the optional Diamond Search module.

   You can also build them yourself, see [Development](Development.md).
2. Copy the plugin (and the modules you want) into `plugins/` and **restart** the server. Modules are separate addons and require Interlive.
3. The plugin creates its files in `plugins/Interlive/`:
   - `config.yml`: general settings, see [Configuration](Configuration.md).
   - `locales.yml`: every message the plugin prints.
   - `profiles/default/`: the default set of events (`tiktok.yml` and `twitch.yml`).
   - `modules/`: each module keeps its own configuration here.
   - `accounts`: linked channels and per-streamer choices. **Edit it only while the server is stopped.**
4. Do **not** run ChatPointsTTV and Interlive at the same time: they would connect twice to the same LIVEs. See [Migration](Migration-from-ChatPointsTTV.md).

## Linking a streamer

| Platform | Command | Who the streamer is |
| --- | --- | --- |
| Twitch | `/il twitch link` | The player running the command |
| TikTok | `/il tiktok link <channel> [player]` | The player running the command, or the one you give |

- In TikTok the channel is **lowercase and without `@`**.
- From the console you must always give the player.
- The link is saved in the `accounts` file. If a channel has no saved link, the player named like the channel is used.
- If the streamer is not online, their events are ignored (and a warning is logged in the console).

## First test
```
/il tiktok test follow viewer mychannel
/il twitch test follow viewer mychannel
```
The channel must be linked to an **online** player or the event is ignored.

## Updating
Replace the jar and restart. Back up `plugins/Interlive/` first. Existing configuration files are kept.
