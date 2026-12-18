package me.gosdev.chatpointsttv.Events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.EnumUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import me.gosdev.chatpointsttv.Actions.BaseAction;
import me.gosdev.chatpointsttv.Actions.DeleteItemsAction;
import me.gosdev.chatpointsttv.Actions.EffectAction;
import me.gosdev.chatpointsttv.Actions.FreezeAction;
import me.gosdev.chatpointsttv.Actions.GiveAction;
import me.gosdev.chatpointsttv.Actions.InvShuffleAction;
import me.gosdev.chatpointsttv.Actions.ModeAction;
import me.gosdev.chatpointsttv.Actions.RunCmdAction;
import me.gosdev.chatpointsttv.Actions.SoundAction;
import me.gosdev.chatpointsttv.Actions.SpawnAction;
import me.gosdev.chatpointsttv.Actions.TntAction;
import me.gosdev.chatpointsttv.AlertMode;
import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.TikTok.TikTokEventType;
import me.gosdev.chatpointsttv.Twitch.Channel;
import me.gosdev.chatpointsttv.Twitch.TwitchEventType;
import me.gosdev.chatpointsttv.Modes.ModeManager;
import me.gosdev.chatpointsttv.Utils.LocalizationUtils;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import me.gosdev.chatpointsttv.Utils.RandomTag;
import me.gosdev.chatpointsttv.Utils.StreamerUtils;

public class CPTTV_EventHandler {
    public static final String EVERYONE = "*";
    // Parsed actions of every loaded configuration file (one per profile and platform)
    private static final Map<FileConfiguration, Map<EventType, ArrayList<Event>>> actions = Collections.synchronizedMap(new IdentityHashMap<>());

    public static String getEventMessage(Platforms platform, EventType type, String chatter, String channel, Optional<String> event, Optional<Integer> amount) {
        String key = "str_" + platform.getName().toLowerCase() + "_"+type.toString().toLowerCase();
        if (!ChatPointsTTV.locales.containsKey(key)) {
            throw new NullPointerException("Missing Message for " + platform.getName() + " " + type.toString() + " events");
        }
        String str = ChatPointsTTV.locales.get(key);
        str = LocalizationUtils.replacePlaceholders(str, chatter, channel, event.orElse(null), amount.orElse(null), platform);

        return str;
    }

    public static void onEvent(Platforms platform, EventType type, Event reward, String chatter, String channel, Optional<String> event, Optional<Integer> amount) {
        onEvent(platform, type, reward, chatter, channel, event, amount, 1);
    }

