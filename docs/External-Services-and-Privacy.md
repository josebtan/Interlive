# External Services and Privacy

This page explains what Interlive connects to and what it stores, so you can decide if it fits your server and your streamers.

## What Interlive connects to

| Service | Used for | Notes |
| --- | --- | --- |
| **Twitch** | Follows, subs, cheers, raids, channel-point rewards and chat | Login with Twitch's device-code flow. The credentials are stored locally in the plugin folder and removed with `/il twitch unlink` |
| **TikTok LIVE** | Follows, likes, gifts, shares and chat | Uses an **unofficial** connection (the TikTok-Live-Java library, with EulerStream). It can be rate limited or break if TikTok changes something. You can set your own EulerStream key (`EULERSTREAM_API_KEY` in `tiktok.yml`) |

Interlive is **not affiliated with, endorsed by or supported by** Twitch, TikTok, EulerStream or Mojang. You are responsible for using these services according to their terms.

## What Interlive does not do
- **No update checker** and **no usage statistics**. These were removed from the original project.
- It does not send your server's data anywhere other than the services above.

## What it stores locally (in `plugins/Interlive/`)
- `accounts`: the linked channels, their players and each streamer's choices. **Keep it private** and never post it in public.
- Twitch login data, when you link a Twitch account, is also stored locally in the plugin folder. Treat the whole `plugins/Interlive/` folder as private.
- `mob-lifetimes.yml`: the spawned mobs that have a `LIFETIME`, with their last chunk.
- Your configuration, profiles and `locales.yml`.

## What viewers' data is shown
Viewer **usernames and chat messages** from a LIVE appear in the in-game chat (`SHOW_CHAT`), in alerts and titles, and in the console log (`LOG_EVENTS`). Turn off `SHOW_CHAT` or `LOG_EVENTS` if you do not want them displayed or logged. Usernames can also appear on spawned mobs (`DISPLAY_NAME_ON_MOB`).

## License
Interlive is free software under the **GNU GPL v3**, like ChatPointsTTV. The source code is available in the [repository](https://github.com/josebtan/Interlive).
