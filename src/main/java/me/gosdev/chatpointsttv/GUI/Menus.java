package me.gosdev.chatpointsttv.GUI;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Events.CPTTV_EventHandler;
import me.gosdev.chatpointsttv.Events.Event;
import me.gosdev.chatpointsttv.Events.EventType;
import me.gosdev.chatpointsttv.Modes.DiamondSearchMode;
import me.gosdev.chatpointsttv.Modes.Mode;
import me.gosdev.chatpointsttv.Modes.ModeManager;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.TikTok.TikTokEventType;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import me.gosdev.chatpointsttv.Utils.StreamerUtils;
import net.md_5.bungee.api.ChatColor;

/**
 * In-game menus, all opened with /il menu.
 *
 * Admin menu (interlive.manage): the streamers (with the individual menu of each one), the event configurations
 * (create, rename, delete, choose the default one), a place reserved for the modes, and restarting the plugin.
 * Streamer menu (interlive.streamer): the individual menu of a streamer for their own account only: live status,
 * events (their configuration, on/off and tests), the modes (future) and restarting their connection.
 */
public class Menus implements Listener {
    private enum MenuType { MAIN, STREAMERS, EVENTS_ADMIN, PROFILE_ACTIONS, CONFIRM_DELETE, ADMIN_MODES, PANEL, EVENTS, WORLDS, MODES, MODE_MENU, PROFILE_CHOICE, TEST_STREAMERS, TEST_EVENTS }

    private static class MenuHolder implements InventoryHolder {
        private final MenuType type;
        /** The streamer (player name) this menu controls, or null for the admin-only menus. */
        private final String subject;
        private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
        private Inventory inventory;

        private MenuHolder(MenuType type, String subject) {
            this.type = type;
            this.subject = subject;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static class Target {
        private final Platforms platform;
        private final String channel;
        private final String player;

        private Target(Platforms platform, String channel, String player) {
            this.platform = platform;
            this.channel = channel;
            this.player = player;
        }
    }

    private static final Map<UUID, MenuHolder> openMenus = new ConcurrentHashMap<>();
    private static final Map<UUID, Consumer<String>> prompts = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------------------------------
    //  Helpers
    // ------------------------------------------------------------------------------------------

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore.length > 0) meta.setLore(Arrays.asList(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static MenuHolder create(MenuType type, int size, String title, String subject) {
        MenuHolder holder = new MenuHolder(type, subject);
        holder.inventory = Bukkit.createInventory(holder, size, title.length() > 32 ? title.substring(0, 32) : title);
        return holder;
    }

    private static void set(MenuHolder holder, int slot, ItemStack item, Consumer<ClickType> action) {
        holder.inventory.setItem(slot, item);
        if (action != null) holder.actions.put(slot, action);
    }

    private static void open(Player player, MenuHolder holder) {
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < holder.inventory.getSize(); i++) {
            if (holder.inventory.getItem(i) == null) holder.inventory.setItem(i, filler);
        }
        player.openInventory(holder.inventory);
        openMenus.put(player.getUniqueId(), holder);
    }

    private static boolean isAdmin(Player player) {
        return player.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id);
    }

    /** Rebuilds a menu a moment later, if the player still has that kind of menu open (used after changes that finish asynchronously). */
    private static void refreshLater(Player player, MenuType type, long ticks, Runnable rebuild) {
        Bukkit.getScheduler().runTaskLater(ChatPointsTTV.getPlugin(), () -> {
            MenuHolder holder = openMenus.get(player.getUniqueId());
            if (player.isOnline() && holder != null && holder.type == type) rebuild.run();
        }, ticks);
    }

    private static String onOff(boolean state) {
        return state ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
    }

    private static String liveLabel(boolean live) {
        return live ? ChatColor.GREEN + "ONLINE" : ChatColor.RED + "OFFLINE";
    }

    private static String prettyType(EventType type) {
        String name = type.toString().toLowerCase().replace('_', ' ');
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }

    private static Material iconFor(EventType type) {
        switch (type.toString()) {
            case "FOLLOW": return Material.EMERALD;
            case "SHARE": return Material.ENDER_PEARL;
            case "LIKE": return Material.REDSTONE;
            case "GIFT": return Material.CHEST;
            case "CHANNEL_POINTS": return Material.GOLD_NUGGET;
            case "CHEER": return Material.DIAMOND;
            case "SUB": return Material.NETHER_STAR;
            case "RAID": return Material.TNT;
            default: return Material.PAPER;
        }
    }

    private static String playerLabel(Target t) {
        boolean online = StreamerUtils.getPlayer(t.platform, t.channel) != null;
        return ChatColor.WHITE + t.player + (online ? ChatColor.GREEN + " (online)" : ChatColor.RED + " (offline)");
    }

    /** Every linked channel (TikTok accounts and connected Twitch channels), optionally only those of one streamer. */
    private static List<Target> getTargets(String subject) {
        List<Target> targets = new ArrayList<>();
        for (ProfileManager.LinkedChannel linked : ProfileManager.getLinkedChannels()) {
            if (subject != null && !linked.player.equalsIgnoreCase(subject)) continue;
            targets.add(new Target(linked.platform, linked.channel, linked.player));
        }
        return targets;
    }

    private static boolean isAnyLive(List<ProfileManager.LinkedChannel> channels) {
        for (ProfileManager.LinkedChannel channel : channels) {
            if (ProfileManager.isLive(channel.platform, channel.channel)) return true;
        }
        return false;
    }

    private static List<ProfileManager.LinkedChannel> channelsOf(String subject) {
        List<ProfileManager.LinkedChannel> channels = ProfileManager.getStreamers().get(subject.toLowerCase());
        return channels != null ? channels : new ArrayList<>();
    }

