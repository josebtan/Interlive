package me.gosdev.chatpointsttv.Utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.Twitch.Channel;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import net.md_5.bungee.api.ChatColor;

/**
 * Event profiles: several sets of event configurations (e.g. survival, a minigame...).
 * The list of profiles is shared by every streamer, but each streamer can have a different one active.
 *
 * The "default" profile is made of the tiktok.yml and twitch.yml files in the plugin folder.
 * Any other profile lives in profiles/&lt;name&gt;/ with its own tiktok.yml and twitch.yml.
 * The default profile is used by every streamer that has not chosen their own.
 * Which profile each streamer uses (and whether events are enabled) is saved in the "accounts" file.
 */
public class ProfileManager {
    public static final String DEFAULT = "default";
    public static final String FOLDER = "profiles";
    public static final String[] FILES = {"tiktok.yml", "twitch.yml"};

    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final String[] RESERVED = {DEFAULT, "create", "list", "reset", "all", "rename", "delete"};

    /** Master switch: when false, every event is ignored (connections and chat stay up). */
    public static volatile boolean eventsEnabled = true;

    private static final Map<String, FileConfiguration> cache = new ConcurrentHashMap<>();

    /** A linked channel and the Minecraft player that is its streamer. */
    public static class LinkedChannel {
        public final Platforms platform;
        public final String channel;
        public final String player;

        private LinkedChannel(Platforms platform, String channel, String player) {
            this.platform = platform;
            this.channel = channel;
            this.player = player;
        }
    }

    // ------------------------------------------------------------------------------------------
    //  State
    // ------------------------------------------------------------------------------------------

    public static void loadState() {
        eventsEnabled = ChatPointsTTV.getAccountsManager().getStateBoolean("events", true);
    }

    public static void setEventsEnabled(boolean enabled) {
        eventsEnabled = enabled;
        ChatPointsTTV.getAccountsManager().setState("events", enabled);
    }

    /** Whether the events of one streamer (player name) are switched on. */
    public static boolean areEventsEnabledFor(String player) {
        return ChatPointsTTV.getAccountsManager().getStateBoolean("streamer-events." + playerKey(player), true);
    }

    public static void setEventsEnabledFor(String player, boolean enabled) {
        ChatPointsTTV.getAccountsManager().setState("streamer-events." + playerKey(player), enabled);
    }

    /** Worlds chosen by a streamer (player name) for their events, or null if they follow the default list. */
    public static List<String> getStreamerWorlds(String player) {
        return ChatPointsTTV.getAccountsManager().getStreamerWorlds(playerKey(player));
    }

    public static void setStreamerWorlds(String player, List<String> worlds) {
        ChatPointsTTV.getAccountsManager().setStreamerWorlds(playerKey(player), worlds);
    }

    private static File dataFolder() {
        return ChatPointsTTV.getPlugin().getDataFolder();
    }

    // ------------------------------------------------------------------------------------------
    //  Profiles
    // ------------------------------------------------------------------------------------------

