# Events and Actions

Every event is a **list of actions** that run from top to bottom. They are defined in the `tiktok.yml` and `twitch.yml` of each [profile](Profiles.md) (the default profile lives in `plugins/Interlive/profiles/default/`). After editing, run `/il tiktok reload`, `/il twitch reload` or `/il reload`.

## Events

### TikTok
| Key | Condition |
| --- | --- |
| `FOLLOW_EVENTS` | A list of actions directly |
| `LIKE_EVENTS` | Minimum like combo (e.g. `150:`) |
| `GIFT_EVENTS` | The gift name exactly as TikTok calls it: in English and **case-sensitive** |
| `SHARE_EVENTS` | A list of actions directly |

### Twitch
| Key | Condition |
| --- | --- |
| `CHANNEL_POINTS_EVENTS` | The exact name of the reward |
| `FOLLOW_EVENTS` | A list of actions directly |
| `CHEER_EVENTS` | Minimum bits |
| `SUB_EVENTS` | `TWITCH_PRIME`, `TIER1`, `TIER2`, `TIER3` |
| `GIFT_EVENTS` | Minimum gifted subs |
| `RAID_EVENTS` | Minimum viewers |

`FOLLOW_SPAM_PROTECTION` ignores follows from people who already followed the channel.

### Events for one channel
For events of one specific channel, put the actions inside a list named after the channel. To target every channel use `default` as the key.

## Actions

```
SPAWN {ENTITY} [AMOUNT] [PLAYER] [LIFETIME=s] [TAME=true|false] [AGE=BABY|ADULT] [COLLAR=color]
RUN {PLAYER | TARGET | CONSOLE} {COMMAND}
GIVE {ITEM} [AMOUNT] [PLAYER]
EFFECT {EFFECT | RANDOM} {STRENGTH} {SECONDS} [PLAYER]
EFFECT CLEAR [PLAYER]
DELETE {ALL | HAND | RANDOM} [PLAYER]
SHUFFLE {ALL | PLAYER}
FREEZE {SECONDS} [PLAYER]
SOUND {SOUND} [PLAYER]
TNT {AMOUNT} [TICKS] [PLAYER]
CUSTOM_MSG {MESSAGE}
WAIT {SECONDS}
MODE {MODE} {ACTION} [ARGUMENTS]
```
`{}` is required, `[]` is optional.

| Action | What it does |
| --- | --- |
| `SPAWN` | Spawns mobs near the target (see the options below) |
| `RUN` | Runs a command as a player, as the streamer (`TARGET`) or as the console |
| `GIVE` | Gives items |
| `EFFECT` | Applies a potion effect, or a random one. `EFFECT CLEAR` removes them |
| `DELETE` | Deletes all items, the item in hand, or a random item |
| `SHUFFLE` | Shuffles inventories |
| `FREEZE` | Freezes the player for some seconds |
| `SOUND` | Plays a sound |
| `TNT` | Spawns primed TNT |
| `CUSTOM_MSG` | Changes the text of the in-game alert (accepts `{USER}` and `{AMOUNT}`) |
| `WAIT` | Pauses **this event only** (decimals allowed). It never blocks other events or streamers |
| `MODE` | Sends an interaction to the active [mode](Modes.md) |

Notes:
- `RUN CONSOLE` runs as the console; `RUN <player>` runs as that player (needs their permissions); `RUN TARGET` runs as the streamer.
- `RUN` removes **every** `/` from the command.
- The console runs from the world spawn. For sounds, mobs or particles next to the streamer use `execute at {streamer} run ...`.
- `EFFECT` strength starts at 0 (0 = level I).
- In `title` commands, send the **subtitle before the title**.
- An action without a target player (and `RUN TARGET`, `SHUFFLE ALL`) affects only the streamer of the event.

## SPAWN options

They go **at the end** of the action as `KEY=value`, in any order. All are optional.

| Option | Values | Description |
| --- | --- | --- |
| `LIFETIME=<seconds>` | number ≥ 0 | Lifetime of **each** mob. When it ends the mob disappears, **even if the server restarted or its chunk is unloaded**. Without the option (or with `0`) it never disappears |
| `TAME=<true\|false>` | `true` (default) / `false` | Tameable mobs (wolf, cat, parrot, horse...) spawn **tamed by the streamer**. `TAME=false` leaves them wild |
| `AGE=<BABY\|ADULT>` | `BABY` / `ADULT` | Baby or adult. Without it the mob uses its default |
| `COLLAR=<color>` | `RED`, `BLUE`, `LIME`, `WHITE`... | Collar color (wolves and cats). Without it, the default collar |

A tamed mob follows its owner (the streamer) and obeys the normal Minecraft controls: **right click to sit or stand** (wolves and cats).

```yaml
# 3 tamed baby wolves with a blue collar that disappear after 60 seconds
- SPAWN WOLF 3 {streamer} AGE=BABY COLLAR=BLUE LIFETIME=60

# One wild wolf (hostile if attacked) that lasts 30 seconds
- SPAWN WOLF 1 {streamer} TAME=false LIFETIME=30

# A wolf with a random collar color
- SPAWN WOLF 1 {streamer} COLLAR={random:RED|BLUE|LIME|YELLOW}
```

More notes:
- `LIFETIME`, `AGE` and `COLLAR` work with any mob they apply to (`COLLAR` only if it has a collar; cats need Minecraft 1.14 or newer).
- The lifetime uses **real time** and keeps running while the server is off. Mobs with a lifetime are stored in `plugins/Interlive/mob-lifetimes.yml` together with their last chunk. On boot, those that already expired are removed.
- If the mob expires inside an unloaded chunk, the plugin loads that chunk for a moment to remove it (at most 5 chunks per second to avoid lag). If the world is not loaded yet, it tries again later. Any chunk that loads also removes the expired mobs it contains.
- A mob that dies or disappears in another way stops being tracked.
- A misspelled option prints an error in the console and the action is **not** executed.

## Tags

| Tag | Value |
| --- | --- |
| `{USER}` | Viewer's name |
| `{AMOUNT}` | Combo, number of gifts, bits, subs or viewers |
| `{streamer}` | The Minecraft player of the streamer whose LIVE triggered the event |
| `{random:a\|b\|c}` | One option at random each time the action runs |
| `{TEXT}` | (Twitch) text typed in a channel-point reward |

`{EVENT}` can only be used in the texts of `locales.yml`, not in actions.

With `AMOUNT > 1`, the `{random:...}` option is chosen **once** for all the entities of that action.

## Example
```yaml
FOLLOW_EVENTS:
  - RUN CONSOLE title {streamer} subtitle {"text":"new follower!","color":"white"}
  - RUN CONSOLE title {streamer} title {"text":"{USER}","color":"light_purple"}
  - GIVE {random:COOKIE|BREAD|APPLE} 1 {streamer}

GIFT_EVENTS:
  Rose:
    - SPAWN ZOMBIE {AMOUNT} {streamer}
```

More ready-to-copy examples are in the [Cookbook](Cookbook.md).