    private static void channelLines(List<String> lore, List<ProfileManager.LinkedChannel> channels) {
        if (channels.isEmpty()) lore.add(ChatColor.DARK_GRAY + "(no linked channels)");
        for (ProfileManager.LinkedChannel channel : channels) {
            boolean live = ProfileManager.isLive(channel.platform, channel.channel);
            lore.add(ChatColor.GRAY + channel.platform.getName() + ": " + ChatColor.WHITE + channel.channel + ChatColor.GRAY + " - " + (live ? ChatColor.GREEN + "live" : ChatColor.RED + "offline"));
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Entry point
    // ------------------------------------------------------------------------------------------

    /** Opens the menu that fits the player: the admin menu for admins, their own streamer menu for streamers. */
    public static void openMenu(Player p) {
        if (isAdmin(p)) openMain(p);
        else openStreamerMenu(p);
    }

    /** Opens the streamer menu of a player for their own account. */
    public static void openStreamerMenu(Player p) {
        for (List<ProfileManager.LinkedChannel> channels : ProfileManager.getStreamers().values()) {
            if (channels.get(0).player.equalsIgnoreCase(p.getName())) {
                openStreamerPanel(p, channels.get(0).player);
                return;
            }
        }
        p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + "You aren't linked as a streamer. Ask an admin to link your channel to you with /il tiktok link <channel> " + p.getName() + " (or /il twitch link while you're in the game).");
    }

    // ------------------------------------------------------------------------------------------
    //  Admin menu
    // ------------------------------------------------------------------------------------------

    public static void openMain(Player p) {
        MenuHolder h = create(MenuType.MAIN, 27, "Interlive Admin", null);

        int registered = 0;
        int live = 0;
        for (List<ProfileManager.LinkedChannel> channels : ProfileManager.getStreamers().values()) {
            registered++;
            if (isAnyLive(channels)) live++;
        }
        set(h, 10, item(Material.PLAYER_HEAD, ChatColor.AQUA + "Streamers",
            ChatColor.GRAY + "Registered: " + ChatColor.WHITE + registered,
            ChatColor.GRAY + "Live now: " + ChatColor.WHITE + live,
            "",
            ChatColor.YELLOW + "Click to open"),
            t -> openStreamerList(p));

        set(h, 12, item(Material.BOOKSHELF, ChatColor.GOLD + "Events",
            ChatColor.GRAY + "Default configuration: " + ChatColor.WHITE + ProfileManager.getDefaultProfile(),
            ChatColor.GRAY + "Configurations: " + ChatColor.WHITE + ProfileManager.list().size(),
            ChatColor.GRAY + "Events (everyone): " + onOff(ProfileManager.eventsEnabled),
            "",
            ChatColor.YELLOW + "Click to manage the configurations"),
            t -> openAdminEvents(p));

        int runningModes = 0;
        for (Mode mode : ModeManager.getModes()) runningModes += mode.getActiveStreamers().size();
        set(h, 14, item(Material.COMPARATOR, ChatColor.LIGHT_PURPLE + "Modes",
            ChatColor.GRAY + "Interactive activities for the streamers.",
            ChatColor.GRAY + "Running now: " + ChatColor.WHITE + runningModes,
            "",
            ChatColor.YELLOW + "Click to open"),
            t -> openAdminModes(p));

        set(h, 16, item(Material.REPEATER, ChatColor.GREEN + "Restart",
            ChatColor.GRAY + "Restarts the whole plugin: every",
            ChatColor.GRAY + "module and every configuration file.",
            "",
            ChatColor.YELLOW + "Click to restart"),
            t -> {
                p.closeInventory();
                ChatPointsTTV.getPlugin().reload(p);
            });

        set(h, 22, item(Material.BARRIER, ChatColor.RED + "Close"), t -> p.closeInventory());

        open(p, h);
    }

    /** Admin: every registered streamer with their channels and status. Click one to open their individual menu. */
    public static void openStreamerList(Player p) {
        MenuHolder h = create(MenuType.STREAMERS, 54, "Streamers", null);
        int slot = 0;

        for (List<ProfileManager.LinkedChannel> channels : ProfileManager.getStreamers().values()) {
            if (slot >= 45) break;
            String player = channels.get(0).player;
            boolean live = isAnyLive(channels);

            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Live status: " + liveLabel(live));
            channelLines(lore, channels);
            lore.add(ChatColor.GRAY + "Player: " + (Bukkit.getPlayerExact(player) != null ? ChatColor.GREEN + "online" : ChatColor.RED + "offline"));
            lore.add(ChatColor.GRAY + "Events: " + onOff(ProfileManager.areEventsEnabledFor(player)) + ChatColor.GRAY + "  Configuration: " + ChatColor.WHITE + ProfileManager.getProfileOfPlayer(player));
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to open their menu");

            set(h, slot, item(Material.PLAYER_HEAD, (live ? ChatColor.GREEN : ChatColor.WHITE) + player, lore.toArray(new String[0])), t -> openStreamerPanel(p, player));
            slot++;
        }

        if (slot == 0) {
            set(h, 22, item(Material.BARRIER, ChatColor.RED + "No registered streamers",
                ChatColor.GRAY + "Link one with " + ChatColor.WHITE + "/il tiktok link <channel> [player]",
                ChatColor.GRAY + "or " + ChatColor.WHITE + "/il twitch link"), null);
        }

        TikTokClient tiktok = ChatPointsTTV.getTikTok();
        boolean tiktokOn = tiktok != null && tiktok.isStarted();
        set(h, 46, item(tiktokOn ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ChatColor.WHITE + "TikTok module: " + onOff(tiktokOn),
            ChatColor.GRAY + "Starts or stops the TikTok module.",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ChatPointsTTV.toggleTikTok(p);
                refreshLater(p, MenuType.STREAMERS, 60L, () -> openStreamerList(p));
            });

        TwitchClient twitch = ChatPointsTTV.getTwitch();
        boolean twitchOn = twitch != null && twitch.isStarted();
        set(h, 47, item(twitchOn ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ChatColor.WHITE + "Twitch module: " + onOff(twitchOn),
            ChatColor.GRAY + "Starts or stops the Twitch module.",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ChatPointsTTV.toggleTwitch(p);
                refreshLater(p, MenuType.STREAMERS, 60L, () -> openStreamerList(p));
            });

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openMain(p));
        open(p, h);
    }

