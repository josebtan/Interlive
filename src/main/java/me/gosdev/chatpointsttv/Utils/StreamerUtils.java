package me.gosdev.chatpointsttv.Utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import me.gosdev.chatpointsttv.ChatPointsTTV;

/**
 * Resolves which Minecraft player is the streamer behind a Twitch/TikTok channel.
 * This allows several streamers to share the same configuration: the {streamer} tag and the
 * in-game stream chat always refer to the streamer whose channel produced the event.
 */
public class StreamerUtils {
    private static final Pattern TAG = Pattern.compile("\\{streamer\\}", Pattern.CASE_INSENSITIVE);

    public static boolean hasTag(String text) {
        return text != null && TAG.matcher(text).find();
    }

    public static String replaceTag(String text, String minecraftName) {
        return TAG.matcher(text).replaceAll(Matcher.quoteReplacement(minecraftName));
    }

    /**
     * Minecraft username linked to a channel. Looks it up in the STREAMERS section of config.yml
     * and falls back to the channel name itself (i.e. same name on Twitch/TikTok and Minecraft).
     */
    public static String getMinecraftName(String channel) {
        if (channel == null) return null;

        FileConfiguration config = ChatPointsTTV.getPlugin() != null ? ChatPointsTTV.getPluginConfig() : null;
        if (config != null) {
            ConfigurationSection map = config.getConfigurationSection("STREAMERS");
            if (map != null) {
                for (String key : map.getKeys(false)) {
                    if (!key.equalsIgnoreCase(channel)) continue;
                    String name = map.getString(key);
                    if (name != null && !name.isBlank()) return name.trim();
                }
            }
        }
        return channel;
    }

    /** Online player that is the streamer of this channel, or null if there is none. */
    public static Player getPlayer(String channel) {
        String name = getMinecraftName(channel);
        if (name == null) return null;
        return Bukkit.getPlayerExact(name);
    }
}
