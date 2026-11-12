package me.gosdev.chatpointsttv.Modes;

import java.io.File;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import me.gosdev.chatpointsttv.ChatPointsTTV;

/**
 * A mode is an interactive activity a streamer can do (like Diamond Search). Every mode is a module with its own
 * configuration file (plugins/Interlive/modes/&lt;id&gt;.yml), its own menu and its own actions for the events.
 */
public abstract class Mode {
    /** Short name used in the configuration of the events, e.g. "diamond-search". */
    public abstract String getId();

    public abstract String getName();

    public abstract String getDescription();

    public abstract Material getIcon();

    /** Whether the mode is running for a streamer. */
    public abstract boolean isActive(Player player);

    /** Stops the mode for a streamer. */
    public abstract void stop(Player player);

    /** Stops the mode for everyone. */
    public abstract void stopAll();

    /** Names of the streamers that are doing this mode right now. */
    public abstract List<String> getActiveStreamers();

    /**
     * An interaction coming from an event (MODE {id} {action} [arguments]) for a streamer that is doing this mode.
     * May be called from any thread. Returns a text describing the problem, or null if everything went well.
     */
    public abstract String onAction(Player player, String action, String[] args);

    /** Reads the configuration file of the mode, saving the default one the first time. */
    protected FileConfiguration loadConfig() {
        File file = new File(ChatPointsTTV.getPlugin().getDataFolder(), "modes/" + getId() + ".yml");
        if (!file.exists()) ChatPointsTTV.getPlugin().saveResource("modes/" + getId() + ".yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }
}