    // ------------------------------------------------------------------------------------------
    //  Admin: event configurations (profiles)
    // ------------------------------------------------------------------------------------------

    /** Admin: the list of event configurations, to manage them and to create new ones. */
    public static void openAdminEvents(Player p) {
        MenuHolder h = create(MenuType.EVENTS_ADMIN, 54, "Event configurations", null);
        String defaultProfile = ProfileManager.getDefaultProfile();
        List<String> profiles = ProfileManager.list();

        for (int i = 0; i < profiles.size() && i < 45; i++) {
            String name = profiles.get(i);
            boolean isDefault = name.equals(defaultProfile);

            int users = 0;
            for (List<ProfileManager.LinkedChannel> channels : ProfileManager.getStreamers().values()) {
                if (name.equalsIgnoreCase(ProfileManager.getProfileOfPlayer(channels.get(0).player))) users++;
            }

            set(h, i, item(isDefault ? Material.LIME_CONCRETE : Material.WHITE_CONCRETE,
                (isDefault ? ChatColor.GREEN : ChatColor.WHITE) + name + (isDefault ? " (default)" : ""),
                ChatColor.GRAY + "tiktok.yml: " + (ProfileManager.getFile(name, "tiktok.yml").exists() ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"),
                ChatColor.GRAY + "twitch.yml: " + (ProfileManager.getFile(name, "twitch.yml").exists() ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"),
                ChatColor.GRAY + "Used by: " + ChatColor.WHITE + users + " streamer(s)",
                "",
                ChatColor.YELLOW + "Click to manage it"),
                t -> openProfileActions(p, name));
        }

        boolean eventsOn = ProfileManager.eventsEnabled;
        set(h, 45, item(eventsOn ? Material.LIME_DYE : Material.GRAY_DYE, ChatColor.WHITE + "Events (everyone): " + onOff(eventsOn),
            ChatColor.GRAY + "When OFF, every event of every streamer",
            ChatColor.GRAY + "is ignored (accounts stay connected).",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ProfileManager.setEventsEnabled(!eventsOn);
                openAdminEvents(p);
            });

        set(h, 47, item(Material.EMERALD, ChatColor.GREEN + "Create a new configuration",
            ChatColor.GRAY + "Makes a copy of the default one.",
            ChatColor.GRAY + "You'll be asked for its name in the chat.",
            "",
            ChatColor.YELLOW + "Click to create"),
            t -> prompt(p, "Type the name of the new event configuration.", name -> {
                createProfile(p, name);
                openAdminEvents(p);
            }, () -> openAdminEvents(p)));

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openMain(p));
        open(p, h);
    }

    /** Admin: what to do with one event configuration. */
    public static void openProfileActions(Player p, String name) {
        MenuHolder h = create(MenuType.PROFILE_ACTIONS, 27, "Configuration: " + name, null);
        boolean isDefaultFile = name.equals(ProfileManager.DEFAULT);

        set(h, 10, item(Material.COMPASS, ChatColor.AQUA + "Use as default",
            ChatColor.GRAY + "Used by the streamers that haven't",
            ChatColor.GRAY + "chosen their own configuration.",
            "",
            name.equals(ProfileManager.getDefaultProfile()) ? ChatColor.GREEN + "It is the default one" : ChatColor.YELLOW + "Click to use it"),
            name.equals(ProfileManager.getDefaultProfile()) ? null : t -> {
                ProfileManager.setDefaultProfile(p, name, false);
                openProfileActions(p, name);
                refreshLater(p, MenuType.PROFILE_ACTIONS, 60L, () -> openProfileActions(p, name));
            });

        set(h, 11, item(Material.NETHER_STAR, ChatColor.AQUA + "Use for everyone",
            ChatColor.GRAY + "Every streamer uses it, resetting",
            ChatColor.GRAY + "their individual choices.",
            "",
            ChatColor.YELLOW + "Click to use it"),
            t -> {
                ProfileManager.setDefaultProfile(p, name, true);
                openProfileActions(p, name);
                refreshLater(p, MenuType.PROFILE_ACTIONS, 60L, () -> openProfileActions(p, name));
            });

        if (isDefaultFile) {
            set(h, 14, item(Material.GRAY_DYE, ChatColor.GRAY + "Rename", ChatColor.DARK_GRAY + "The default one can't be renamed."), null);
            set(h, 16, item(Material.GRAY_DYE, ChatColor.GRAY + "Delete", ChatColor.DARK_GRAY + "The default one can't be deleted."), null);
        } else {
            set(h, 14, item(Material.NAME_TAG, ChatColor.GOLD + "Rename",
                ChatColor.GRAY + "You'll be asked for the new name in the chat.",
                "",
                ChatColor.YELLOW + "Click to rename"),
                t -> prompt(p, "Type the new name for " + name + ".", newName -> {
                    ProfileManager.rename(p, name, newName);
                    openAdminEvents(p);
                    refreshLater(p, MenuType.EVENTS_ADMIN, 60L, () -> openAdminEvents(p));
                }, () -> openProfileActions(p, name)));

            set(h, 16, item(Material.LAVA_BUCKET, ChatColor.RED + "Delete",
                ChatColor.GRAY + "Removes the configuration and its files.",
                "",
                ChatColor.YELLOW + "Click to delete"),
                t -> openConfirmDelete(p, name));
        }

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openAdminEvents(p));
        open(p, h);
    }

