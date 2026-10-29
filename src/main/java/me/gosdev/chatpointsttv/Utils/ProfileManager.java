package me.gosdev.chatpointsttv.Utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import net.md_5.bungee.api.ChatColor;

/**
 * Event profiles: several sets of event configurations (e.g. survival, a minigame...) that can be switched on the fly.
 * The "default" profile is made of the tiktok.yml and twitch.yml files in the plugin folder.
 * Any other profile lives in profiles/&lt;name&gt;/ with its own tiktok.yml and twitch.yml.
 * The active profile (and whether events are enabled) is saved in the "accounts" file.
 */
public class ProfileManager {
    public static final String DEFAULT = "default";
    public static final String FOLDER = "profiles";
    public static final String[] FILES = {"tiktok.yml", "twitch.yml"};

    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    /** Master switch: when false, every event is ignored (connections and chat stay up). */
    public static volatile boolean eventsEnabled = true;

    public static void loadState() {
        eventsEnabled = ChatPointsTTV.getAccountsManager().getStateBoolean("events", true);
    }

    public static void setEventsEnabled(boolean enabled) {
        eventsEnabled = enabled;
        ChatPointsTTV.getAccountsManager().setState("events", enabled);
    }

    private static File dataFolder() {
        return ChatPointsTTV.getPlugin().getDataFolder();
    }

    public static boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public static boolean isReservedName(String name) {
        return name.equalsIgnoreCase(DEFAULT) || name.equalsIgnoreCase("create") || name.equalsIgnoreCase("list");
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

    public static String getActive() {
        String name = ChatPointsTTV.getAccountsManager().getState("profile", DEFAULT);
        if (!exists(name)) {
            ChatPointsTTV.log.warning("ChatPointsTTV: The active profile \"" + name + "\" doesn't exist. Using the default profile.");
            return DEFAULT;
        }
        return name.equalsIgnoreCase(DEFAULT) ? DEFAULT : name;
    }

    public static File getFile(String profile, String fileName) {
        if (profile.equalsIgnoreCase(DEFAULT)) return new File(dataFolder(), fileName);
        return new File(new File(new File(dataFolder(), FOLDER), profile), fileName);
    }

    /** Loads a configuration file (tiktok.yml / twitch.yml) from the active profile. */
    public static FileConfiguration load(String fileName) {
        String active = getActive();
        File file = getFile(active, fileName);

        if (active.equals(DEFAULT) && !file.exists()) {
            ChatPointsTTV.getPlugin().saveResource(fileName, false);
        }
        if (!file.exists()) {
            ChatPointsTTV.log.warning("ChatPointsTTV: Profile \"" + active + "\" has no " + fileName + ". No events will be handled for that platform until you add it.");
            return new YamlConfiguration();
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    /** Loads a configuration file from the default profile (used for settings every profile can share, like API keys). */
    public static FileConfiguration loadDefault(String fileName) {
        File file = getFile(DEFAULT, fileName);
        if (!file.exists()) return new YamlConfiguration();
        return YamlConfiguration.loadConfiguration(file);
    }

    /** Creates a new profile as a copy of the default one. */
    public static void create(String name) throws IOException {
        File dir = new File(new File(dataFolder(), FOLDER), name);
        if (!dir.mkdirs()) throw new IOException("Couldn't create the folder " + dir.getPath());

        for (String fileName : FILES) {
            File source = getFile(DEFAULT, fileName);
            if (!source.exists()) ChatPointsTTV.getPlugin().saveResource(fileName, false);
            Files.copy(source.toPath(), new File(dir, fileName).toPath());
        }
    }

    /** Makes a profile the active one and applies it without restarting the whole plugin. */
    public static void switchTo(CommandSender sender, String name) {
        String target = null;
        for (String profile : list()) {
            if (profile.equalsIgnoreCase(name)) target = profile;
        }
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Profile \"" + name + "\" doesn't exist. Use /cpttv profile to see the available ones.");
            return;
        }

        if (target.equals(getActive())) {
            sender.sendMessage(ChatPointsTTV.msgPrefix + "Profile \"" + target + "\" is already active.");
            return;
        }

        ChatPointsTTV.getAccountsManager().setState("profile", target);

        // TikTok reads its events whenever one happens, so reloading the configuration is enough
        TikTokClient tiktok = ChatPointsTTV.getTikTok();
        if (tiktok != null && tiktok.isStarted() && !tiktok.isReloading()) tiktok.reloadProfile();

        // Twitch subscribes to event types and manages rewards when it starts, so its module is restarted
        TwitchClient twitch = ChatPointsTTV.getTwitch();
        if (twitch != null && twitch.isStarted() && !twitch.reloading.get()) ChatPointsTTV.reloadTwitch(sender);

        sender.sendMessage(ChatPointsTTV.msgPrefix + "Profile " + ChatColor.GREEN + target + ChatColor.WHITE + " is now active.");
    }
}