    /** times: how many times the like threshold was reached (available as {TIMES}). */
    public static void onEvent(Platforms platform, EventType type, Event reward, String chatter, String channel, Optional<String> event, Optional<Integer> amount, int times) {
        if (!ProfileManager.eventsEnabled) return; // Events have been switched off (/cpttv menu)
        new Thread (()-> {
            String errorStr = "There was an error running a " + type + " action: ";
            if (ChatPointsTTV.logEvents) Bukkit.getConsoleSender().sendMessage(getEventMessage(platform, type, chatter, channel, event, amount));
            if (platform.equals(Platforms.TWITCH) && ChatPointsTTV.getTwitch().ignoreOfflineStreamers) {
                for (Channel ch : ChatPointsTTV.getTwitch().getListenedChannels().values()) {
                    if (ch.getChannelUsername().equals(channel) && !ch.isLive()) return; // Return if channel matches and it's offline.
                }
            }

            // Every event only affects the streamer whose channel triggered it
            Player streamer = StreamerUtils.getPlayer(platform, channel);
            if (streamer == null) {
                ChatPointsTTV.log.warning("Interlive: Ignoring " + type + " event from \"" + channel + "\" because there is no online player linked to that streamer. Link the account in-game with /il twitch link or /il tiktok link so the plugin knows which player is the streamer.");
                return;
            }

            // The streamer can switch their own events off (streamer menu)
            if (!ProfileManager.areEventsEnabledFor(streamer.getName())) return;

            // Events only work in the worlds listed in ENABLED_WORLDS (config.yml)
            if (!StreamerUtils.isWorldEnabled(streamer.getName(), streamer.getWorld())) {
                StreamerUtils.noticeDisabledWorld(streamer);
                return;
            }

            // Settings come from the profile the streamer is using
            FileConfiguration profileConfig = ProfileManager.getConfigFor(platform, channel);
            Boolean shouldGlow = profileConfig.getBoolean("MOB_GLOW", ChatPointsTTV.shouldMobsGlow);
            Boolean nameSpawnedMobs = profileConfig.getBoolean("DISPLAY_NAME_ON_MOB", ChatPointsTTV.nameSpawnedMobs);
            AlertMode alertMode = parseAlertMode(profileConfig.getString("INGAME_ALERTS", ChatPointsTTV.alertMode.toString()));

            if (!alertMode.equals(AlertMode.NONE)) { // In-game alert
                String title;
                String subtitle;
                if (reward.getCustomMsg() != null) {
                    String[] splitted = reward.getCustomMsg().replace("{USER}", chatter).replace("{AMOUNT}", event.orElse("")).split("\\\\n", 2);
                    title = splitted[0];
                    if (splitted.length == 2) {
                        subtitle = splitted[1];
                    } else {
                        subtitle = "";
                    }
                } else {
                    title = LocalizationUtils.replacePlaceholders(ChatPointsTTV.locales.get("title"), chatter, channel, event.orElse(null), amount.orElse(null), platform);
                    subtitle = LocalizationUtils.replacePlaceholders(ChatPointsTTV.locales.get("sub_" + platform.toString().toLowerCase() + "_" + type.toString().toLowerCase()), chatter, channel, event.orElse(null), amount.orElse(null), platform);
                }    
        
                switch (alertMode) {
                    case CHAT:
                        broadcastMessage(streamer, title + " " + subtitle);
                        break;
        
                    case TITLE:
                        showTitle(streamer, title, subtitle);
                        break;
        
                    case ALL:
                        broadcastMessage(streamer, title + " " + subtitle);
                        showTitle(streamer, title, subtitle);
                        break;
        
                    default:
                        ChatPointsTTV.log.warning("Invalid mode: " + ChatPointsTTV.alertMode);
                        break;
                }    
            }
        
            for (String cmd : reward.getCommands()) { // Event actions
                cmd = RandomTag.replace(cmd); // {random:a|b|c} -> one random option (before {USER}, so viewer names can't inject tags)
                cmd = cmd.replace("{USER}", chatter).replace("{TIMES}", Integer.toString(times));
                if (StreamerUtils.hasTag(cmd)) { // {streamer} -> Minecraft player of the channel that triggered the event
                    cmd = StreamerUtils.replaceTag(cmd, streamer.getName());
                }
                if (type.equals(TwitchEventType.CHEER) || type.equals(TwitchEventType.GIFT) || type.equals(TwitchEventType.RAID) ||
                    type.equals(TikTokEventType.GIFT) || type.equals(TikTokEventType.LIKE)) {
                    cmd = cmd.replace("{AMOUNT}", amount.get().toString());
                }
                
                String[] parts = cmd.split(" ");
    
                if (parts.length <= 1) {
                    notifyFailure(parts[0], errorStr + "Action \"" + parts[0] + "\" needs arguments!");
                    continue;
                }
                try {
                    BaseAction action;
                    Integer act_amount = null;
                    Player target = streamer; // Unless another player is specified, actions only affect the streamer

                    switch (parts[0].toUpperCase()) {
                        case "SPAWN":
                            if (!EnumUtils.isValidEnum(EntityType.class, parts[1].toUpperCase())) {
                                notifyFailure(parts[0], errorStr + "Entity " + parts[1].toUpperCase() + " does not exist.");
                                continue;
                            }

                            // Positional arguments: [AMOUNT] [PLAYER]. Options (KEY=VALUE) can go after them: LIFETIME, TAME, AGE, COLLAR.
                            SpawnAction.Options spawnOptions = new SpawnAction.Options();
                            List<String> spawnArgs = new ArrayList<>();
                            String optionError = null;
                            for (int i = 2; i < parts.length; i++) {
                                int eq = parts[i].indexOf('=');
                                if (eq < 0) {
                                    spawnArgs.add(parts[i]);
                                    continue;
                                }
                                String key = parts[i].substring(0, eq).toUpperCase();
                                String value = parts[i].substring(eq + 1);
                                switch (key) {
                                    case "LIFETIME":
                                        try {
                                            spawnOptions.lifetimeSeconds = Integer.valueOf(value);
                                            if (spawnOptions.lifetimeSeconds < 0) optionError = "LIFETIME can't be negative.";
                                        } catch (NumberFormatException ex) {
                                            optionError = "LIFETIME must be a number of seconds, not \"" + value + "\".";
                                        }
                                        break;
                                    case "TAME":
                                        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) spawnOptions.tame = Boolean.valueOf(value);
                                        else optionError = "TAME must be true or false, not \"" + value + "\".";
                                        break;
                                    case "AGE":
                                        if (value.equalsIgnoreCase("BABY")) spawnOptions.baby = true;
                                        else if (value.equalsIgnoreCase("ADULT")) spawnOptions.baby = false;
                                        else optionError = "AGE must be BABY or ADULT, not \"" + value + "\".";
                                        break;
                                    case "COLLAR":
                                        if (EnumUtils.isValidEnum(DyeColor.class, value.toUpperCase())) spawnOptions.collar = DyeColor.valueOf(value.toUpperCase());
                                        else optionError = "COLLAR \"" + value + "\" is not a valid color (RED, BLUE, LIME, WHITE...).";
                                        break;
                                    default:
                                        optionError = "Unknown option \"" + key + "\". Valid ones: LIFETIME, TAME, AGE, COLLAR.";
                                        break;
                                }
                                if (optionError != null) break;
                            }
                            if (optionError != null) {
                                notifyFailure(parts[0], errorStr + optionError);
                                continue;
                            }

                            if (spawnArgs.size() > 0) {
                                act_amount = Integer.valueOf(spawnArgs.get(0));
                            }
                            if (spawnArgs.size() > 1) {
                                target = Bukkit.getPlayer(spawnArgs.get(1));
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + spawnArgs.get(1) + ".");
                                    continue;
                                }
                            }
                            action = new SpawnAction(EntityType.valueOf(parts[1].toUpperCase()), nameSpawnedMobs ? chatter : null, Optional.ofNullable(act_amount), target, shouldGlow, spawnOptions);
                            break;
                        case "RUN":
                            String text = "";
                            for (int i = 2; i < parts.length; i++) {
                                text += " " + parts[i];
                            }
                            text = text.trim();

                            if (text == null || text.isBlank()) {
                                notifyFailure(parts[0], errorStr + "Trying to run a blank command.");
                                continue;
                            }

                            action = new RunCmdAction(parts[1].equalsIgnoreCase("TARGET") ? streamer.getName() : parts[1], text);
                            break;
                        case "GIVE":
                            if (!EnumUtils.isValidEnum(Material.class, parts[1].toUpperCase())) {
                                notifyFailure(parts[0], errorStr + "Item " + parts[1] + " does not exist.");
                                continue;
                            }
                            if (parts.length > 2) {
                                act_amount = Integer.valueOf(parts[2]);
                            }
                            if (parts.length > 3) {
                                target = Bukkit.getPlayer(parts[3]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[3] + ".");
                                    continue;
                                }
                            }
                            action = new GiveAction(Material.valueOf(parts[1].toUpperCase()), Optional.ofNullable(act_amount), Optional.ofNullable(target));
                            break;

                        case "EFFECT":
                            String effect = parts[1];
                            Integer duration = null;
                            Integer strength = null;
                            if (!effect.equalsIgnoreCase("clear")) {
                                if (parts.length < 4) {
                                    notifyFailure(parts[0], errorStr + "This action needs at least 3 arguments.");
                                }
                                duration = parts.length >= 4 ? Integer.valueOf(parts[3]) : null;
                                strength = Integer.valueOf(parts[2]);
                            }
                            if (PotionEffectType.getByName(effect) == null && !effect.equalsIgnoreCase("random") && !effect.equalsIgnoreCase("clear")) {
                                notifyFailure(parts[0], errorStr + "Potion effect " + parts[1] + " does not exist.");
                                continue;
                            }
                            if (parts.length > (effect.equalsIgnoreCase("clear") ? 2 : 4)) {
                                target = Bukkit.getPlayer(parts[parts.length -1]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[parts.length -1] + ".");
                                    continue;
                                }
                            }

                            action = new EffectAction(effect, strength, duration, target);
                            break;

                        case "DELETE":
                            if (!EnumUtils.isValidEnum(DeleteItemsAction.Type.class, parts[1].toUpperCase())) {
                                notifyFailure(parts[0], errorStr + "Invalid option: " + parts[1]);
                                continue;
                            }

                            if (parts.length > 2) {
                                target = Bukkit.getPlayer(parts[2]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[2] + ".");
                                    continue;
                                }
                            }