    private static void openConfirmDelete(Player p, String name) {
        MenuHolder h = create(MenuType.CONFIRM_DELETE, 27, "Delete " + name + "?", null);

        set(h, 11, item(Material.LIME_CONCRETE, ChatColor.GREEN + "Yes, delete " + name,
            ChatColor.GRAY + "This can't be undone.",
            ChatColor.GRAY + "The streamers using it will follow",
            ChatColor.GRAY + "the default configuration."),
            t -> {
                ProfileManager.delete(p, name);
                openAdminEvents(p);
                refreshLater(p, MenuType.EVENTS_ADMIN, 60L, () -> openAdminEvents(p));
            });

        set(h, 15, item(Material.RED_CONCRETE, ChatColor.RED + "No, keep it"), t -> openProfileActions(p, name));
        open(p, h);
    }

    private static void createProfile(Player p, String name) {
        if (!ProfileManager.isValidName(name) || ProfileManager.isReservedName(name)) {
            p.sendMessage(ChatColor.RED + "Invalid name. Use 1-32 letters, numbers, - or _ (some words are reserved, like \"default\").");
            return;
        }
        if (ProfileManager.exists(name)) {
            p.sendMessage(ChatColor.RED + "A configuration called \"" + name + "\" already exists.");
            return;
        }
        try {
            ProfileManager.create(name);
            p.sendMessage(ChatPointsTTV.msgPrefix + "Configuration " + ChatColor.GREEN + name + ChatColor.WHITE + " created as a copy of the default one. Edit its files in plugins/Interlive/" + ProfileManager.FOLDER + "/" + name + "/.");
        } catch (IOException e) {
            p.sendMessage(ChatColor.RED + "Couldn't create the configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------------------------------------
    //  Chat prompts (to type names)
    // ------------------------------------------------------------------------------------------

    /** Closes the menu and uses the player's next chat message as the answer. "cancel" (or 60 seconds) goes back with onCancel. */
    private static void prompt(Player p, String message, Consumer<String> onAnswer, Runnable onCancel) {
        p.closeInventory();
        p.sendMessage(ChatPointsTTV.msgPrefix + message + ChatColor.GRAY + " Type " + ChatColor.RED + "cancel" + ChatColor.GRAY + " to go back.");

        UUID id = p.getUniqueId();
        Consumer<String> handler = answer -> {
            if (answer.equalsIgnoreCase("cancel")) onCancel.run();
            else onAnswer.accept(answer);
        };
        prompts.put(id, handler);

        Bukkit.getScheduler().runTaskLater(ChatPointsTTV.getPlugin(), () -> {
            if (prompts.remove(id, handler) && p.isOnline()) {
                p.sendMessage(ChatPointsTTV.msgPrefix + "Timed out.");
                onCancel.run();
            }
        }, 20L * 60);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Consumer<String> handler = prompts.remove(e.getPlayer().getUniqueId());
        if (handler == null) return;

        e.setCancelled(true); // The answer isn't sent to the chat
        String answer = e.getMessage().trim();
        Bukkit.getScheduler().runTask(ChatPointsTTV.getPlugin(), () -> handler.accept(answer));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        prompts.remove(e.getPlayer().getUniqueId());
        openMenus.remove(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------------------------------
    //  Streamer menu (used by the streamers for their own account, and by admins for any streamer)
    // ------------------------------------------------------------------------------------------

    public static void openStreamerPanel(Player p, String subject) {
        MenuHolder h = create(MenuType.PANEL, 27, "Streamer: " + subject, subject);
        List<ProfileManager.LinkedChannel> channels = channelsOf(subject);
        boolean live = isAnyLive(channels);

        List<String> liveLore = new ArrayList<>();
        channelLines(liveLore, channels);
        Player online = Bukkit.getPlayerExact(subject);
        liveLore.add("");
        liveLore.add(ChatColor.GRAY + "Player: " + (online != null ? ChatColor.GREEN + "online" : ChatColor.RED + "offline"));
        if (online != null) {
            boolean enabled = StreamerUtils.isWorldEnabled(subject, online.getWorld());
            liveLore.add(ChatColor.GRAY + "World: " + ChatColor.WHITE + online.getWorld().getName() + (enabled ? ChatColor.GREEN + " (events work)" : ChatColor.RED + " (events ignored)"));
        }
        liveLore.add("");
        liveLore.add(ChatColor.YELLOW + "Click to refresh");
        set(h, 10, item(live ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ChatColor.WHITE + "Live status: " + liveLabel(live), liveLore.toArray(new String[0])),
            t -> openStreamerPanel(p, subject));

        boolean eventsOn = ProfileManager.areEventsEnabledFor(subject);
        List<String> eventsLore = new ArrayList<>();
        eventsLore.add(ChatColor.GRAY + "Configuration: " + ChatColor.WHITE + ProfileManager.getProfileOfPlayer(subject) + ChatColor.GRAY + (ProfileManager.hasOwnProfile(subject) ? " (own)" : " (default)"));
        if (!ProfileManager.eventsEnabled) eventsLore.add(ChatColor.RED + "Events are switched off for everyone.");
        eventsLore.add("");
        eventsLore.add(ChatColor.YELLOW + "Click to manage");
        set(h, 12, item(Material.BOOKSHELF, ChatColor.WHITE + "Events: " + onOff(eventsOn), eventsLore.toArray(new String[0])),
            t -> openStreamerEvents(p, subject));

        Mode activeMode = online != null ? ModeManager.getActiveMode(online) : null;
        set(h, 14, item(Material.COMPARATOR, ChatColor.WHITE + "Modes",
            ChatColor.GRAY + "Active mode: " + (activeMode != null ? ChatColor.AQUA + activeMode.getName() : ChatColor.DARK_GRAY + "-"),
            "",
            ChatColor.YELLOW + "Click to open"),
            t -> openModes(p, subject));

        set(h, 16, item(Material.REPEATER, ChatColor.GREEN + "Restart connection",
            ChatColor.GRAY + "Reconnects the TikTok LIVE of this",
            ChatColor.GRAY + "streamer. With a Twitch channel, the",
            ChatColor.GRAY + "Twitch module restarts too (a few",
            ChatColor.GRAY + "seconds for every Twitch streamer).",
            "",
            ChatColor.YELLOW + "Click to restart"),
            t -> {
                p.closeInventory();
                ChatPointsTTV.restartStreamer(p, subject);
            });

        if (isAdmin(p)) set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerList(p));
        else set(h, 22, item(Material.BARRIER, ChatColor.RED + "Close"), t -> p.closeInventory());

        open(p, h);
    }

    /** Events of a streamer: their configuration, switching them on/off, the worlds where they work, and testing them. */
    public static void openStreamerEvents(Player p, String subject) {
        MenuHolder h = create(MenuType.EVENTS, 27, "Events: " + subject, subject);

        set(h, 10, item(Material.BOOKSHELF, ChatColor.GOLD + "Event configurations",
            ChatColor.GRAY + "In use: " + ChatColor.WHITE + ProfileManager.getProfileOfPlayer(subject) + ChatColor.GRAY + (ProfileManager.hasOwnProfile(subject) ? " (own)" : " (default)"),
            "",
            ChatColor.YELLOW + "Click to choose another one"),
            t -> openProfileChoice(p, subject));

        boolean eventsOn = ProfileManager.areEventsEnabledFor(subject);
        List<String> toggleLore = new ArrayList<>();
        toggleLore.add(ChatColor.GRAY + "When OFF, the events of this streamer");
        toggleLore.add(ChatColor.GRAY + "are ignored (chat and connection stay up).");
        if (!ProfileManager.eventsEnabled) toggleLore.add(ChatColor.RED + "Events are switched off for everyone.");
        toggleLore.add("");
        toggleLore.add(ChatColor.YELLOW + "Click to switch");
        set(h, 12, item(eventsOn ? Material.LIME_DYE : Material.GRAY_DYE, ChatColor.WHITE + "Events: " + onOff(eventsOn), toggleLore.toArray(new String[0])),
            t -> {
                ProfileManager.setEventsEnabledFor(subject, !eventsOn);
                openStreamerEvents(p, subject);
            });

        set(h, 14, item(Material.GRASS_BLOCK, ChatColor.GREEN + "Worlds",
            ChatColor.GRAY + "Where the events work: " + ChatColor.WHITE + String.join(", ", StreamerUtils.getEnabledWorlds(subject)),
            ChatColor.GRAY + (ProfileManager.getStreamerWorlds(subject) != null ? "(chosen by this streamer)" : "(default list)"),
            "",
            ChatColor.YELLOW + "Click to choose the worlds"),
            t -> openStreamerWorlds(p, subject));

        set(h, 16, item(Material.TNT, ChatColor.AQUA + "Test events",
            ChatColor.GRAY + "Triggers the events of the configuration",
            ChatColor.GRAY + "in use as if they were real.",
            "",
            ChatColor.YELLOW + "Click to open"),
            t -> openTestStreamers(p, subject));

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerPanel(p, subject));
        open(p, h);
    }

    /** The worlds where the events of a streamer work. Each streamer has their own list; without one, the default (ENABLED_WORLDS) is used. */
    public static void openStreamerWorlds(Player p, String subject) {
        MenuHolder h = create(MenuType.WORLDS, 54, "Worlds: " + subject, subject);
        boolean own = ProfileManager.getStreamerWorlds(subject) != null;
        List<World> worlds = Bukkit.getWorlds();

        for (int i = 0; i < worlds.size() && i < 45; i++) {
            World world = worlds.get(i);
            boolean enabled = StreamerUtils.isWorldEnabled(subject, world);

            Material icon;
            switch (world.getEnvironment()) {
                case NETHER: icon = Material.NETHERRACK; break;
                case THE_END: icon = Material.END_STONE; break;
                default: icon = Material.GRASS_BLOCK;
            }

            set(h, i, item(icon, (enabled ? ChatColor.GREEN : ChatColor.RED) + world.getName(),
                ChatColor.GRAY + "Events " + (enabled ? ChatColor.GREEN + "work here" : ChatColor.RED + "are ignored here"),
                "",
                ChatColor.YELLOW + "Click to switch"),
                t -> {
                    toggleWorld(subject, world);
                    openStreamerWorlds(p, subject);
                });
        }

        set(h, 46, item(Material.NETHER_STAR, ChatColor.AQUA + "Every world",
            ChatColor.GRAY + "The events work in all of them.",
            "",
            ChatColor.YELLOW + "Click to use it"),
            t -> {
                ProfileManager.setStreamerWorlds(subject, new ArrayList<>(Arrays.asList("*")));
                openStreamerWorlds(p, subject);
            });

        if (own) {
            set(h, 47, item(Material.COMPASS, ChatColor.AQUA + "Follow the default worlds",
                ChatColor.GRAY + "Default: " + ChatColor.WHITE + String.join(", ", StreamerUtils.getEnabledWorlds()),
                "",
                ChatColor.YELLOW + "Click to use them"),
                t -> {
                    ProfileManager.setStreamerWorlds(subject, null);
                    openStreamerWorlds(p, subject);
                });
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerEvents(p, subject));
        open(p, h);
    }

    private static void toggleWorld(String subject, World world) {
        List<String> current = new ArrayList<>(StreamerUtils.getEnabledWorlds(subject));
        if (current.contains("*")) { // Every world: write them down so one can be removed
            current.clear();
            for (World each : Bukkit.getWorlds()) current.add(each.getName());
        }

        boolean removed = current.removeIf(name -> name.equalsIgnoreCase(world.getName()));
        if (!removed) current.add(world.getName());
        ProfileManager.setStreamerWorlds(subject, current);
    }

    // ------------------------------------------------------------------------------------------
    //  Modes (interactive activities)
    // ------------------------------------------------------------------------------------------

    /** The modes a streamer can do. */
    public static void openModes(Player p, String subject) {
        MenuHolder h = create(MenuType.MODES, 27, "Modes: " + subject, subject);
        Player target = Bukkit.getPlayerExact(subject);

        int slot = 10;
        for (Mode mode : ModeManager.getModes()) {
            if (slot > 16) break;
            boolean active = target != null && mode.isActive(target);
            set(h, slot, item(mode.getIcon(), ChatColor.AQUA + mode.getName(),
                ChatColor.GRAY + mode.getDescription(),
                "",
                ChatColor.GRAY + "Status: " + (active ? ChatColor.GREEN + "running" : ChatColor.DARK_GRAY + "stopped"),
                "",
                ChatColor.YELLOW + "Click to open"),
                t -> openMode(p, subject, mode));
            slot++;
        }

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerPanel(p, subject));
        open(p, h);
    }

    private static void openMode(Player p, String subject, Mode mode) {
        if (mode instanceof DiamondSearchMode) openDiamondSearch(p, subject, (DiamondSearchMode) mode);
        else openModes(p, subject);
    }

    public static void openDiamondSearch(Player p, String subject, DiamondSearchMode mode) {
        MenuHolder h = create(MenuType.MODE_MENU, 36, "Diamond Search: " + subject, subject);
        Player target = Bukkit.getPlayerExact(subject);
        boolean active = target != null && mode.isActive(target);
        int goal = target != null ? mode.getGoal(target) : mode.getDefaultGoal();

        List<String> status = new ArrayList<>();
        status.add(ChatColor.GRAY + "Status: " + (active ? ChatColor.GREEN + "running" : ChatColor.RED + "stopped"));
        if (active) status.add(ChatColor.GRAY + "Progress: " + ChatColor.WHITE + mode.getProgress(target) + "/" + goal);
        if (target == null) status.add(ChatColor.RED + "The streamer must be online.");
        status.add("");
        status.add(ChatColor.YELLOW + "Click to refresh");
        set(h, 4, item(Material.DIAMOND, ChatColor.AQUA + "Diamond Search", status.toArray(new String[0])), t -> openDiamondSearch(p, subject, mode));

        int[] steps = {-10, -1, 1, 10};
        int[] slots = {10, 11, 15, 16};
        for (int i = 0; i < steps.length; i++) {
            int step = steps[i];
            set(h, slots[i], item(step < 0 ? Material.RED_CONCRETE : Material.LIME_CONCRETE,
                (step < 0 ? ChatColor.RED : ChatColor.GREEN) + (step > 0 ? "+" : "") + step,
                ChatColor.GRAY + "Changes the goal."),
                t -> {
                    Player streamer = Bukkit.getPlayerExact(subject);
                    if (streamer == null) {
                        p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + subject + " must be online.");
                        return;
                    }
                    mode.setGoal(streamer, mode.getGoal(streamer) + step);
                    openDiamondSearch(p, subject, mode);
                });
        }

        set(h, 13, item(Material.DIAMOND_ORE, ChatColor.GOLD + "Goal: " + ChatColor.WHITE + goal + " diamonds",
            ChatColor.GRAY + "How many diamonds the streamer has to find.",
            "",
            ChatColor.YELLOW + "Click to type the goal in the chat"),
            t -> prompt(p, "Type the number of diamonds to find.", answer -> {
                Player streamer = Bukkit.getPlayerExact(subject);
                try {
                    int number = Integer.parseInt(answer);
                    if (streamer == null) p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + subject + " must be online.");
                    else mode.setGoal(streamer, number);
                } catch (NumberFormatException e) {
                    p.sendMessage(ChatColor.RED + "\"" + answer + "\" isn't a number.");
                }
                openDiamondSearch(p, subject, mode);
            }, () -> openDiamondSearch(p, subject, mode)));

        if (active) {
            set(h, 20, item(Material.SPONGE, ChatColor.YELLOW + "Reset progress",
                ChatColor.GRAY + "Sets the progress back to 0.",
                "",
                ChatColor.YELLOW + "Click to reset"),
                t -> {
                    mode.reset(target);
                    openDiamondSearch(p, subject, mode);
                });
        }

        if (target == null) {
            set(h, 22, item(Material.GRAY_DYE, ChatColor.GRAY + "Start", ChatColor.RED + "The streamer must be online."), null);
        } else if (active) {
            set(h, 22, item(Material.RED_CONCRETE, ChatColor.RED + "Stop",
                ChatColor.GRAY + "Ends the activity and removes the bar.",
                "",
                ChatColor.YELLOW + "Click to stop"),
                t -> {
                    mode.stop(target);
                    openDiamondSearch(p, subject, mode);
                });
        } else {
            set(h, 22, item(Material.LIME_CONCRETE, ChatColor.GREEN + "Start",
                ChatColor.GRAY + "Shows the progress bar and gives the",
                ChatColor.GRAY + "streamer instant mining.",
                "",
                ChatColor.YELLOW + "Click to start"),
                t -> {
                    mode.start(target);
                    openDiamondSearch(p, subject, mode);
                });
        }

        set(h, 31, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openModes(p, subject));
        open(p, h);
    }

