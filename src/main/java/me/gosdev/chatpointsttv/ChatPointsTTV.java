package me.gosdev.chatpointsttv;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.HashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import me.gosdev.chatpointsttv.GUI.Menus;
import me.gosdev.chatpointsttv.Modes.ModeManager;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import me.gosdev.chatpointsttv.Utils.AccountsManager;
import me.gosdev.chatpointsttv.Utils.FollowerLog;
import me.gosdev.chatpointsttv.Utils.MobLifetimeManager;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

public class ChatPointsTTV extends JavaPlugin {
    private final AtomicBoolean isReloading = new AtomicBoolean(false);
    private static AccountsManager accounts;
    private static ChatPointsTTV plugin;
    private static TwitchClient twitch;
    private static TikTokClient tiktok;
    private CommandController cmdController;
    private boolean firstRun = false;

    public static HashMap<String, String> locales;
    public static Boolean shouldMobsGlow;
    public static Boolean nameSpawnedMobs;
    public static AlertMode alertMode;
    public static Boolean logEvents;

    public static final Logger log = Bukkit.getLogger();
    public FileConfiguration config;

    public static final String msgPrefix = ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "[Interlive] " + ChatColor.WHITE + "" + ChatColor.RESET;

    public static enum permissions {
        BROADCAST("interlive.broadcast"),
        MANAGE("interlive.manage"),
        STREAMER("interlive.streamer"),
        TARGET("interlive.target");

        public final String permission_id;

        private permissions(String label) {
            this.permission_id = label;
        }
    }

    public static ChatPointsTTV getPlugin() {
        return plugin;
    }

    public static AccountsManager getAccountsManager() {
        return accounts;
    }

    public Boolean isReloading() {
        return isReloading.get();
    }

    public static TwitchClient getTwitch() {
        return twitch;
    }

    public static TikTokClient getTikTok() {
        return tiktok;
    }

    public static FileConfiguration getPluginConfig() {
        return plugin.config;
    }

    public static void enableTwitch(CommandSender p) {
        if (twitch == null || !twitch.isStarted()) twitch = new TwitchClient(p);
    }
    
    public static void enableTikTok(CommandSender p) {
        if (tiktok == null || !tiktok.isStarted()) tiktok = new TikTokClient(p);
    }

