# Development

## Building
Requirements: **Java 11+** and **Maven**.

```bash
git clone https://github.com/josebtan/Interlive.git
cd Interlive
git checkout streamer-mode
mvn install                                    # builds the plugin
mvn -f modules/diamondsearch/pom.xml package   # builds the Diamond Search module
```
The jars end up in each project's `target/` folder. Each push to the `streamer-mode` branch also produces an automatic release (see `.github/workflows/build.yml`).

## Repository layout

| Path | Contents |
| --- | --- |
| `src/` | The plugin (Java) and its default resources (`config.yml`, `locales.yml`, `tiktok.yml`, `twitch.yml`, `plugin.yml`) |
| `modules/diamondsearch/` | The Diamond Search module, a good example of a module |
| `docs/` | This documentation (English), and `docs/es/` (Spanish) |
| `.github/` | Issue templates and the build workflow |

## Main dependencies
Twitch4J (`1.26.0`), TikTok-Live-Java client (`1.11.15`), events4j (`0.12.3`), org.json (`20250517`) and the Spigot API (`1.13.1`).

## Writing a module
A module is a plugin that depends on Interlive (`depend: [Interlive]` in its `plugin.yml`):

1. Create a class that extends `me.gosdev.chatpointsttv.Modes.Mode` and implements the name, the icon, `isActive`, `stop`, `onAction` (the `MODE` actions) and `openMenu`.
2. Read its configuration with `loadConfig(plugin)`, which uses `plugins/Interlive/modules/<id>/config.yml` and copies the `config.yml` of your jar the first time.
3. Build its menus with `Menus.createModeMenu(...)`, from `me.gosdev.chatpointsttv.GUI.Menus`.
4. In `onEnable` register the mode with `ModeManager.register(this, mode)` and in `onDisable` call `ModeManager.unregister(mode)`.

The code of `modules/diamondsearch/` is a complete example. See [Modes](Modes.md) for how modules behave from the user's side.

## Contributing
Issues and pull requests are welcome. Open pull requests against `streamer-mode`. Please:
- Test your change on a real server (and say which version).
- Keep user-facing text in `locales.yml` or in English.
- Update the documentation in `docs/` when behavior changes.

## License and credits
Interlive is licensed under the **GNU GPL v3**. Any modified version you distribute must also be GPL-3.0 and provide its source code.

Interlive is a fork of [ChatPointsTTV](https://github.com/GospelBG/ChatPointsTTV) by **GosDev**, whose work is the base of this project, including its commit history. Thank you to the original author. Interlive is maintained by **josebtan**.
