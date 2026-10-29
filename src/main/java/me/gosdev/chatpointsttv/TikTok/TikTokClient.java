package me.gosdev.chatpointsttv.TikTok;

import java.io.File;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import static java.time.temporal.ChronoUnit.SECONDS;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import io.github.jwdeveloper.tiktok.TikTokLive;
import io.github.jwdeveloper.tiktok.data.models.gifts.GiftComboStateType;
import io.github.jwdeveloper.tiktok.data.settings.HttpClientSettings;
import io.github.jwdeveloper.tiktok.data.settings.LiveClientSettings;
import io.github.jwdeveloper.tiktok.exceptions.TikTokLiveOfflineHostException;
import io.github.jwdeveloper.tiktok.exceptions.TikTokLiveRequestException;
import io.github.jwdeveloper.tiktok.exceptions.TikTokLiveUnknownHostException;
import io.github.jwdeveloper.tiktok.exceptions.TikTokSignServerException;
import io.github.jwdeveloper.tiktok.live.LiveClient;
import io.github.jwdeveloper.tiktok.live.builder.LiveClientBuilder;
import me.gosdev.chatpointsttv.AlertMode;
import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Events.CPTTV_EventHandler;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import me.gosdev.chatpointsttv.Utils.StreamerUtils;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ComponentBuilder;

public class TikTokClient {
    public AtomicBoolean reloading = new AtomicBoolean(true);
    public List<String> listenedProfiles;
    public Thread stopThread;

    private volatile Boolean started = false;
    private volatile Boolean accountConnected = false;
    
    private final ChatPointsTTV plugin = ChatPointsTTV.getPlugin();
    private final Integer maxRetries = 3;
    private final ExecutorService tiktokExecutor = Executors.newSingleThreadExecutor();
    private final ConcurrentHashMap<String, LiveClient> clients = new ConcurrentHashMap<>();

    private TikTokEvents eventHandler;
    private volatile FileConfiguration tiktokConfig;
    private List<String> chatBlacklist;

    public Boolean shouldMobsGlow;
    public Boolean nameSpawnedMobs;
    public AlertMode alertMode;

    public HashMap<String, LiveClient> getClients() {
        return new HashMap<>(clients);
    }
    public Boolean isAccountConnected() {
        return accountConnected;
    }
    public Boolean isStarted() {
        return started;
    }
    public Boolean isReloading() {
        return reloading.get();
    }
    public FileConfiguration getConfig() {
        return tiktokConfig;
    }
    public TikTokEvents getEventHandler() {
        return eventHandler;
    }

    /** Reads tiktok.yml from the active profile. */
    private void loadConfig() {
        tiktokConfig = ProfileManager.load("tiktok.yml");
        chatBlacklist = tiktokConfig.getStringList("CHAT_BLACKLIST");

        // Configuration overrides
        shouldMobsGlow = tiktokConfig.getBoolean("MOB_GLOW", ChatPointsTTV.shouldMobsGlow);
        nameSpawnedMobs = tiktokConfig.getBoolean("DISPLAY_NAME_ON_MOB", ChatPointsTTV.nameSpawnedMobs);
        alertMode = AlertMode.valueOf(tiktokConfig.getString("INGAME_ALERTS", ChatPointsTTV.alertMode.toString()).toUpperCase());
    }

    /** Applies the (newly selected) profile without disconnecting from any LIVE. */
    public void reloadProfile() {
        CPTTV_EventHandler.clearActions(Platforms.TIKTOK); // Make sure actions will be parsed again
        loadConfig();
    }

    /** EulerStream API key from the active profile, or from the default profile if the active one has none. */
    private String getApiKey() {
        if (tiktokConfig.isString("EULERSTREAM_API_KEY")) return tiktokConfig.getString("EULERSTREAM_API_KEY");
        FileConfiguration defaultConfig = ProfileManager.loadDefault("tiktok.yml");
        return defaultConfig.isString("EULERSTREAM_API_KEY") ? defaultConfig.getString("EULERSTREAM_API_KEY") : null;
    }