    /** Restarts only the Twitch module. The given change runs once Twitch has stopped and before it starts again. */
    public static void reloadTwitch(CommandSender sender, Runnable afterStop) {
        if (twitch == null || !twitch.isStarted()) return;
        if (!twitch.reloading.compareAndSet(false, true)) return;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            twitch.stop(sender);
            try {
                twitch.stopThread.join();
            } catch (InterruptedException ex) {
            }
            if (afterStop != null) afterStop.run();
            enableTwitch(sender);
        });
    }

    /**
     * Restarts the connection of one streamer (identified by their player name): their TikTok LIVEs are reconnected
     * and, if they have a Twitch channel, the Twitch module restarts.
     */
    public static void restartStreamer(CommandSender sender, String player) {
        boolean twitchChannel = false;
        int reconnected = 0;

        for (ProfileManager.LinkedChannel channel : ProfileManager.getLinkedChannels()) {
            if (!channel.player.equalsIgnoreCase(player)) continue;

            if (channel.platform == Platforms.TIKTOK) {
                if (tiktok != null && tiktok.isStarted() && !tiktok.isReloading()) {
                    tiktok.unlink(channel.channel, false);
                    tiktok.link(sender, channel.channel, false);
                    reconnected++;
                }
            } else {
                twitchChannel = true;
            }
        }

        if (twitchChannel) reloadTwitch(sender, null);

        if (reconnected == 0 && !twitchChannel) {
            sender.sendMessage(msgPrefix + ChatColor.RED + "There is nothing to restart: no connected channel is linked to " + player + ".");
        } else {
            sender.sendMessage(msgPrefix + "Restarting the connection of " + player + "...");
        }
    }

    /** Starts the Twitch module if it is stopped, or stops it if it is running. */
    public static void toggleTwitch(CommandSender sender) {
        if (twitch != null && twitch.isStarted()) {
            if (!twitch.reloading.get()) twitch.stop(sender);
        } else if (twitch == null || !twitch.reloading.get()) {
            enableTwitch(sender);
        }
    }

    /** Starts the TikTok module if it is stopped, or stops it if it is running. */
    public static void toggleTikTok(CommandSender sender) {
        if (tiktok != null && tiktok.isStarted()) {
            if (!tiktok.isReloading()) tiktok.stop(sender);
        } else if (tiktok == null || !tiktok.isReloading()) {
            enableTikTok(sender);
        }
    }

    /** Interlive used to be called ChatPointsTTV: the first time, copy the files of the old plugin folder (the old one is left untouched). */
    private void migrateOldFolder() {
        File oldFolder = new File(getDataFolder().getParentFile(), "ChatPointsTTV");
        if (!oldFolder.isDirectory() || new File(getDataFolder(), "config.yml").exists()) return;

        try (Stream<Path> files = Files.walk(oldFolder.toPath())) {
            for (Path source : (Iterable<Path>) files::iterator) {
                Path target = getDataFolder().toPath().resolve(oldFolder.toPath().relativize(source).toString());
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else if (!Files.exists(target)) {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target);
                }
            }
            log.info("Interlive: Your files from plugins/ChatPointsTTV (config, events, accounts and profiles) were copied to plugins/Interlive. The old folder was left untouched.");
        } catch (IOException e) {
            log.warning("Interlive: Couldn't copy your files from plugins/ChatPointsTTV: " + e.getMessage());
        }
    }

    @Override
    public void onEnable() {
        plugin = this;
        migrateOldFolder();
        ProfileManager.migrateLegacyDefault(); // tiktok.yml and twitch.yml now live in profiles/default/
        accounts = new AccountsManager();
        PluginManager pm = Bukkit.getServer().getPluginManager();
        ProfileManager.loadState();
        ProfileManager.clearCache();


        
        if (!plugin.getDataFolder().exists()) firstRun = true;

        this.saveDefaultConfig();
        reloadConfig();
        config = getConfig();

        logEvents = config.getBoolean("LOG_EVENTS", false);
        if (!config.contains("ENABLED_WORLDS")) {
            log.info("Interlive: ENABLED_WORLDS isn't in your config.yml, so events only work in the world \"world\". Add it to choose the worlds (use \"*\" for all of them).");
        }
        shouldMobsGlow = config.getBoolean("MOB_GLOW", false);
        alertMode = AlertMode.valueOf(config.getString("INGAME_ALERTS", "NONE").toUpperCase());
        nameSpawnedMobs = config.getBoolean("DISPLAY_NAME_ON_MOB", true);

        File stringsFile = new File(plugin.getDataFolder(), "locales.yml");
        if (!stringsFile.exists()) {
            plugin.saveResource("locales.yml", false);
        }
        
        FileConfiguration stringsYaml = YamlConfiguration.loadConfiguration(stringsFile);
        FileConfiguration defaultStrings = YamlConfiguration.loadConfiguration(plugin.getTextResource("locales.yml"));
        locales = new HashMap<>();
        for (String key : defaultStrings.getKeys(true)) {
            if (stringsYaml.isString(key)) {
                locales.put(key, stringsYaml.getString(key));
            } else {
                locales.put(key, defaultStrings.getString(key));
            }
        }

        if (cmdController == null) {
            cmdController = new CommandController();
            this.getCommand("il").setExecutor(cmdController);
            this.getCommand("il").setTabCompleter(cmdController);
        }

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id)) {
                p.spigot().sendMessage(new TextComponent("Interlive reloaded!"));
            }
        }

        if (config.getBoolean("ENABLE_TWITCH", true)) enableTwitch(Bukkit.getConsoleSender());  
        if (config.getBoolean("ENABLE_TIKTOK", true)) enableTikTok(Bukkit.getConsoleSender()); 

        if (firstRun) {
            Bukkit.getConsoleSender().sendMessage(msgPrefix + "Configuration files have just been created. You need to set up Interlive before using it.\nCheck out the installation guide at https://github.com/josebtan/Interlive/blob/streamer-mode/docs/Installation.md");
        }

        VersionCheck.check();

        pm.registerEvents(new Menus(), this); // In-game menus (/cpttv menu)
        ModeManager.init(this); // Modes (interactive activities for the streamers)
        MobLifetimeManager.init(this); // Mobs spawned with LIFETIME=... (they survive restarts and unloaded chunks)

        pm.registerEvents(new Listener() {
            @EventHandler
            public void onPlayerJoin(PlayerJoinEvent player) {
                if (!player.getPlayer().hasPermission(permissions.MANAGE.permission_id)) return;
                if (firstRun) {
                    TextComponent welcomeMsg = new TextComponent("  ------------ " + ChatColor.LIGHT_PURPLE + ChatColor.BOLD  + "Welcome to Interlive" + ChatColor.RESET + " ------------" + ChatColor.GRAY +
                        "\nThanks for installing Interlive!\nYou " + ChatColor.BOLD + "need to set up the configuration files " + ChatColor.RESET + ChatColor.GRAY + "in order to use the plugin.\nYou can take a look at the quick start guide ");
                    
                    TextComponent link = new TextComponent(ChatColor.DARK_PURPLE + "" + ChatColor.UNDERLINE + "here");
                    link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://github.com/josebtan/Interlive/blob/streamer-mode/docs/Installation.md"));
                    link.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open in browser").create()));

                    welcomeMsg.addExtra(link);
                    welcomeMsg.addExtra(".\n  -------------------------------------------------\n");
                    player.getPlayer().spigot().sendMessage(welcomeMsg);
                }
                if (!VersionCheck.runningLatest) {
                    TextComponent updPrompt = new TextComponent(ChatColor.YELLOW + "Interlive v" + VersionCheck.latestVersion + " has been released!\n" + ChatColor.YELLOW + "Click ");
                    
                    TextComponent updBtn = new TextComponent(ChatColor.YELLOW + "" + ChatColor.UNDERLINE + "here");
                    updBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open in browser").create())); 
                    updBtn.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, VersionCheck.download_url));

                    updPrompt.addExtra(updBtn);
                    updPrompt.addExtra("" + ChatColor.RESET + ChatColor.YELLOW + " to download the latest version.\n");
    
                    player.getPlayer().spigot().sendMessage(updPrompt);
                }
            }
        }, this);
    }

    @Override
    public void onDisable() {
        ModeManager.shutdown(); // Stops every mode and removes their boss bars
        MobLifetimeManager.shutdown(); // Saves the lifetime of the spawned mobs
        if (twitch != null) twitch.stop(Bukkit.getConsoleSender());
        if (tiktok != null) tiktok.stop(Bukkit.getConsoleSender());
        FollowerLog.stop();

        try {
            twitch.stopThread.join();
            tiktok.stopThread.join();
        } catch (InterruptedException ex) {
        }
        
        // Erase variables
        config = null;
        plugin = null;
        twitch = null;
        tiktok = null;

        HandlerList.unregisterAll(this);
    }

    public void reload(CommandSender p) {
        if (!isReloading.compareAndSet(false, true)) {
            p.sendMessage(ChatColor.RED + "Interlive is already reloading!");
            return;
        }

        if (!p.equals(Bukkit.getConsoleSender())) p.sendMessage(ChatPointsTTV.msgPrefix + "Reloading Interlive...");
        ChatPointsTTV.log.info("Reloading Interlive...");

        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            onDisable();
            try {
                Bukkit.getScheduler().callSyncMethod(this, () -> { // Need to run on main thread, due to Bukkit API usage
                    onEnable();
                    return null;
                }).get();
            } catch (InterruptedException e) {
            } catch (ExecutionException e) {
                p.sendMessage(ChatColor.RED + "There was an error reloading Interlive. Please check the server console.");
                e.printStackTrace();
            }
            
            isReloading.set(false);
        });
    }

}
