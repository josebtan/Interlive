package me.gosdev.chatpointsttv.GUI;

import java.io.File;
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
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Events.CPTTV_EventHandler;
import me.gosdev.chatpointsttv.Events.Event;
import me.gosdev.chatpointsttv.Events.EventType;
import me.gosdev.chatpointsttv.Platforms;
import me.gosdev.chatpointsttv.TikTok.TikTokClient;
import me.gosdev.chatpointsttv.TikTok.TikTokEventType;
import me.gosdev.chatpointsttv.Twitch.TwitchClient;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import me.gosdev.chatpointsttv.Utils.StreamerUtils;
import net.md_5.bungee.api.ChatColor;

/**
 * In-game menus (/cpttv menu): manage profiles, switch events and modules on/off, reload the plugin and test events.
 */
public class Menus implements Listener {
    private enum MenuType { MAIN, PROFILES, PROFILE_CHOICE, TEST_STREAMERS, TEST_EVENTS }

    private static class MenuHolder implements InventoryHolder {
        private final MenuType type;
        private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
        private Inventory inventory;

        private MenuHolder(MenuType type) {
            this.type = type;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static class Target {
        private final Platforms platform;
        private final String channel;

        private Target(Platforms platform, String channel) {
            this.platform = platform;
            this.channel = channel;
        }
    }

    private static final Map<UUID, MenuHolder> openMenus = new ConcurrentHashMap<>();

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

    private static MenuHolder create(MenuType type, int size, String title) {
        MenuHolder holder = new MenuHolder(type);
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

    /** Reopens the main menu a moment later, once an asynchronous change (like starting a module) has finished. */
    private static void refreshMainLater(Player player) {
        Bukkit.getScheduler().runTaskLater(ChatPointsTTV.getPlugin(), () -> {
            MenuHolder holder = openMenus.get(player.getUniqueId());
            if (player.isOnline() && holder != null && holder.type == MenuType.MAIN) openMain(player);
        }, 60L);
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

    // ------------------------------------------------------------------------------------------
    //  Main menu
    // ------------------------------------------------------------------------------------------

    public static void openMain(Player p) {
        MenuHolder h = create(MenuType.MAIN, 27, "ChatPointsTTV");

        set(h, 10, item(Material.BOOKSHELF, ChatColor.GOLD + "Profiles",
            ChatColor.GRAY + "Default: " + ChatColor.WHITE + ProfileManager.getDefaultProfile(),
            ChatColor.GRAY + "Each streamer can use a different one.",
            "",
            ChatColor.YELLOW + "Click to choose profiles"),
            t -> openProfileScopes(p));

        boolean eventsOn = ProfileManager.eventsEnabled;
        set(h, 11, item(eventsOn ? Material.LIME_DYE : Material.GRAY_DYE, ChatColor.WHITE + "Events: " + onOff(eventsOn),
            ChatColor.GRAY + "When OFF, every event is ignored",
            ChatColor.GRAY + "(accounts stay connected).",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ProfileManager.setEventsEnabled(!eventsOn);
                openMain(p);
            });

        TikTokClient tiktok = ChatPointsTTV.getTikTok();
        boolean tiktokOn = tiktok != null && tiktok.isStarted();
        set(h, 12, item(tiktokOn ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ChatColor.WHITE + "TikTok module: " + onOff(tiktokOn),
            ChatColor.GRAY + "Starts or stops the TikTok module.",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ChatPointsTTV.toggleTikTok(p);
                refreshMainLater(p);
            });

        TwitchClient twitch = ChatPointsTTV.getTwitch();
        boolean twitchOn = twitch != null && twitch.isStarted();
        set(h, 13, item(twitchOn ? Material.LIME_CONCRETE : Material.RED_CONCRETE, ChatColor.WHITE + "Twitch module: " + onOff(twitchOn),
            ChatColor.GRAY + "Starts or stops the Twitch module.",
            "",
            ChatColor.YELLOW + "Click to switch"),
            t -> {
                ChatPointsTTV.toggleTwitch(p);
                refreshMainLater(p);
            });

        set(h, 14, item(Material.TNT, ChatColor.AQUA + "Test events",
            ChatColor.GRAY + "Triggers the events of the active",
            ChatColor.GRAY + "profile as if they were real.",
            "",
            ChatColor.YELLOW + "Click to open"),
            t -> openTestStreamers(p));

        set(h, 15, item(Material.REPEATER, ChatColor.GREEN + "Reload plugin",
            ChatColor.GRAY + "Restarts the plugin with all its",
            ChatColor.GRAY + "modules and reloads the files.",
            "",
            ChatColor.YELLOW + "Click to reload"),
            t -> {
                p.closeInventory();
                ChatPointsTTV.getPlugin().reload(p);
            });

        set(h, 16, statusItem(tiktokOn, twitchOn), null);
        set(h, 22, item(Material.BARRIER, ChatColor.RED + "Close"), t -> p.closeInventory());

        open(p, h);
    }

    private static ItemStack statusItem(boolean tiktokOn, boolean twitchOn) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Version: " + ChatColor.WHITE + ChatPointsTTV.getPlugin().getDescription().getVersion());
        lore.add(ChatColor.GRAY + "Default profile: " + ChatColor.WHITE + ProfileManager.getDefaultProfile());
        lore.add(ChatColor.GRAY + "Events: " + onOff(ProfileManager.eventsEnabled));
        lore.add(ChatColor.GRAY + "Worlds: " + ChatColor.WHITE + String.join(", ", StreamerUtils.getEnabledWorlds()));
        lore.add(ChatColor.GRAY + "TikTok: " + onOff(tiktokOn) + ChatColor.GRAY + "  Twitch: " + onOff(twitchOn));
        lore.add("");
        lore.add(ChatColor.GRAY + "Streamers:");

        List<Target> targets = getTargets();
        if (targets.isEmpty()) lore.add(ChatColor.DARK_GRAY + "  (no linked channels)");
        for (int i = 0; i < targets.size() && i < 6; i++) {
            Target t = targets.get(i);
            lore.add(ChatColor.WHITE + "  " + t.platform.getName() + " " + t.channel + ChatColor.GRAY + " -> " + playerLabel(t) + ChatColor.GRAY + " [" + ProfileManager.getProfileFor(t.platform, t.channel) + "]");
        }
        if (targets.size() > 6) lore.add(ChatColor.DARK_GRAY + "  ... and " + (targets.size() - 6) + " more");

        return item(Material.PAPER, ChatColor.LIGHT_PURPLE + "Status", lore.toArray(new String[0]));
    }

    private static String playerLabel(Target t) {
        String name = StreamerUtils.getMinecraftName(t.platform, t.channel);
        boolean online = StreamerUtils.getPlayer(t.platform, t.channel) != null;
        return ChatColor.WHITE + name + (online ? ChatColor.GREEN + " (online)" : ChatColor.RED + " (offline)");
    }

    /** Every linked channel (TikTok accounts and connected Twitch channels). */
    private static List<Target> getTargets() {
        List<Target> targets = new ArrayList<>();
        for (ProfileManager.LinkedChannel linked : ProfileManager.getLinkedChannels()) {
            targets.add(new Target(linked.platform, linked.channel));
        }
        return targets;
    }

    // ------------------------------------------------------------------------------------------
    //  Profiles
    // ------------------------------------------------------------------------------------------

    /** First step: choose whose profile to change (everyone's default, or one streamer's). */
    public static void openProfileScopes(Player p) {
        MenuHolder h = create(MenuType.PROFILES, 54, "Profiles");

        set(h, 0, item(Material.BOOKSHELF, ChatColor.GOLD + "Everyone (default profile)",
            ChatColor.GRAY + "Default profile: " + ChatColor.WHITE + ProfileManager.getDefaultProfile(),
            ChatColor.GRAY + "Used by every streamer that",
            ChatColor.GRAY + "hasn't chosen their own.",
            "",
            ChatColor.YELLOW + "Click to change"),
            t -> openProfileChoice(p, null));

        int slot = 9;
        for (Map.Entry<String, List<ProfileManager.LinkedChannel>> entry : ProfileManager.getStreamers().entrySet()) {
            if (slot >= 45) break;
            List<ProfileManager.LinkedChannel> channels = entry.getValue();
            String player = channels.get(0).player;
            boolean own = ProfileManager.hasOwnProfile(player);

            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Profile: " + ChatColor.WHITE + ProfileManager.getProfileOfPlayer(player) + ChatColor.GRAY + (own ? " (own)" : " (default)"));
            for (ProfileManager.LinkedChannel channel : channels) {
                lore.add(ChatColor.GRAY + channel.platform.getName() + ": " + ChatColor.WHITE + channel.channel);
            }
            lore.add(Bukkit.getPlayerExact(player) != null ? ChatColor.GREEN + "Online" : ChatColor.RED + "Offline");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to choose their profile");

            set(h, slot, item(Material.PLAYER_HEAD, ChatColor.AQUA + player, lore.toArray(new String[0])), t -> openProfileChoice(p, player));
            slot++;
        }

        if (slot == 9) {
            set(h, 22, item(Material.BARRIER, ChatColor.RED + "No linked channels",
                ChatColor.GRAY + "Link one with " + ChatColor.WHITE + "/tiktok link <channel>",
                ChatColor.GRAY + "or " + ChatColor.WHITE + "/twitch link"), null);
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openMain(p));
        set(h, 53, item(Material.PAPER, ChatColor.AQUA + "New profile",
            ChatColor.GRAY + "Copy the default files into a new profile:",
            ChatColor.WHITE + "/cpttv profile create <name>",
            ChatColor.GRAY + "then edit profiles/<name>/ in the plugin folder."), null);

        open(p, h);
    }

    /** Second step: choose the profile for everyone's default (player == null) or for one streamer. */
    public static void openProfileChoice(Player p, String player) {
        MenuHolder h = create(MenuType.PROFILE_CHOICE, 54, player == null ? "Profile: everyone" : "Profile: " + player);
        String current = player == null ? ProfileManager.getDefaultProfile() : ProfileManager.getProfileOfPlayer(player);
        boolean own = player != null && ProfileManager.hasOwnProfile(player);
        List<String> profiles = ProfileManager.list();

        for (int i = 0; i < profiles.size() && i < 45; i++) {
            String name = profiles.get(i);
            boolean isCurrent = name.equals(current);
            boolean hasTikTok = ProfileManager.getFile(name, "tiktok.yml").exists();
            boolean hasTwitch = ProfileManager.getFile(name, "twitch.yml").exists();

            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "tiktok.yml: " + (hasTikTok ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"));
            lore.add(ChatColor.GRAY + "twitch.yml: " + (hasTwitch ? ChatColor.WHITE + "found" : ChatColor.RED + "missing"));
            lore.add("");
            if (isCurrent && (player == null || own)) {
                lore.add(ChatColor.GREEN + "Currently in use");
            } else if (isCurrent) {
                lore.add(ChatColor.GREEN + "In use (following the default profile)");
                lore.add(ChatColor.YELLOW + "Click to keep it even if the default changes");
            } else if (player == null) {
                lore.add(ChatColor.YELLOW + "Click: use it as the default");
                lore.add(ChatColor.YELLOW + "Shift + click: use it for everyone");
                lore.add(ChatColor.GRAY + "(resets the streamers' own choices)");
            } else {
                lore.add(ChatColor.YELLOW + "Click to use it");
            }

            boolean noAction = isCurrent && (player == null || own);
            set(h, i, item(isCurrent ? Material.LIME_CONCRETE : Material.WHITE_CONCRETE,
                (isCurrent ? ChatColor.GREEN : ChatColor.WHITE) + name + (isCurrent ? " (in use)" : ""),
                lore.toArray(new String[0])),
                noAction ? null : t -> {
                    if (player == null) ProfileManager.setDefaultProfile(p, name, t.isShiftClick());
                    else ProfileManager.setStreamerProfile(p, player, name);
                    openProfileChoice(p, player);
                    refreshLater(p, MenuType.PROFILE_CHOICE, 60L, () -> openProfileChoice(p, player)); // Twitch applies the change a few seconds later
                });
        }

        if (player != null && own) {
            set(h, 47, item(Material.COMPASS, ChatColor.AQUA + "Follow the default profile",
                ChatColor.GRAY + "Default profile: " + ChatColor.WHITE + ProfileManager.getDefaultProfile(),
                "",
                ChatColor.YELLOW + "Click to use it"),
                t -> {
                    ProfileManager.setStreamerProfile(p, player, null);
                    openProfileChoice(p, player);
                    refreshLater(p, MenuType.PROFILE_CHOICE, 60L, () -> openProfileChoice(p, player));
                });
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openProfileScopes(p));
        set(h, 53, item(Material.PAPER, ChatColor.AQUA + "New profile",
            ChatColor.GRAY + "Copy the default files into a new profile:",
            ChatColor.WHITE + "/cpttv profile create <name>",
            ChatColor.GRAY + "then edit profiles/<name>/ in the plugin folder."), null);

        open(p, h);
    }

    // ------------------------------------------------------------------------------------------
    //  Event tests
    // ------------------------------------------------------------------------------------------

    public static void openTestStreamers(Player p) {
        MenuHolder h = create(MenuType.TEST_STREAMERS, 27, "Test events: streamer");
        List<Target> targets = getTargets();

        if (targets.isEmpty()) {
            set(h, 13, item(Material.BARRIER, ChatColor.RED + "No linked channels",
                ChatColor.GRAY + "Link one with " + ChatColor.WHITE + "/tiktok link <channel>",
                ChatColor.GRAY + "or " + ChatColor.WHITE + "/twitch link"), null);
        }

        for (int i = 0; i < targets.size() && i < 18; i++) {
            Target target = targets.get(i);
            Player streamerPlayer = StreamerUtils.getPlayer(target.platform, target.channel);
            boolean online = streamerPlayer != null;
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Streamer: " + playerLabel(target));
            lore.add(ChatColor.GRAY + "Profile: " + ChatColor.WHITE + ProfileManager.getProfileFor(target.platform, target.channel));
            if (!online) lore.add(ChatColor.RED + "Events are ignored while they're offline.");
            else if (!StreamerUtils.isWorldEnabled(streamerPlayer.getWorld())) lore.add(ChatColor.RED + "Events are ignored in their world (" + streamerPlayer.getWorld().getName() + ").");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to choose an event");

            set(h, i, item(Material.PLAYER_HEAD, ChatColor.AQUA + target.platform.getName() + ": " + target.channel, lore.toArray(new String[0])),
                t -> openTestEvents(p, target.platform, target.channel));
        }

        set(h, 22, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openMain(p));
        open(p, h);
    }

    public static void openTestEvents(Player p, Platforms platform, String channel) {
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
            openTestStreamers(p);
            return;
        }

        FileConfiguration config = ProfileManager.getConfigFor(platform, channel); // The events of the profile this streamer is using
        MenuHolder h = create(MenuType.TEST_EVENTS, 54, "Test: " + channel);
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
                ChatColor.GRAY + "Profile: " + ChatColor.WHITE + ProfileManager.getProfileFor(platform, channel)), null);
        }

