# Quick Start

From zero to your first working event in about ten minutes.

## 1. Install
1. Download `Interlive-<version>.jar` from the [Releases](https://github.com/josebtan/Interlive/releases) page.
2. Put it in your server's `plugins/` folder and restart.

Requirements: Spigot or Paper (API 1.13 or newer), Java 11+. See [Installation](Installation.md) for details.

## 2. Make yourself admin
Operators already have `interlive.manage`. With a permissions plugin, give yourself `interlive.manage`.

## 3. Link a streamer
The streamer joins the server and runs:

| Platform | Command |
| --- | --- |
| Twitch | `/il twitch link` |
| TikTok | `/il tiktok link <channel> [player]` |

The TikTok channel is written in **lowercase and without the `@`**. From the console you must always give the player name. Follow the on-screen instructions for the Twitch login.

Allow the streamer to use their own panel:
```
/il set <player> streamer true
```

## 4. Test without going live
```
/il tiktok test follow someViewer <channel>
/il twitch test follow someViewer <channel>
```
The streamer must be **online** and standing in an **enabled world** (by default only `world`). If your main world has another name, set `ENABLED_WORLDS` in `config.yml`.

## 5. Write your first event
Open `plugins/Interlive/profiles/default/tiktok.yml` and add:

```yaml
FOLLOW_EVENTS:
  - RUN CONSOLE title {streamer} subtitle {"text":"new follower!","color":"white"}
  - RUN CONSOLE title {streamer} title {"text":"{USER}","color":"light_purple"}
  - GIVE {random:COOKIE|BREAD|APPLE} 1 {streamer}
```
Apply it with `/il reload` and run the follow test again.

## 6. Go live
Start your LIVE. Interlive connects to it when the streamer links the account. Open `/il menu` at any time to check the status of the connection.

## Next steps
- Learn all the [actions and events](Events-and-Actions.md).
- Copy recipes from the [Cookbook](Cookbook.md).
- Give each streamer a different set of events with [Profiles](Profiles.md).
- Something does not work? See [Troubleshooting](Troubleshooting-and-FAQ.md).