    /** Admin: what is running in each mode. */
    public static void openAdminModes(Player p) {
        MenuHolder h = create(MenuType.ADMIN_MODES, 27, "Modes", null);

        int slot = 10;
        for (Mode mode : ModeManager.getModes()) {
            if (slot > 15) break;
            List<String> active = mode.getActiveStreamers();
            set(h, slot, item(mode.getIcon(), ChatColor.AQUA + mode.getName(),
                ChatColor.GRAY + mode.getDescription(),
                "",
                ChatColor.GRAY + "Running for: " + (active.isEmpty() ? ChatColor.DARK_GRAY + "nobody" : ChatColor.WHITE + String.join(", ", active)),
                "",
                ChatColor.YELLOW + "Click to stop it for everyone"),
                active.isEmpty() ? null : t -> {
                    mode.stopAll();
                    openAdminModes(p);
                });
            slot++;
        }

        set(h, 16, item(Material.BARRIER, ChatColor.RED + "Stop every mode",
            ChatColor.GRAY + "Stops all the activities of all the streamers.",
            "",
            ChatColor.YELLOW + "Click to stop"),
            t -> {
                ModeManager.stopAll();
                openAdminModes(p);
            });

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openMain(p));
        open(p, h);
    }

    /** Choose the event configuration of a streamer. Creating configurations is up to the admins. */
    public static void openProfileChoice(Player p, String player) {
        MenuHolder h = create(MenuType.PROFILE_CHOICE, 54, "Configuration: " + player, player);
        String current = ProfileManager.getProfileOfPlayer(player);
        boolean own = ProfileManager.hasOwnProfile(player);
        List<String> profiles = ProfileManager.list();

        for (int i = 0; i < profiles.size() && i < 45; i++) {
            String name = profiles.get(i);
            boolean isCurrent = name.equals(current);

            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "tiktok.yml: " + (ProfileManager.getFile(name, "tiktok.yml").exists() ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"));
            lore.add(ChatColor.GRAY + "twitch.yml: " + (ProfileManager.getFile(name, "twitch.yml").exists() ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"));
            lore.add("");
            if (isCurrent && own) {
                lore.add(ChatColor.GREEN + "Currently in use");
            } else if (isCurrent) {
                lore.add(ChatColor.GREEN + "In use (following the default configuration)");
                lore.add(ChatColor.YELLOW + "Click to keep it even if the default changes");
            } else {
                lore.add(ChatColor.YELLOW + "Click to use it");
            }

            boolean noAction = isCurrent && own;
            set(h, i, item(isCurrent ? Material.LIME_CONCRETE : Material.WHITE_CONCRETE,
                (isCurrent ? ChatColor.GREEN : ChatColor.WHITE) + name + (isCurrent ? " (in use)" : ""),
                lore.toArray(new String[0])),
                noAction ? null : t -> {
                    ProfileManager.setStreamerProfile(p, player, name);
                    openProfileChoice(p, player);
                    refreshLater(p, MenuType.PROFILE_CHOICE, 60L, () -> openProfileChoice(p, player)); // Twitch applies the change a few seconds later
                });
        }

        if (own) {
            set(h, 47, item(Material.COMPASS, ChatColor.AQUA + "Follow the default configuration",
                ChatColor.GRAY + "Default: " + ChatColor.WHITE + ProfileManager.getDefaultProfile(),
                "",
                ChatColor.YELLOW + "Click to use it"),
                t -> {
                    ProfileManager.setStreamerProfile(p, player, null);
                    openProfileChoice(p, player);
                    refreshLater(p, MenuType.PROFILE_CHOICE, 60L, () -> openProfileChoice(p, player));
                });
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerEvents(p, player));
        open(p, h);
    }

    // ------------------------------------------------------------------------------------------
    //  Event tests
    // ------------------------------------------------------------------------------------------

    /** Choose the channel to test. Only the channels of the given streamer are listed. */
    public static void openTestStreamers(Player p, String subject) {
        MenuHolder h = create(MenuType.TEST_STREAMERS, 27, "Test: " + subject, subject);
        List<Target> targets = getTargets(subject);

        if (targets.isEmpty()) {
            set(h, 13, item(Material.BARRIER, ChatColor.RED + "No linked channels",
                ChatColor.GRAY + "Link one with " + ChatColor.WHITE + "/il tiktok link <channel> [player]",
                ChatColor.GRAY + "or " + ChatColor.WHITE + "/il twitch link"), null);
        }

        for (int i = 0; i < targets.size() && i < 18; i++) {
            Target target = targets.get(i);
            Player streamerPlayer = StreamerUtils.getPlayer(target.platform, target.channel);
            boolean online = streamerPlayer != null;
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Streamer: " + playerLabel(target));
            lore.add(ChatColor.GRAY + "Configuration: " + ChatColor.WHITE + ProfileManager.getProfileFor(target.platform, target.channel));
            if (!online) lore.add(ChatColor.RED + "Events are ignored while they're offline.");
            else if (!ProfileManager.areEventsEnabledFor(target.player)) lore.add(ChatColor.RED + "Their events are switched off.");
            else if (!StreamerUtils.isWorldEnabled(target.player, streamerPlayer.getWorld())) lore.add(ChatColor.RED + "Events are ignored in their world (" + streamerPlayer.getWorld().getName() + ").");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to choose an event");

            set(h, i, item(Material.PLAYER_HEAD, ChatColor.AQUA + target.platform.getName() + ": " + target.channel, lore.toArray(new String[0])),
                t -> openTestEvents(p, target.platform, target.channel, subject));
        }

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openStreamerEvents(p, subject));
        open(p, h);
    }

    public static void openTestEvents(Player p, Platforms platform, String channel, String subject) {
        boolean running;
        if (platform == Platforms.TIKTOK) {
            TikTokClient tiktok = ChatPointsTTV.getTikTok();
            running = tiktok != null && tiktok.isStarted();
        } else {
            TwitchClient twitch = ChatPointsTTV.getTwitch();
            running = twitch != null && twitch.isStarted();
        }

        if (!running) {
            p.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + "The " + platform.getName() + " module isn't running.");
            openTestStreamers(p, subject);
            return;
        }

        FileConfiguration config = ProfileManager.getConfigFor(platform, channel); // The events of the configuration this streamer is using
        MenuHolder h = create(MenuType.TEST_EVENTS, 54, "Test: " + channel, subject);
        int slot = 0;

        for (EventType type : platform.getEventTypes()) {
            List<Event> events = CPTTV_EventHandler.getActions(config, type);
            if (events == null) continue;

            for (Event event : events) {
                if (!event.getTargetChannel().equals(CPTTV_EventHandler.EVERYONE) && !event.getTargetChannel().equalsIgnoreCase(channel)) continue;
                if (slot >= 45) break;

                boolean tiktokGift = platform == Platforms.TIKTOK && type == TikTokEventType.GIFT;
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Actions: " + ChatColor.WHITE + event.getCommands().size());
                lore.add("");
                if (tiktokGift) {
                    lore.add(ChatColor.YELLOW + "Left click: x1");
                    lore.add(ChatColor.YELLOW + "Right click: x5");
                    lore.add(ChatColor.YELLOW + "Shift + click: x10");
                } else {
                    lore.add(ChatColor.YELLOW + "Click to test");
                }
                if (platform == Platforms.TIKTOK && type == TikTokEventType.LIKE) {
                    lore.add(ChatColor.GRAY + "(likes fire when the combo ends)");
                }

                String name = ChatColor.GOLD + prettyType(type) + (event.getEvent() != null ? ChatColor.WHITE + ": " + event.getEvent() : "");
                set(h, slot, item(iconFor(type), name, lore.toArray(new String[0])), t -> {
                    int amount = 1;
                    if (tiktokGift) amount = t.isShiftClick() ? 10 : (t.isRightClick() ? 5 : 1);
                    sendTest(p, platform, type, event, channel, amount);
                });
                slot++;
            }
        }

        if (slot == 0) {
            set(h, 22, item(Material.BARRIER, ChatColor.RED + "No events for this streamer",
                ChatColor.GRAY + "Configuration: " + ChatColor.WHITE + ProfileManager.getProfileFor(platform, channel)), null);
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openTestStreamers(p, subject));
        open(p, h);
    }

    /**
     * Fires the event with the same commands used for manual tests (/il tiktok test, /il twitch test), using the player's name as the viewer.
     * They run as the console, so streamers don't need any command permission.
     */
    private static void sendTest(Player p, Platforms platform, EventType type, Event event, String channel, int amount) {
        String viewer = p.getName();
        String key = event.getEvent();
        String cmd;

        if (platform == Platforms.TIKTOK) {
            String base = "il tiktok test ";
            switch (type.toString()) {
                case "FOLLOW": cmd = base + "follow " + viewer + " " + channel; break;
                case "SHARE": cmd = base + "share " + viewer + " " + channel; break;
                case "LIKE": cmd = base + "like " + viewer + " " + channel + " " + key; break;
                case "GIFT": cmd = base + "gift " + viewer + " " + channel + " \"" + (key.equalsIgnoreCase("any") ? "Rose" : key) + "\" " + amount; break;
                default: return;
            }
        } else {
            String base = "il twitch test ";
            switch (type.toString()) {
                case "FOLLOW": cmd = base + "follow " + viewer + " " + channel; break;
                case "CHANNEL_POINTS": cmd = base + "channelpoints " + viewer + " " + channel + " \"" + key + "\""; break;
                case "CHEER": cmd = base + "cheer " + viewer + " " + channel + " " + key; break;
                case "SUB": cmd = base + "sub " + viewer + " " + channel + " " + key; break;
                case "GIFT": cmd = base + "subgift " + viewer + " " + channel + " " + key; break;
                case "RAID": cmd = base + "raid " + viewer + " " + channel + " " + key; break;
                default: return;
            }
        }

        p.sendMessage(ChatPointsTTV.msgPrefix + "Testing: " + ChatColor.GRAY + "/" + cmd);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    // ------------------------------------------------------------------------------------------
    //  Listeners
    // ------------------------------------------------------------------------------------------

    /** Admins can use every menu. A streamer can only use the menus of their own account. */
    private static boolean canUse(Player player, MenuHolder holder) {
        if (isAdmin(player)) return true;
        return holder.subject != null
            && player.hasPermission(ChatPointsTTV.permissions.STREAMER.permission_id)
            && holder.subject.equalsIgnoreCase(player.getName());
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof MenuHolder)) return;

        e.setCancelled(true); // Menu items can't be taken or moved
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (e.getRawSlot() < 0 || e.getRawSlot() >= top.getSize()) return; // Clicks outside the menu

        Player player = (Player) e.getWhoClicked();
        MenuHolder holder = (MenuHolder) top.getHolder();
        if (!canUse(player, holder)) {
            player.closeInventory();
            return;
        }

        Consumer<ClickType> action = holder.actions.get(e.getRawSlot());
        if (action == null) return;

        ClickType click = e.getClick();
        Bukkit.getScheduler().runTask(ChatPointsTTV.getPlugin(), () -> action.accept(click)); // Menus are rebuilt on the next tick
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MenuHolder) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof MenuHolder) {
            openMenus.remove(e.getPlayer().getUniqueId(), e.getInventory().getHolder());
        }
    }
}
