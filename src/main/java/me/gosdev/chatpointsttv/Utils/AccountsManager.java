package me.gosdev.chatpointsttv.Utils;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Platforms;

public class AccountsManager {
    private final File accountsFile;
    private final YamlConfiguration accounts;

    public AccountsManager() {
        accountsFile = new File(ChatPointsTTV.getPlugin().getDataFolder(), "accounts");
        accounts = YamlConfiguration.loadConfiguration(accountsFile);
    }

    public ConfigurationSection getCredentials(Platforms plat, String user) {
        ConfigurationSection credentials = accounts.getConfigurationSection(plat.getName().toLowerCase());

        if (credentials.contains(user)) {
            return credentials.getConfigurationSection(user);
        } else {
            return null;
        }
    }

    public List<String> getAccounts(Platforms plat) {
        return accounts.getStringList(plat.getName().toLowerCase());
    }

    public void saveAccount(Platforms plat, String user, Optional<HashMap<String, String>> credential) {
        if (credential.isPresent()) {
            if (!accounts.isConfigurationSection(plat.getName().toLowerCase()))  accounts.createSection(plat.getName().toLowerCase());
            ConfigurationSection platformAccounts = accounts.getConfigurationSection(plat.getName().toLowerCase()).createSection(user);

            for (String key : credential.get().keySet()) {
                platformAccounts.set(key, credential.get().get(key));
            }
        } else { // Just store user
            List<String> platformAccounts = accounts.getStringList(plat.getName().toLowerCase());
            if (platformAccounts.contains(user)) return;
            platformAccounts.add(user);
            accounts.set(plat.getName().toLowerCase(), platformAccounts);
        }
        save();
    }

    private String streamerPath(Platforms plat, String channel) {
        return "streamers." + plat.getName().toLowerCase() + "." + channel.toLowerCase().replace('.', '_');
    }

    /** Minecraft username linked to a channel, or null if none was saved. */
    public String getStreamer(Platforms plat, String channel) {
        return accounts.getString(streamerPath(plat, channel));
    }

    public void setStreamer(Platforms plat, String channel, String minecraftName) {
        accounts.set(streamerPath(plat, channel), minecraftName);
        save();
    }

    /** Runtime state of the plugin (active profile, events switch...), saved in the accounts file. */
    public String getState(String key, String def) {
        return accounts.getString("state." + key, def);
    }

    public boolean getStateBoolean(String key, boolean def) {
        return accounts.getBoolean("state." + key, def);
    }

    public void setState(String key, Object value) {
        accounts.set("state." + key, value);
        save();
    }

    /** Profile chosen by a streamer (key = lowercase player name), or null if they follow the default profile. */
    public String getStreamerProfile(String key) {
        return accounts.getString("state.streamers." + key);
    }

    /** Saves the profile of a streamer. A null profile removes their choice. */
    public void setStreamerProfile(String key, String profile) {
        accounts.set("state.streamers." + key, profile);
        save();
    }

    /**
     * A profile was renamed (newName) or deleted (newName == null): streamers that used it follow the new name or go back
     * to the default profile, and the default profile selection is updated too.
     */
    public void replaceProfile(String oldName, String newName) {
        ConfigurationSection choices = accounts.getConfigurationSection("state.streamers");
        if (choices != null) {
            for (String key : choices.getKeys(false)) {
                if (oldName.equalsIgnoreCase(choices.getString(key))) accounts.set("state.streamers." + key, newName);
            }
        }
        if (oldName.equalsIgnoreCase(accounts.getString("state.profile"))) accounts.set("state.profile", newName == null ? "default" : newName);
        save();
    }

    /** Worlds where a streamer's events work (key = lowercase player name), or null if they follow the default list. */
    public List<String> getStreamerWorlds(String key) {
        String path = "state.streamer-worlds." + key;
        return accounts.isList(path) ? accounts.getStringList(path) : null;
    }

    /** Saves the worlds of a streamer. A null list removes their choice. */
    public void setStreamerWorlds(String key, List<String> worlds) {
        accounts.set("state.streamer-worlds." + key, worlds);
        save();
    }

    public void clearStreamerProfiles() {
        accounts.set("state.streamers", null);
        save();
    }

    public void removeAccount(Platforms plat, String user) {
        accounts.getConfigurationSection(plat.getName().toLowerCase()).set(user, null);
        save();
    }

    private void save() {
        try {
            accounts.save(accountsFile);
        } catch (IOException e) {
            ChatPointsTTV.log.severe("Interlive: There was an issue saving account session credentials.");
        }
    }
}