    public TikTokClient(CommandSender p) {
        Bukkit.getScheduler().runTaskAsynchronously(ChatPointsTTV.getPlugin(), () -> {
            reloading.set(true);
            clearClients();
            chatBlacklist = new ArrayList<>();
            listenedProfiles = new ArrayList<>();

            CPTTV_EventHandler.clearActions(Platforms.TIKTOK); // Make sure actions will be parsed again

            loadConfig();
            eventHandler = new TikTokEvents();


            started = true;
            reloading.set(false);

            for (String username : ChatPointsTTV.getAccountsManager().getAccounts(Platforms.TIKTOK)) {
                if (username.isBlank()) continue;
                link(p, username, false);
            }

            p.sendMessage(ChatPointsTTV.msgPrefix + "TikTok Module has started successfully!");
        });
    }


    public void link(CommandSender p, String handle, Boolean save) {
        link(p, handle, save, null);
    }

    public void link(CommandSender p, String handle, Boolean save, String playerName) {
        if (!started) return;
        if (reloading.get()) {
            p.sendMessage(ChatColor.RED + "Please wait until the TikTok Module has finished starting.");
            return;
        }
        tiktokExecutor.submit(() -> {
            // Sanitise username
            String username = (handle.startsWith("@") ? handle.substring(1) : handle).toLowerCase();

            if (clients.containsKey(username)) {
                if (save) StreamerUtils.registerStreamer(p, Platforms.TIKTOK, username, playerName); // Lets you change the streamer's player
                p.sendMessage(ChatPointsTTV.msgPrefix + "You cannot link the same LIVE twice!");
                return;
            }

            p.sendMessage(ChatPointsTTV.msgPrefix + "Linking to @" + username + "'s LIVE");

            LiveClientBuilder builder = TikTokLive.newClient(username);
            if (CPTTV_EventHandler.getActions(tiktokConfig, TikTokEventType.LIKE) != null) {
                builder.onLike((liveClient, event) -> {
                    eventHandler.onLike(event, clients.get(username).getRoomInfo().getHostName());
                });
            }
            if (CPTTV_EventHandler.getActions(tiktokConfig, TikTokEventType.GIFT) != null) {
                builder.onGiftCombo((liveClient, event) -> {
                    if (event.getComboState().equals(GiftComboStateType.Finished)) eventHandler.onGift(event, clients.get(username).getRoomInfo().getHostName()); // Only handle Finished Combos
                });
            }
            if (CPTTV_EventHandler.getActions(tiktokConfig, TikTokEventType.FOLLOW) != null) {
                builder.onFollow((liveClient, event) -> {
                    eventHandler.onFollow(event, clients.get(username).getRoomInfo().getHostName());
                });
            }
            if (CPTTV_EventHandler.getActions(tiktokConfig, TikTokEventType.SHARE) != null) {
                builder.onShare((liveClient, event) -> {
                    eventHandler.onShare(event, clients.get(username).getRoomInfo().getHostName());
                });
            }
            if (plugin.config.getBoolean("SHOW_CHAT")) {
                builder.onComment((liveClient, event) -> {
                    if (!chatBlacklist.contains(event.getUser().getName())) {
                        BaseComponent[] components = new BaseComponent[] {
                            new ComponentBuilder(ChatColor.DARK_PURPLE + event.getUser().getProfileName() + ": ").create()[0],
                            new ComponentBuilder(event.getText()).create()[0]
                        };
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            // Stream chat is only shown to the streamer it belongs to
                            Player streamer = StreamerUtils.getPlayer(Platforms.TIKTOK, username);
                            if (streamer != null) streamer.spigot().sendMessage(components);
                        });
                    }
                });
            }

            builder.configure((LiveClientSettings settings) -> {
                HttpClientSettings httpSettings = settings.getHttpSettings();
                httpSettings.setTimeout(Duration.of(30L, SECONDS));

                String apiKey = getApiKey();
                if (apiKey != null) {
                    settings.setApiKey(apiKey);
                }
                settings.setHttpSettings(httpSettings);
            });

            for (int i = 1; i <= maxRetries; i++) {
                try {
                    LiveClient c = builder.buildAndConnect();
                    if (!started || clients.containsKey(username)) {
                        c.disconnect();
                        return;
                    }

                    clients.put(username, c);
                    listenedProfiles.add(username);
                    accountConnected = true;

                    if (save) {
                        ChatPointsTTV.getAccountsManager().saveAccount(Platforms.TIKTOK, username, Optional.empty());
                        StreamerUtils.registerStreamer(p, Platforms.TIKTOK, username, playerName); // The player linking the account is the streamer
                    }

                    p.sendMessage(ChatPointsTTV.msgPrefix + "Linked succesfully to @" + c.getRoomInfo().getHostName() + "'s LIVE!");
                    break;

                } catch (Exception ex) {
                    if (ex instanceof  TikTokLiveOfflineHostException) {
                        p.sendMessage(ChatColor.RED + "Cannot connect to @" + username + " because they are currently offline!");
                        return;
                    } else if (ex instanceof TikTokLiveUnknownHostException) {
                        p.sendMessage(ChatColor.RED + "Couldn't find TikTok user: @" + username);
                        return;
                    }
                    if (i == maxRetries) {
                        if (ex instanceof TikTokSignServerException) {
                            p.sendMessage(ChatColor.RED + "There was an error while connecting to @" + username + "'s LIVE." + (getApiKey() != null ? " Please check your API key." : " Please try again."));
                        } else if (ex instanceof TikTokLiveRequestException && ex.getCause() instanceof HttpTimeoutException) {
                            p.sendMessage(ChatColor.RED + "Connection timed out while connecting to @" + username + "'s LIVE. Please try again.");
                        } else {
                            p.sendMessage(ChatColor.RED + "There was an error while connecting to @" + username + "'s LIVE. Check the server console for details.");
                            ex.printStackTrace();
                            return;
                        }
                    } else {
                        ChatPointsTTV.log.warning("There was an error while connecting to @" + username + "'s LIVE. Retrying in a few seconds...");
                        try {
                            Thread.sleep(3000);
                        } catch (InterruptedException e) {}
                    }  
                }
            }
        });
    }

    public void stop(CommandSender p) {
        if (!started || tiktokExecutor.isShutdown()) return;
        reloading.set(true);

        stopThread = new Thread(() -> {
            tiktokExecutor.shutdown();
            try {
                if(!tiktokExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                    tiktokExecutor.shutdownNow();
                    ChatPointsTTV.log.warning("TikTok Module is taking too long to stop. Forcing shutdown...");
                }
            } catch (InterruptedException e) {
                tiktokExecutor.shutdownNow();
            }

            clearClients();

            chatBlacklist = new ArrayList<>();
            tiktokConfig = null;
            
            started = false;
            accountConnected = false;

            reloading.set(false);
            p.sendMessage(ChatPointsTTV.msgPrefix + "TikTok Module has been successfully stopped!");
        });

        stopThread.start();
    }

    public void unlink(String username, Boolean save) {
        for (String clientHost : clients.keySet()) {
            if (clientHost.equalsIgnoreCase(username)) {
                clients.get(username).disconnect();
                clients.remove(clientHost);

                if (save) {
                    ChatPointsTTV.getAccountsManager().saveAccount(Platforms.TIKTOK, clientHost, Optional.empty());
                }
                break;
            }
        }
    }

    private void clearClients() {
        for (String c : clients.keySet()) {
            clients.get(c).disconnect();
            clients.remove(c);
        }
    }
}
