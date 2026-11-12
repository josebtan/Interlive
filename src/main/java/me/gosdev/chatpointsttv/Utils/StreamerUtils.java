package me.gosdev.chatpointsttv.Utils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Platforms;

/**
 * Resolves which Minecraft player is the streamer behind a Twitch/TikTok channel.
 * The link between channel and player is stored in the "accounts" file when the account is linked.
 * This allows several streamers to share the same configuration: the {streamer} tag, the in-game
 * alerts, the stream chat and the event actions always refer to the streamer whose channel produced the event.
 */
public class StreamerUtils {
    private static final Map<UUID, Long> lastWorldNotice = new ConcurrentHashMap<>();
    private static final Pattern TAG = Pattern.compile("\\{streamer\\}", Pattern.CASE_INSENSITIVE);

    public static boolean hasTag(String text) {
        return text != null && TAG.matcher(text).find();
    }

    public static String replaceTag(String text, String minecraftName) {
        return TAG.matcher(text).replaceAll(Matcher.quoteReplacement(minecraftName));
    }

    /**
     * Minecraft username linked to a channel in the accounts file.
     * Falls back to the channel name itself (same name on Twitch/TikTok and Minecraft).
     */
    public static String getMinecraftName(Platforms platform, String channel) {
        if (channel == null) return null;

        if (ChatPointsTTV.getPlugin() != null && ChatPointsTTV.getAccountsManager() != null) {
            String name = ChatPointsTTV.getAccountsManager().getStreamer(platform, channel);
            if (name != null && !name.isBlank()) return name.trim();
        }
        return channel;
    }

    /** Online player that is the streamer of this channel, or null if there is none. */
    public static Player getPlayer(Platforms platform, String channel) {
        String name = getMinecraftName(platform, channel);
        if (name == null) return null;
        return Bukkit.getPlayerExact(name);
    }

    /** Worlds where events work (ENABLED_WORLDS in config.yml). "world" if the option is missing. */
    public static List<String> getEnabledWorlds() {
        FileConfiguration config = ChatPointsTTV.getPlugin() != null ? ChatPointsTTV.getPluginConfig() : null;
        if (config == null || !config.contains("ENABLED_WORLDS")) return Collections.singletonList("world");
        if (config.isString("ENABLED_WORLDS")) return Collections.singletonList(config.getString("ENABLED_WORLDS"));
        return config.getStringList("ENABLED_WORLDS");
    }

    /** Worlds where the events of a streamer (player name) work: their own list, or the default one (ENABLED_WORLDS). */
    public static List<String> getEnabledWorlds(String player) {
        List<String> own = ProfileManager.getStreamerWorlds(player);
        return own != null ? own : getEnabledWorlds();
    }

    /** Whether the events of a streamer work in a world. A "*" in the list allows every world. */
    public static boolean isWorldEnabled(String player, World world) {
        for (String name : getEnabledWorlds(player)) {
            if (name.equals("*") || name.equalsIgnoreCase(world.getName())) return true;
        }
        return false;
    }

    /** Logs that events are being ignored in the streamer's world (at most once a minute per streamer). */
    public static void noticeDisabledWorld(Player streamer) {
        long now = System.currentTimeMillis();
        Long last = lastWorldNotice.get(streamer.getUniqueId());
        if (last != null && now - last < 60000) return;
        lastWorldNotice.put(streamer.getUniqueId(), now);

        ChatPointsTTV.log.info("Interlive: Ignoring events for " + streamer.getName() + " because they are in the world \"" + streamer.getWorld().getName() + "\", which isn't in the enabled worlds of this streamer (ENABLED_WORLDS in config.yml, or the list they chose in the menu).");
    }

    /**
     * Saves which Minecraft player is the streamer of a channel when it gets linked.
     * Uses the given player name, or else the player running the command. From the console without a
     * player name nothing is saved and the channel name is used as the player name.
     */
    public static void registerStreamer(CommandSender sender, Platforms platform, String channel, String playerName) {
        String name = playerName;
        if (name == null && sender instanceof Player) name = sender.getName();

        if (name == null) {
            if (ChatPointsTTV.getAccountsManager().getStreamer(platform, channel) == null) {
                sender.sendMessage(ChatPointsTTV.msgPrefix + "No Minecraft player was set for " + channel + ", so the player named \"" + channel + "\" will be used. Link the account in-game (or add a player name when linking) to change it.");
            }
            return;
        }

        ChatPointsTTV.getAccountsManager().setStreamer(platform, channel, name);
        sender.sendMessage(ChatPointsTTV.msgPrefix + channel + "'s events will affect the Minecraft player " + name + ".");
    }
}
