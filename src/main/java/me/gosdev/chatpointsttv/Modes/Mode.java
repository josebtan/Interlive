package me.gosdev.chatpointsttv.Modes;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import me.gosdev.chatpointsttv.ChatPointsTTV;

/**
 * A mode is an interactive activity a streamer can do (like Diamond Search). Every mode is a module, delivered as an
 * addon (a separate plugin that depends on Interlive) that registers its Mode with {@link ModeManager#register}.
 * Each module has its own folder, plugins/Interlive/modules/&lt;id&gt;/, for its configuration.
 */
public abstract class Mode {
    /** Short name of the mode, used in the folder of the module and in the events, e.g. "diamondsearch". */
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

    /**
     * Opens the menu of this mode for a streamer (subject is their player name). The viewer is the streamer or an admin.
     * Build it with the menu toolkit of Interlive (GUI.Menus.createModeMenu).
     */
    public abstract void openMenu(Player viewer, String subject);

    /** Reads the configuration again (called when Interlive is reloaded). */
    public void reload() {
    }

    /** The folder of this module: plugins/Interlive/modules/&lt;id&gt;/ */
    public File getFolder() {
        return ModeManager.getModuleFolder(getId());
    }

    /**
     * Reads config.yml from the folder of the module. The first time, the default one is copied from the jar
     * of the addon that owns the mode.
     */
    protected FileConfiguration loadConfig(Plugin owner) {
        File file = new File(getFolder(), "config.yml");
        if (!file.exists()) {
            try (InputStream defaults = owner.getResource("config.yml")) {
                if (defaults != null) Files.copy(defaults, file.toPath());
            } catch (IOException e) {
                ChatPointsTTV.log.warning("Interlive: Couldn't save the default configuration of " + getId() + ": " + e.getMessage());
            }
        }
        return YamlConfiguration.loadConfiguration(file);
    }
}
