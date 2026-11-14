package me.gosdev.chatpointsttv.Modes;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import me.gosdev.chatpointsttv.ChatPointsTTV;

/**
 * Registry of the modes. The modes are modules delivered as addons (separate plugins that depend on Interlive):
 * an addon registers its Mode when it is enabled and unregisters it when it is disabled.
 */
public class ModeManager {
    private static final Map<String, Mode> modes = new LinkedHashMap<>();

    /** Called by Interlive when it starts (and when it is reloaded): creates the modules folder and reloads the modes already registered. */
    public static void init(Plugin plugin) {
        getModulesFolder().mkdirs();
        for (Mode mode : getModes()) mode.reload();
    }

    /** Called when Interlive is disabled or reloaded: stops every mode. The addons keep their modes registered. */
    public static void shutdown() {
        stopAll();
    }

    /** plugins/Interlive/modules/ */
    public static File getModulesFolder() {
        return new File(ChatPointsTTV.getPlugin().getDataFolder(), "modules");
    }

    /** plugins/Interlive/modules/&lt;id&gt;/ (created if needed) */
    public static File getModuleFolder(String id) {
        File folder = new File(getModulesFolder(), normalize(id));
        folder.mkdirs();
        return folder;
    }

    /** Registers a mode of an addon. If it is a Listener, it is registered for that addon. */
    public static void register(Plugin owner, Mode mode) {
        modes.put(normalize(mode.getId()), mode);
        if (mode instanceof Listener) Bukkit.getPluginManager().registerEvents((Listener) mode, owner);
    }

    /** Unregisters a mode (and stops it). Addons call it when they are disabled. */
    public static void unregister(Mode mode) {
        mode.stopAll();
        modes.remove(normalize(mode.getId()));
        if (mode instanceof Listener) HandlerList.unregisterAll((Listener) mode);
    }

    public static Collection<Mode> getModes() {
        return new ArrayList<>(modes.values());
    }

    /** Finds a mode by its id. Dashes and underscores are ignored: "diamondsearch" and "diamond-search" are the same. */
    public static Mode get(String id) {
        return id == null ? null : modes.get(normalize(id));
    }

    /** The mode a streamer is doing right now, or null. */
    public static Mode getActiveMode(Player player) {
        for (Mode mode : modes.values()) {
            if (mode.isActive(player)) return mode;
        }
        return null;
    }

    public static void stopAll() {
        for (Mode mode : getModes()) mode.stopAll();
    }

    public static List<String> getIds() {
        return new ArrayList<>(modes.keySet());
    }

    private static String normalize(String id) {
        return id.toLowerCase().replace("-", "").replace("_", "");
    }
}
