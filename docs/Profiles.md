# Profiles

A **profile** is a complete set of event files (`tiktok.yml` and `twitch.yml`). Every profile, including `default`, lives in `plugins/Interlive/profiles/<name>/`.

The list of profiles is shared, but **each streamer can have a different one active** (survival, minigame A, minigame B...). Whoever does not choose uses the default profile.

A profile also carries its own `MOB_GLOW`, `DISPLAY_NAME_ON_MOB`, `INGAME_ALERTS` and `CHAT_BLACKLIST`. Settings that affect the whole module (such as the EulerStream key) are read from the default profile.

## Typical workflow
```
/il profile create minigame
# edit plugins/Interlive/profiles/minigame/tiktok.yml and twitch.yml
/il profile minigame StreamerName
/il profile reset StreamerName
```

- TikTok applies the change instantly; the Twitch module restarts.
- If a profile has no `tiktok.yml` (or `twitch.yml`), nothing happens on that platform while the profile is in use.
- Deleting a profile sends its streamers back to the default profile.
- The choices are stored in `accounts` (edit it only with the server stopped).
- Admins manage profiles from `/il menu > Events`. Streamers can only **choose** one, not create, rename or delete.

See the [commands](Commands.md#profiles) for every `/il profile` variant.