                            action = new DeleteItemsAction(DeleteItemsAction.Type.valueOf(parts[1].toUpperCase()), target);
                            break;

                        case "FREEZE":
                            Integer time = Integer.valueOf(parts[1]);

                            if (parts.length > 2) {
                                target = Bukkit.getPlayer(parts[2]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[2] + ".");
                                    continue;
                                }
                            }
                            action = new FreezeAction(target, time);
                            break;

                        case "SHUFFLE":
                            if (!parts[1].equalsIgnoreCase("ALL")) {
                                target = Bukkit.getPlayer(parts[1]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[1] + ".");
                                    continue;
                                }
                            }

                            action = new InvShuffleAction(target);
                            break;

                        case "SOUND":
                            String sound = parts[1];

                            if (parts.length > 2) {
                                target = Bukkit.getPlayer(parts[2]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[2] + ".");
                                    continue;
                                }
                            }

                            try {
                                action = new SoundAction(target, Sound.valueOf(sound.toUpperCase()));
                            } catch (IllegalArgumentException e) {
                                notifyFailure(parts[0], errorStr + "Sound effect " + parts[1] + " does not exist.");
                                continue;
                            }
                            break;


                        case "TNT":
                            Integer fuseTime = null;
                            if (parts.length > 2) {
                                fuseTime = Integer.valueOf(parts[2]);
                            }
                            if (parts.length > 3) {
                                target = Bukkit.getPlayer(parts[3]);
                                if (target == null || !target.isOnline()) {
                                    notifyFailure(parts[0], errorStr + "Couldn't find player " + parts[3] + ".");
                                    continue;
                                }
                            }
                            action = new TntAction(Integer.parseInt(parts[1]), Optional.ofNullable(fuseTime), Optional.ofNullable(target));
                            break;
                        case "MODE": // MODE {MODE NAME} {ACTION} [ARGUMENTS]: interaction with the mode the streamer is doing
                            if (parts.length < 3) {
                                notifyFailure(parts[0], errorStr + "Usage: MODE {MODE NAME} {ACTION} [ARGUMENTS]");
                                continue;
                            }
                            if (ModeManager.get(parts[1]) == null) {
                                notifyFailure(parts[0], errorStr + "Unknown mode \"" + parts[1] + "\".");
                                continue;
                            }
                            action = new ModeAction(streamer, parts[1], parts[2], java.util.Arrays.copyOfRange(parts, 3, parts.length));
                            break;
                        case "WAIT":
                            try {
                                Thread.sleep((long) (Float.parseFloat(parts[1])*1000));
                            } catch (InterruptedException ignored) {}
                            continue;
                        default:
                            notifyFailure(parts[0], errorStr + "Invalid action \"" + parts[0] + "\"");
                            return;
                    }
                    action.run();
                } catch (NumberFormatException e) {
                    notifyFailure(parts[0], errorStr + "Invalid amount \"" + e.getMessage().substring(19, e.getMessage().length() - 1)+"\"");
                }
            }
        }).start();
    }


    public static void showTitle(Player streamer, String title, String subtitle) {
        streamer.sendTitle(title, subtitle, 10, 70, 20);
    }

    public static void broadcastMessage(Player streamer, String msg) {
        streamer.sendMessage(msg);
    }

    public static ArrayList<Event> getActions(FileConfiguration config, EventType type) {
        if (config == null) return null;
        Map<EventType, ArrayList<Event>> cached = actions.get(config);
        if (cached != null && cached.get(type) != null) return cached.get(type); // Give stored dictionary if it was already fetched

        String key = type.toString().toUpperCase() + "_EVENTS";
        ArrayList<Event> action_list = new ArrayList<>();

        if (!config.contains(key)) return null; // No configured rewards for this type

        if (type.equals(TwitchEventType.FOLLOW) || type.equals(TikTokEventType.FOLLOW) || type.equals(TikTokEventType.SHARE)) {
            if (config.isConfigurationSection(key)) { // Streamer-specific?
                Set<String> keys = (config.getConfigurationSection(key)).getKeys(false);
                for (String channel : keys) {
                    action_list.add(new Event(type, channel.equals("default") ? EVERYONE : channel, null, config.getConfigurationSection(key).getStringList(channel)));
                }
            } else if (config.isList(key)) {
                action_list.add(new Event(type, EVERYONE, null, config.getStringList(key)));
            } else {
                ChatPointsTTV.log.severe("Interlive: " + type.toString() + " actions must be entered as a list (or a configuration section, if targeting specific streamers). Read the docs for more information.");
                return null;
            }
        } else {
            if (config.isConfigurationSection(key)) {
                ConfigurationSection section = config.getConfigurationSection(key);
                Set<String> keys = section.getKeys(false);
                    for (String subkey : keys) {
                        if (!section.isConfigurationSection(subkey) && !section.isList(subkey)) {
                            ChatPointsTTV.log.severe("Interlive: Invalid configuration for " + type.toString().toLowerCase() + " (" + subkey + ") actions. Read the docs for more information.");
                            continue;
                        }
                        if (type.equals(TwitchEventType.CHEER) || type.equals(TwitchEventType.GIFT) || type.equals(TwitchEventType.RAID)) {
                            try {
                                Integer.valueOf(subkey);
                            } catch (NumberFormatException e) {
                                ChatPointsTTV.log.severe("Interlive: \"" + subkey +  "\" must be a number.");
                                continue;
                            }
                        }

                        ConfigurationSection channelSection = section.getConfigurationSection(subkey);
                        if (channelSection == null) {
                            // No channel specified
                            action_list.add(new Event(type, EVERYONE, subkey, section.getStringList(subkey)));
                        } else {
                            // Streamer specific event
                            Set<String> channelKeys = channelSection.getKeys(false);
                            for (String channel : channelKeys) {
                                action_list.add(new Event(type, channel.equals("default") ? EVERYONE : channel, subkey, channelSection.getStringList(channel)));
                            }
                        }
                    }
            } else {
                ChatPointsTTV.log.severe("Interlive: Invalid configuration for " + type.toString().toLowerCase() + " actions. Read the docs for more information.");
                return null;
            }
        }

        action_list.sort(new EventComparator());
        actions.computeIfAbsent(config, c -> new ConcurrentHashMap<>()).put(type, action_list);

        return action_list;
    }

    public static void clearActions(Platforms plat) {
        actions.clear(); // Actions are parsed again the next time they are needed
    }

    private static AlertMode parseAlertMode(String value) {
        try {
            return AlertMode.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            return ChatPointsTTV.alertMode;
        }
    }

    private static void notifyFailure(String action, String msg) {
        ChatPointsTTV.log.warning(msg);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("interlive.manage")) {
                p.sendMessage(ChatColor.RED + action.toUpperCase() + " action failed: " + msg);
            }
        }
    }
}
