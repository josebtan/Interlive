package me.gosdev.chatpointsttv.Modes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Registry of the modes. Each one is a module; to add a new one, create a Mode and register it in init(). */
public class ModeManager {
    private static final Map<String, Mode> modes = new LinkedHashMap<>();

    public static void init(Plugin plugin) {
        modes.clear();
        register(plugin, new DiamondSearchMode());
    }

    private static void register(Plugin plugin, Mode mode) {
        modes.put(mode.getId().toLowerCase(), mode);
        if (mode instanceof Listener) Bukkit.getPluginManager().registerEvents((Listener) mode, plugin);
    }

    /** Stops every mode (removing bars and other leftovers). Used when the plugin is disabled or reloaded. */
    public static void shutdown() {
        stopAll();
        modes.clear();
    }

    public static Collection<Mode> getModes() {
        return new ArrayList<>(modes.values());
    }

    public static Mode get(String id) {
        return id == null ? null : modes.get(id.toLowerCase());
    }

    /** The mode a streamer is doing right now, or null. */
    public static Mode getActiveMode(Player player) {
        for (Mode mode : modes.values()) {
            if (mode.isActive(player)) return mode;
        }
        return null;
    }

    public static void stopAll() {
        for (Mode mode : modes.values()) mode.stopAll();
    }

    public static List<String> getIds() {
        return new ArrayList<>(modes.keySet());
    }
}
