# Permissions

| Permission | Default | Use |
| --- | --- | --- |
| `interlive.manage` | operators | Admin: every command and the admin menu |
| `interlive.streamer` | nobody | `/il menu` with the panel of their own account |
| `interlive.target` | nobody | No longer used |
| `interlive.broadcast` | everyone | No longer used |

The ChatPointsTTV permissions (`chatpointsttv.manage` and `chatpointsttv.streamer`) still work: they grant the new ones.

## Giving streamer permission
```
/il set <player> streamer true
```
With a permissions plugin (LuckPerms, etc.) you can also assign `interlive.streamer` directly.

A streamer can **only** use `/il menu`. Every other command requires `interlive.manage`.

## Security notes
- `RUN CONSOLE` runs commands as the **console**, with full power. Only trusted admins should be able to edit profiles and event files.
- `{random:a|b|c}` is resolved **before** `{USER}`, so a viewer name cannot inject tags into an action.