    public static boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public static boolean isReservedName(String name) {
        for (String reserved : RESERVED) {
            if (reserved.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static boolean exists(String name) {
        if (name == null) return false;
        if (name.equalsIgnoreCase(DEFAULT)) return true;
        if (!isValidName(name)) return false;
        return new File(new File(dataFolder(), FOLDER), name).isDirectory();
    }

    /** All profile names, "default" first. */
    public static List<String> list() {
        List<String> profiles = new ArrayList<>();
        profiles.add(DEFAULT);

        File[] dirs = new File(dataFolder(), FOLDER).listFiles(File::isDirectory);
        if (dirs != null) {
            Arrays.sort(dirs);
            for (File dir : dirs) {
                if (isValidName(dir.getName()) && !dir.getName().equalsIgnoreCase(DEFAULT)) profiles.add(dir.getName());
            }
        }
        return profiles;
    }

    /** The profile name as it is written on disk (case-insensitive lookup), or null if it doesn't exist. */
    public static String resolve(String name) {
        for (String profile : list()) {
            if (profile.equalsIgnoreCase(name)) return profile;
        }
        return null;
    }

    /** Profile used by every streamer that hasn't chosen their own. */
    public static String getDefaultProfile() {
        String name = ChatPointsTTV.getAccountsManager().getState("profile", DEFAULT);
        String resolved = resolve(name);
        if (resolved == null) {
            ChatPointsTTV.log.warning("Interlive: The default profile \"" + name + "\" doesn't exist. Using the \"" + DEFAULT + "\" profile.");
            return DEFAULT;
        }
        return resolved;
    }

    private static String playerKey(String player) {
        return player.toLowerCase().replace('.', '_');
    }

    public static boolean hasOwnProfile(String player) {
        String own = ChatPointsTTV.getAccountsManager().getStreamerProfile(playerKey(player));
        return own != null && resolve(own) != null;
    }

    /** Profile in use by a streamer (identified by their Minecraft player name). */
    public static String getProfileOfPlayer(String player) {
        String own = ChatPointsTTV.getAccountsManager().getStreamerProfile(playerKey(player));
        String resolved = own == null ? null : resolve(own);
        return resolved != null ? resolved : getDefaultProfile();
    }

    /** Profile in use by the streamer of a channel. */
    public static String getProfileFor(Platforms platform, String channel) {
        String player = StreamerUtils.getMinecraftName(platform, channel);
        return player == null ? getDefaultProfile() : getProfileOfPlayer(player);
    }

    // ------------------------------------------------------------------------------------------
    //  Configuration files
    // ------------------------------------------------------------------------------------------

    public static String fileName(Platforms platform) {
        return platform == Platforms.TIKTOK ? "tiktok.yml" : "twitch.yml";
    }

    /** plugins/Interlive/profiles/&lt;profile&gt;/&lt;file&gt;. The default profile is one more profile: profiles/default/ */
    public static File getFile(String profile, String fileName) {
        return new File(new File(new File(dataFolder(), FOLDER), profile), fileName);
    }

    /** Copies a default file (the template inside the jar) to a place of the default profile. */
    private static void saveDefaultFile(String fileName, File target) {
        try (InputStream template = ChatPointsTTV.getPlugin().getResource(fileName)) {
            if (template == null) return;
            target.getParentFile().mkdirs();
            Files.copy(template, target.toPath());
        } catch (IOException e) {
            ChatPointsTTV.log.warning("Interlive: Couldn't create " + target.getPath() + ": " + e.getMessage());
        }
    }

    /**
     * The default profile used to be tiktok.yml and twitch.yml in the plugin folder. Now it lives in profiles/default/ like the
     * others, so those files are moved there (once).
     */
    public static void migrateLegacyDefault() {
        File profileFolder = new File(new File(dataFolder(), FOLDER), DEFAULT);
        for (String fileName : FILES) {
            File legacy = new File(dataFolder(), fileName);
            File target = new File(profileFolder, fileName);
            if (!legacy.exists() || target.exists()) continue;

            try {
                profileFolder.mkdirs();
                Files.move(legacy.toPath(), target.toPath());
                ChatPointsTTV.log.info("Interlive: " + fileName + " was moved to plugins/Interlive/profiles/default/" + fileName + " (the default profile lives with the others now).");
            } catch (IOException e) {
                ChatPointsTTV.log.warning("Interlive: Couldn't move " + fileName + " to the default profile: " + e.getMessage());
            }
        }
    }

    /** Configuration of a platform for a given profile. */
    public static FileConfiguration getConfig(Platforms platform, String profile) {
        return cache.computeIfAbsent(platform.name() + ":" + profile, k -> {
            String fileName = fileName(platform);
            File file = getFile(profile, fileName);

            if (profile.equalsIgnoreCase(DEFAULT) && !file.exists()) saveDefaultFile(fileName, file);
            if (!file.exists()) {
                ChatPointsTTV.log.warning("Interlive: Profile \"" + profile + "\" has no " + fileName + ". No events will be handled for that platform while it is in use.");
                return new YamlConfiguration();
            }
            return YamlConfiguration.loadConfiguration(file);
        });
    }

    /** Configuration of a platform for the streamer of a channel (the one from their profile). */
    public static FileConfiguration getConfigFor(Platforms platform, String channel) {
        return getConfig(platform, getProfileFor(platform, channel));
    }

    /** Forgets the loaded files so they are read again from disk. */
    public static void clearCache() {
        cache.clear();
    }

    public static void clearCache(Platforms platform) {
        cache.keySet().removeIf(key -> key.startsWith(platform.name() + ":"));
    }

    /** Creates a new profile as a copy of the default one. */
    public static void create(String name) throws IOException {
        File dir = new File(new File(dataFolder(), FOLDER), name);
        if (!dir.mkdirs()) throw new IOException("Couldn't create the folder " + dir.getPath());

        for (String fileName : FILES) {
            File source = getFile(DEFAULT, fileName);
            if (!source.exists()) saveDefaultFile(fileName, source);
            if (source.exists()) Files.copy(source.toPath(), new File(dir, fileName).toPath());
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Streamers
    // ------------------------------------------------------------------------------------------

    /** Every linked channel (TikTok accounts and connected Twitch channels) with its streamer. */
    public static List<LinkedChannel> getLinkedChannels() {
        List<LinkedChannel> channels = new ArrayList<>();

        for (String user : ChatPointsTTV.getAccountsManager().getAccounts(Platforms.TIKTOK)) {
            if (user.isBlank()) continue;
            channels.add(new LinkedChannel(Platforms.TIKTOK, user, StreamerUtils.getMinecraftName(Platforms.TIKTOK, user)));
        }

        TwitchClient twitch = ChatPointsTTV.getTwitch();
        if (twitch != null && twitch.isStarted()) {
            for (String channel : twitch.getListenedChannels().keySet()) {
                channels.add(new LinkedChannel(Platforms.TWITCH, channel, StreamerUtils.getMinecraftName(Platforms.TWITCH, channel)));
            }
        }
        return channels;
    }

    /** Linked channels grouped by streamer (Minecraft player). The key is the lowercase player name. */
    public static Map<String, List<LinkedChannel>> getStreamers() {
        Map<String, List<LinkedChannel>> streamers = new LinkedHashMap<>();
        for (LinkedChannel channel : getLinkedChannels()) {
            streamers.computeIfAbsent(channel.player.toLowerCase(), k -> new ArrayList<>()).add(channel);
        }
        return streamers;
    }

    /** Whether a channel is live right now (a TikTok LIVE the plugin is connected to, or a Twitch channel that is streaming). */
    public static boolean isLive(Platforms platform, String channel) {
        if (platform == Platforms.TIKTOK) {
            TikTokClient tiktok = ChatPointsTTV.getTikTok();
            if (tiktok == null || !tiktok.isStarted()) return false;
            for (String user : tiktok.getClients().keySet()) {
                if (user.equalsIgnoreCase(channel)) return true;
            }
            return false;
        }

        TwitchClient twitch = ChatPointsTTV.getTwitch();
        if (twitch == null || !twitch.isStarted()) return false;
        Channel twitchChannel = twitch.getListenedChannels().get(channel.toLowerCase());
        return twitchChannel != null && twitchChannel.isLive();
    }

    /** Finds a streamer by their player name or by the name of one of their channels. Returns the player name, or null. */
    public static String resolveStreamer(String name) {
        for (LinkedChannel channel : getLinkedChannels()) {
            if (channel.player.equalsIgnoreCase(name) || channel.channel.equalsIgnoreCase(name)) return channel.player;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------
    //  Changing profiles
    // ------------------------------------------------------------------------------------------

    /**
     * Sets the profile used by every streamer without their own.
     * With clearOverrides, the individual choices are removed too, so everyone ends up on this profile.
     */
    public static void setDefaultProfile(CommandSender sender, String name, boolean clearOverrides) {
        String profile = resolve(name);
        if (profile == null) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + name + "\" doesn't exist. Use /il profile to see the available ones.");
            return;
        }
        if (profile.equals(getDefaultProfile()) && !clearOverrides) {
            sender.sendMessage(ChatPointsTTV.msgPrefix + "\"" + profile + "\" is already the default profile.");
            return;
        }

        Predicate<String> affected = player -> clearOverrides || !hasOwnProfile(player);
        Runnable change = () -> {
            ChatPointsTTV.getAccountsManager().setState("profile", profile);
            if (clearOverrides) ChatPointsTTV.getAccountsManager().clearStreamerProfiles();
        };
        String message = clearOverrides
            ? "Every streamer now uses the profile " + ChatColor.GREEN + profile + ChatColor.WHITE + "."
            : "The default profile is now " + ChatColor.GREEN + profile + ChatColor.WHITE + " (streamers with their own profile keep it).";
        apply(sender, affected, change, message);
    }

    /** Sets the profile of one streamer. A null profile makes them follow the default profile again. */
    public static void setStreamerProfile(CommandSender sender, String player, String name) {
        String profile = name == null ? null : resolve(name);
        if (name != null && profile == null) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + name + "\" doesn't exist. Use /il profile to see the available ones.");
            return;
        }
        if (profile == null ? !hasOwnProfile(player) : (profile.equals(getProfileOfPlayer(player)) && hasOwnProfile(player))) {
            sender.sendMessage(ChatPointsTTV.msgPrefix + player + " is already using that.");
            return;
        }

        Predicate<String> affected = other -> other.equalsIgnoreCase(player);
        Runnable change = () -> ChatPointsTTV.getAccountsManager().setStreamerProfile(playerKey(player), profile);
        String message = profile == null
            ? player + " now follows the default profile " + ChatColor.GREEN + getDefaultProfile() + ChatColor.WHITE + "."
            : player + " now uses the profile " + ChatColor.GREEN + profile + ChatColor.WHITE + ".";
        apply(sender, affected, change, message);
    }

    /** Deletes a profile. The streamers that were using it go back to the default profile. */
    public static void delete(CommandSender sender, String name) {
        String profile = resolve(name);
        if (profile == null) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + name + "\" doesn't exist. Use /il profile to see the available ones.");
            return;
        }
        if (profile.equals(DEFAULT)) {
            sender.sendMessage(ChatColor.RED + "The default profile can't be deleted.");
            return;
        }

        Predicate<String> affected = player -> profile.equalsIgnoreCase(getProfileOfPlayer(player));
        Runnable change = () -> {
            ChatPointsTTV.getAccountsManager().replaceProfile(profile, null);
            try {
                deleteDirectory(new File(new File(dataFolder(), FOLDER), profile));
            } catch (IOException e) {
                ChatPointsTTV.log.warning("Interlive: Couldn't delete the profile folder of \"" + profile + "\": " + e.getMessage());
            }
            clearCache();
        };
        apply(sender, affected, change, "Profile " + ChatColor.GREEN + profile + ChatColor.WHITE + " deleted. The streamers that used it follow the default profile now.");
    }

    /** Renames a profile. The streamers that were using it keep using it. */
    public static void rename(CommandSender sender, String oldName, String newName) {
        String profile = resolve(oldName);
        if (profile == null) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + oldName + "\" doesn't exist. Use /il profile to see the available ones.");
            return;
        }
        if (profile.equals(DEFAULT)) {
            sender.sendMessage(ChatColor.RED + "The default profile can't be renamed.");
            return;
        }
        if (!isValidName(newName) || isReservedName(newName)) {
            sender.sendMessage(ChatColor.RED + "Invalid name. Use 1-32 letters, numbers, - or _ (some words are reserved, like \"default\").");
            return;
        }
        if (exists(newName)) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + newName + "\" already exists.");
            return;
        }

        Predicate<String> affected = player -> profile.equalsIgnoreCase(getProfileOfPlayer(player));
        Runnable change = () -> {
            try {
                File folder = new File(dataFolder(), FOLDER);
                Files.move(new File(folder, profile).toPath(), new File(folder, newName).toPath());
                ChatPointsTTV.getAccountsManager().replaceProfile(profile, newName);
            } catch (IOException e) {
                ChatPointsTTV.log.warning("Interlive: Couldn't rename the profile \"" + profile + "\": " + e.getMessage());
            }
            clearCache();
        };
        apply(sender, affected, change, "Profile " + ChatColor.GREEN + profile + ChatColor.WHITE + " renamed to " + ChatColor.GREEN + newName + ChatColor.WHITE + ".");
    }

    private static void deleteDirectory(File directory) throws IOException {
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory()) deleteDirectory(child);
                else Files.deleteIfExists(child.toPath());
            }
        }
        Files.deleteIfExists(directory.toPath());
    }

    /**
     * Applies a profile change. TikTok reads the events of each streamer's profile as they happen, so nothing else is needed.
     * Twitch subscribes to its event types and manages rewards when it starts, so if an affected streamer is connected
     * the Twitch module is restarted around the change.
     */
    private static void apply(CommandSender sender, Predicate<String> affectedPlayer, Runnable change, String message) {
        TwitchClient twitch = ChatPointsTTV.getTwitch();
        boolean twitchAffected = false;

        if (twitch != null && twitch.isStarted()) {
            for (String channel : twitch.getListenedChannels().keySet()) {
                String player = StreamerUtils.getMinecraftName(Platforms.TWITCH, channel);
                if (player != null && affectedPlayer.test(player)) {
                    twitchAffected = true;
                    break;
                }
            }
        }

        if (twitchAffected) {
            if (twitch.reloading.get()) {
                sender.sendMessage(ChatColor.RED + "The Twitch module is restarting. Try again in a few seconds.");
                return;
            }
            ChatPointsTTV.reloadTwitch(sender, change); // The change is applied once Twitch has stopped, before it starts again
        } else {
            change.run();
        }
        sender.sendMessage(ChatPointsTTV.msgPrefix + message);
    }
}