        set(h, 49, item(Material.ARROW, ChatColor.YELLOW + "Back"), t -> openTestStreamers(p));
        open(p, h);
    }

    /** Fires the event with the same commands used for manual tests (/tiktok test, /twitch test), using the player's name as the viewer. */
    private static void sendTest(Player p, Platforms platform, EventType type, Event event, String channel, int amount) {
        String viewer = p.getName();
        String key = event.getEvent();
        String cmd;

        if (platform == Platforms.TIKTOK) {
            String base = "tiktok test ";
            switch (type.toString()) {
                case "FOLLOW": cmd = base + "follow " + viewer + " " + channel; break;
                case "SHARE": cmd = base + "share " + viewer + " " + channel; break;
                case "LIKE": cmd = base + "like " + viewer + " " + channel + " " + key; break;
                case "GIFT": cmd = base + "gift " + viewer + " " + channel + " \"" + (key.equalsIgnoreCase("any") ? "Rose" : key) + "\" " + amount; break;
                default: return;
            }
        } else {
            String base = "twitch test ";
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
        Bukkit.dispatchCommand(p, cmd);
    }

    // ------------------------------------------------------------------------------------------
    //  Listeners
    // ------------------------------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof MenuHolder)) return;

        e.setCancelled(true); // Menu items can't be taken or moved
        if (!(e.getWhoClicked() instanceof Player)) return;
        if (e.getRawSlot() < 0 || e.getRawSlot() >= top.getSize()) return; // Clicks outside the menu

        Player player = (Player) e.getWhoClicked();
        if (!player.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id)) {
            player.closeInventory();
            return;
        }

        Consumer<ClickType> action = ((MenuHolder) top.getHolder()).actions.get(e.getRawSlot());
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
