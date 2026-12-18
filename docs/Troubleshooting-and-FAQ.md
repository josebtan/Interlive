# Troubleshooting and FAQ

## Events do nothing

Go through this checklist in order:
1. **Is the channel linked** to a player who is **online**? (`/il status`, `/il menu`)
2. **Is the streamer in an enabled world?** Check `ENABLED_WORLDS` in `config.yml`, or the streamer's worlds in `/il menu > Events > Worlds`. If your main world is not called `world`, you must set it.
3. **Are events switched on?** They can be turned off from the menu, for everyone or for one streamer.
4. **Does the name match exactly?** Gift and reward names must be spelled exactly as on the platform.
5. **Check the console.** Interlive logs a warning when it ignores an event because the streamer is offline or in a disabled world. When events are switched off (for everyone or for one streamer), they are ignored **without** a warning.
6. **Did you reload** after editing? `/il reload`.

The test menu (`/il test`) warns you whenever events would currently be ignored.

## How do I test without going live?
With `/il tiktok test ...` or `/il twitch test ...` (see [Commands](Commands.md)), or from the streamer menu (Events > Test).

## The streamer cannot use commands
A streamer can only use `/il menu`. Every other command needs `interlive.manage`. See [Permissions](Permissions.md).

## A TikTok gift is not detected
The name must be the one TikTok uses, in English and respecting capital letters. Use `/il tiktok test gift <viewer> <channel> "<gift>" <amount>` to check your spelling.

## TikTok does not connect or limits me
- The channel must be **live** and written in lowercase without `@`.
- TikTok support uses an unofficial connection and may be rate limited. Set your own EulerStream key in `tiktok.yml` (`EULERSTREAM_API_KEY`). See [External Services](External-Services-and-Privacy.md).
- TikTok can change things without notice, which may break the connection until the plugin is updated.

## The Twitch login code shows in the chat
Set `HIDE_LOGIN_CODES: true` in `config.yml`. The code is then only visible when you hover over the message.

## My command in `RUN` does not work
- `RUN` removes **every** `/` from the command. Write it without the slash.
- For anything that depends on position (sounds, particles, mobs), use `execute at {streamer} run ...`: the console runs from the world spawn.
- In `title` commands, send the **subtitle first**.
- Item, entity and effect names depend on your Minecraft version.

## A SPAWN option is ignored or the action fails
Options go **at the end**, as `KEY=value` (`LIFETIME`, `TAME`, `AGE`, `COLLAR`). A misspelled option prints an error in the console and the action is **not** executed.

## Can I use it on an older Minecraft version?
Interlive is built against the Spigot 1.13.1 API. Some examples (wolf variants, `warden`, `deepslate`) need newer Minecraft versions.

## The Diamond Search module does not appear in the menu
It is a separate addon: put `Interlive-DiamondSearch-<version>.jar` in `plugins/` next to Interlive and restart. It appears under *Modes*.

## Does Interlive work with Folia?
It has not been tested and is not declared as supported.

## Where do I report a problem?
In the [Issues](https://github.com/josebtan/Interlive/issues) of the repository. Please include:
- Interlive version (`/il status`), server software and version, and Java version.
- What you did, what you expected, and what happened.
- The relevant part of the console log.
- Your event file snippet, if related to events.

> **Before sharing files or logs, remove private data.** Never post your `accounts` file or any Twitch credentials or API keys.

The project is in beta, and the multi-streamer features have had limited testing with many simultaneous streamers.
