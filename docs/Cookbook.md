# Cookbook

Ready-to-copy recipes. Put them in the `tiktok.yml` or `twitch.yml` of a [profile](Profiles.md) and apply with `/il reload`. Always try them first with `/il tiktok test ...` / `/il twitch test ...` or the test menu (`/il test`).

> **Safety tip:** actions such as `TNT`, `DELETE` and `SHUFFLE` can destroy a streamer's progress. Use them only in worlds meant for it (see `ENABLED_WORLDS`) or in a dedicated [profile](Profiles.md) for minigames.

> Item, entity, effect and sound names depend on your Minecraft version (for example, newer versions renamed some effects). The names used here exist in every supported version.

## Welcome a new follower
```yaml
FOLLOW_EVENTS:
  - RUN CONSOLE title {streamer} subtitle {"text":"thanks for following!","color":"white"}
  - RUN CONSOLE title {streamer} title {"text":"{USER}","color":"light_purple"}
  - EFFECT SPEED 0 30 {streamer}
  - GIVE {random:COOKIE|BREAD|APPLE} 1 {streamer}
```

## Gift tiers (TikTok)
Gift names are written as TikTok calls them (English, case-sensitive).
```yaml
GIFT_EVENTS:
  Rose:                      # small gift: one mob per gift
    - SPAWN ZOMBIE {AMOUNT} {streamer} LIFETIME=60
  Finger Heart:              # medium gift: an effect
    - EFFECT REGENERATION 1 15 {streamer}
  Galaxy:                    # big gift: a raid
    - SPAWN {random:SKELETON|SPIDER|CREEPER} 3 {streamer} LIFETIME=90
    - SOUND ENTITY_ENDER_DRAGON_GROWL {streamer}
```

## Like combos (TikTok)
```yaml
LIKE_EVENTS:
  150:
    - GIVE COOKED_BEEF 8 {streamer}
  500:
    - EFFECT NIGHT_VISION 0 30 {streamer}
```
The key is the minimum combo of likes.

## Friendly pets that disappear on their own
```yaml
SHARE_EVENTS:
  - SPAWN WOLF 2 {streamer} AGE=BABY COLLAR={random:RED|BLUE|LIME|YELLOW} LIFETIME=120
```
Tamed by the streamer, they follow them and sit with a right click. The lifetime survives restarts.

## A countdown before something happens
`WAIT` only pauses this event; other events and streamers keep running.
```yaml
GIFT_EVENTS:
  Lion:
    - RUN CONSOLE title {streamer} title {"text":"3","color":"red"}
    - WAIT 1
    - RUN CONSOLE title {streamer} title {"text":"2","color":"gold"}
    - WAIT 1
    - RUN CONSOLE title {streamer} title {"text":"1","color":"yellow"}
    - WAIT 1
    - SPAWN CREEPER 2 {streamer} LIFETIME=30
```

## Effects at the streamer's location
The console runs from the world spawn, so use `execute at {streamer}` for anything positional:
```yaml
FOLLOW_EVENTS:
  - RUN CONSOLE execute at {streamer} run particle minecraft:heart ~ ~2 ~ 0.5 0.5 0.5 0 12
  - RUN CONSOLE execute at {streamer} run playsound minecraft:entity.experience_orb.pickup master @a ~ ~ ~ 1 1
```

## Twitch recipes
```yaml
CHANNEL_POINTS_EVENTS:
  Hydrate:                   # the exact name of your reward
    - EFFECT SPEED 0 20 {streamer}
    - CUSTOM_MSG {USER} makes you stretch!

CHEER_EVENTS:
  100:
    - GIVE GOLDEN_APPLE 1 {streamer}

SUB_EVENTS:
  TIER1:
    - SPAWN VILLAGER 1 {streamer} LIFETIME=120
  TIER3:
    - GIVE DIAMOND {AMOUNT} {streamer}

RAID_EVENTS:
  10:
    - SPAWN IRON_GOLEM 1 {streamer} LIFETIME=180
```

## Different streamers, different events
Create a profile per game mode and assign it to each streamer:
```
/il profile create minigame
# edit plugins/Interlive/profiles/minigame/tiktok.yml
/il profile minigame StreamerName
/il profile reset StreamerName
```
See [Profiles](Profiles.md).

## Run a custom command from another plugin
```yaml
GIFT_EVENTS:
  Rose:
    - RUN CONSOLE mycommand {streamer} {USER}
```
Any command the console can run works. Remember that `RUN` removes the `/` characters.
