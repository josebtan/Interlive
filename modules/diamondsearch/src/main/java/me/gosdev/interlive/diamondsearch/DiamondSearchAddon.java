package me.gosdev.interlive.diamondsearch;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.bukkit.plugin.java.JavaPlugin;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Modes.ModeManager;

/** Addon of Interlive: registers the Diamond Search mode. Its files live in plugins/Interlive/modules/diamondsearch/. */
public class DiamondSearchAddon extends JavaPlugin {
    private DiamondSearchMode mode;

    @Override
    public void onEnable() {
        copyOldConfig();

        mode = new DiamondSearchMode(this);
        ModeManager.register(this, mode);
        getLogger().info("Diamond Search registered. Its configuration is in plugins/Interlive/modules/diamondsearch/");
    }

    @Override
    public void onDisable() {
        if (mode != null) ModeManager.unregister(mode);
    }

    /** When Diamond Search was part of Interlive its file was plugins/Interlive/modes/diamond-search.yml: keep that configuration. */
    private void copyOldConfig() {
        File old = new File(ChatPointsTTV.getPlugin().getDataFolder(), "modes/diamond-search.yml");
        File config = new File(ModeManager.getModuleFolder("diamondsearch"), "config.yml");
        if (!old.exists() || config.exists()) return;

        try {
            Files.copy(old.toPath(), config.toPath());
            getLogger().info("Your old modes/diamond-search.yml was copied to modules/diamondsearch/config.yml.");
        } catch (IOException e) {
            getLogger().warning("Couldn't copy your old Diamond Search configuration: " + e.getMessage());
        }
    }
}
