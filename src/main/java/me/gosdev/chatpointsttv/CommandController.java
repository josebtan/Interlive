package me.gosdev.chatpointsttv;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.Arrays;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import me.gosdev.chatpointsttv.GUI.Menus;
import me.gosdev.chatpointsttv.TikTok.TikTokCommandController;
import me.gosdev.chatpointsttv.Twitch.TwitchCommandController;
import me.gosdev.chatpointsttv.Utils.ProfileManager;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.permissions.PermissionAttachment;

public class CommandController implements TabExecutor {
    private final BaseComponent helpMsg = new ComponentBuilder("  ------------- " + ChatColor.LIGHT_PURPLE + ChatColor.BOLD + "Interlive Help" + ChatColor.RESET + " -------------\n" + 
        ChatColor.GRAY + "Usage: " + "/il <function>" + ChatColor.RESET + "\n" +
        ChatColor.LIGHT_PURPLE + "/il status: " + ChatColor.RESET + "Displays information about the plugin.\n" +
        ChatColor.LIGHT_PURPLE + "/il reload: " + ChatColor.RESET + "Restarts the plugin along with all modules and reloads configuration files.\n" +
        ChatColor.LIGHT_PURPLE + "/il menu: " + ChatColor.RESET + "Opens the menu: the admin menu (profiles, events, reload, tests and every streamer's panel), or the streamer's own panel for streamers.\n" +
        ChatColor.LIGHT_PURPLE + "/il test [tiktok|twitch]: " + ChatColor.RESET + "Opens the event tests of your own channel (streamers) so you can try your events without going live.\n" +
        ChatColor.LIGHT_PURPLE + "/il profile [name|reset|create|rename|delete] [streamer]: " + ChatColor.RESET + "Lists, assigns or creates event profiles (each streamer can use a different one).\n" +
        ChatColor.LIGHT_PURPLE + "/il twitch: " + ChatColor.RESET + "Manages the Twitch module. Use \"/il twitch help\" for its commands.\n" +
        ChatColor.LIGHT_PURPLE + "/il tiktok: " + ChatColor.RESET + "Manages the TikTok module. Use \"/il tiktok help\" for its commands.\n" +
        ChatColor.LIGHT_PURPLE + "/il set <player> <permission> [true|false|unset]: " + ChatColor.RESET + "Sets a Interlive permission.\n" +
        ChatColor.LIGHT_PURPLE + "/il help: " + ChatColor.RESET + "Displays this help message.").create()[0];

    private final TwitchCommandController twitchController = new TwitchCommandController();
    private final TikTokCommandController tiktokController = new TikTokCommandController();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        ChatPointsTTV plugin = ChatPointsTTV.getPlugin();
        if (plugin.isReloading()) {
            sender.sendMessage(ChatPointsTTV.msgPrefix + ChatColor.RED + " The plugin is currently reloading. Please wait a moment.");
            return true;
        } else if (!sender.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id)
            && !(args.length > 0 && (args[0].equals("menu") || args[0].equals("test")) && sender.hasPermission(ChatPointsTTV.permissions.STREAMER.permission_id))) {
            // Streamers can only use /il menu and /il test
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command." + (sender.hasPermission(ChatPointsTTV.permissions.STREAMER.permission_id) ? " Use /il menu or /il test." : ""));
            return true;
        } else if (args.length == 0) {
            help(sender);
            return true;
        } else {
            switch (args[0]) {
                case "twitch":
                    return twitchController.onCommand(sender, command, label, Arrays.copyOfRange(args, 1, args.length));

                case "tiktok":
                    return tiktokController.onCommand(sender, command, label, Arrays.copyOfRange(args, 1, args.length));

                case "status":
                    status(sender);
                    return true;

                case "reload":
                    plugin.reload(sender);
                    return true;

                case "set":
                    setPermission(sender, args);
                    return true;

                case "menu":
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(ChatColor.RED + "The menu can only be opened in-game.");
                        return true;
                    }
                    Menus.openMenu((Player) sender);
                    return true;

                case "test":
                    test(sender, args);
                    return true;

                case "profile":
                    profile(sender, args);
                    return true;

                case "help":
                    help(sender);
                    return true;

                default:
                    sender.sendMessage(ChatColor.RED + "Unknown command: /il " + args[0]);
                    help(sender);
                    return true;
            }
        }
    }

    private void profile(CommandSender sender, String[] args) {
        if (args.length == 1 || args[1].equalsIgnoreCase("list")) {
            String defaultProfile = ProfileManager.getDefaultProfile();
            sender.sendMessage(ChatPointsTTV.msgPrefix + "Event profiles:");
            for (String name : ProfileManager.list()) {
                sender.sendMessage(name.equals(defaultProfile) ? ChatColor.GREEN + "  > " + name + " (default)" : ChatColor.GRAY + "    " + name);
            }

            Map<String, List<ProfileManager.LinkedChannel>> streamers = ProfileManager.getStreamers();
            if (!streamers.isEmpty()) {
                sender.sendMessage(ChatPointsTTV.msgPrefix + "Streamers:");
                for (List<ProfileManager.LinkedChannel> channels : streamers.values()) {
                    String player = channels.get(0).player;
                    sender.sendMessage(ChatColor.GRAY + "  " + player + ": " + ChatColor.WHITE + ProfileManager.getProfileOfPlayer(player) + ChatColor.GRAY + (ProfileManager.hasOwnProfile(player) ? " (own)" : " (default)"));
                }
            }
            sender.sendMessage(ChatColor.GRAY + "/il profile <name> [all|streamer]  -  use a profile (default, everyone or one streamer)");
            sender.sendMessage(ChatColor.GRAY + "/il profile reset <streamer>  -  make a streamer follow the default profile");
            sender.sendMessage(ChatColor.GRAY + "/il profile create <name>  -  create a profile from the default one");
            return;
        }

        if (args[1].equalsIgnoreCase("create")) {
            if (args.length != 3) {
                sender.sendMessage(ChatColor.RED + "Usage: /il profile create <name>");
                return;
            }
            String name = args[2];
            if (!ProfileManager.isValidName(name) || ProfileManager.isReservedName(name)) {
                sender.sendMessage(ChatColor.RED + "Invalid name. Use 1-32 letters, numbers, - or _ (some words are reserved, like \"default\").");
                return;
            }
            if (ProfileManager.exists(name)) {
                sender.sendMessage(ChatColor.RED + "Profile \"" + name + "\" already exists.");
                return;
            }
            try {
                ProfileManager.create(name);
                sender.sendMessage(ChatPointsTTV.msgPrefix + "Profile " + ChatColor.GREEN + name + ChatColor.WHITE + " created as a copy of the default one. Edit the files in plugins/Interlive/" + ProfileManager.FOLDER + "/" + name + "/ and use it with /il profile " + name + " <streamer>.");
            } catch (IOException e) {
                sender.sendMessage(ChatColor.RED + "Couldn't create the profile: " + e.getMessage());
                e.printStackTrace();
            }
            return;
        }

        if (args[1].equalsIgnoreCase("delete")) {
            if (args.length != 3) {
                sender.sendMessage(ChatColor.RED + "Usage: /il profile delete <name>");
                return;
            }
            ProfileManager.delete(sender, args[2]);
            return;
        }

        if (args[1].equalsIgnoreCase("rename")) {
            if (args.length != 4) {
                sender.sendMessage(ChatColor.RED + "Usage: /il profile rename <name> <new name>");
                return;
            }
            ProfileManager.rename(sender, args[2], args[3]);
            return;
        }

        if (args[1].equalsIgnoreCase("reset")) {
            if (args.length != 3) {
                sender.sendMessage(ChatColor.RED + "Usage: /il profile reset <streamer>");
                return;
            }
            String player = ProfileManager.resolveStreamer(args[2]);
            if (player == null) {
                sender.sendMessage(ChatColor.RED + "Streamer \"" + args[2] + "\" not found. Use a linked channel or the streamer's player name.");
                return;
            }
            ProfileManager.setStreamerProfile(sender, player, null);
            return;
        }

        if (args.length == 2) { // Default profile
            ProfileManager.setDefaultProfile(sender, args[1], false);
            return;
        }
        if (args[2].equalsIgnoreCase("all")) { // Everyone
            ProfileManager.setDefaultProfile(sender, args[1], true);
            return;
        }

        String player = ProfileManager.resolveStreamer(args[2]);
        if (player == null) {
            sender.sendMessage(ChatColor.RED + "Streamer \"" + args[2] + "\" not found. Use a linked channel or the streamer's player name.");
            return;
        }
        ProfileManager.setStreamerProfile(sender, player, args[1]);
    }

    private void help(CommandSender p) {
        p.spigot().sendMessage(helpMsg);

        if (!p.equals(Bukkit.getConsoleSender())){
            TextComponent docsTip = new TextComponent("" + ChatColor.LIGHT_PURPLE + ChatColor.BOLD + "\nTip: " + ChatColor.RESET + ChatColor.GRAY + "Get started easily by taking a look at the ");

            TextComponent link = new TextComponent("" + ChatColor.GRAY  + ChatColor.ITALIC + "" + ChatColor.UNDERLINE + "installation guide.");
            link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://github.com/josebtan/Interlive/blob/streamer-mode/docs/Instalacion.md"));
            link.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open in browser").create()));
            docsTip.addExtra(link);
            
            p.spigot().sendMessage(docsTip);
        }
    }

    private void status(CommandSender p) {
        BaseComponent msg = new TextComponent("  ----------  " + ChatColor.LIGHT_PURPLE + ChatColor.BOLD  + "Interlive Status" + ChatColor.RESET + " ----------\n");
        
        TextComponent updButton = new TextComponent("\n" + ChatColor.GRAY +  "  → " + ChatColor.GREEN + ChatColor.UNDERLINE + "Update Available!");
        updButton.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open in browser").create())); 
        updButton.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, VersionCheck.download_url));


        msg.addExtra(ChatColor.LIGHT_PURPLE + "Plugin Version: " + ChatColor.WHITE + ChatPointsTTV.getPlugin().getDescription().getVersion());
        if (!VersionCheck.runningLatest) msg.addExtra(updButton);
        msg.addExtra(ChatColor.LIGHT_PURPLE + "\nDefault Profile: " + ChatColor.WHITE + ProfileManager.getDefaultProfile() + (ProfileManager.eventsEnabled ? "" : ChatColor.RED + " (events OFF)"));

        TextComponent twitchStatus = new TextComponent(ChatColor.LIGHT_PURPLE + "\n\nTwitch Module: " + ChatColor.RESET);
        if (ChatPointsTTV.getTwitch().isStarted()) {
            if (ChatPointsTTV.getTwitch().isAccountConnected()) {
                twitchStatus.addExtra("" + ChatColor.GREEN + ChatColor.BOLD + "LINKED");
            } else {
                twitchStatus.addExtra("" + ChatColor.YELLOW + ChatColor.BOLD + "ENABLED");
            }
        } else {
            twitchStatus.addExtra(""  + ChatColor.RED + ChatColor.BOLD + "DISABLED");
        }

        TextComponent tiktokStatus = new TextComponent(ChatColor.LIGHT_PURPLE + "\nTikTok Module: " + ChatColor.RESET);
        if (ChatPointsTTV.getTikTok().isStarted()) {
            if (ChatPointsTTV.getTikTok().isAccountConnected()) {
                tiktokStatus.addExtra("" + ChatColor.GREEN + ChatColor.BOLD + "LINKED");
            } else {
                tiktokStatus.addExtra("" + ChatColor.YELLOW + ChatColor.BOLD + "ENABLED");
            }
        } else {
            tiktokStatus.addExtra(""  + ChatColor.RED + ChatColor.BOLD + "DISABLED");
        }


        msg.addExtra(twitchStatus);
        msg.addExtra(tiktokStatus);

        TextComponent reloadBtn = new TextComponent(ChatColor.GREEN + "" + ChatColor.BOLD + "[⟳]" + ChatColor.RESET + ChatColor.GREEN + " Reload Interlive");
        reloadBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to reload Interlive.").create()));
        reloadBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/il reload"));

        TextComponent docsBtn = new TextComponent(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "[📖]" + ChatColor.RESET + ChatColor.LIGHT_PURPLE + " Open Documentation");
        docsBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder("Click to open Interlive's documentation in your web browser.").create()));
        docsBtn.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, "https://github.com/josebtan/Interlive/blob/streamer-mode/docs/Home.md"));

        msg.addExtra("\n\n");
        msg.addExtra(reloadBtn);
        msg.addExtra(ChatColor.GRAY + " - ");
        msg.addExtra(docsBtn);

        p.spigot().sendMessage(msg);
    }

    private void setPermission(CommandSender sender, String[] args) {
        if (args.length < 3) {
            help(sender);
            return;
        }

        String targetName = args[1];
        String perm = args[2];
        Boolean state = true;

        if (args.length == 4) {
            if (args[3].equalsIgnoreCase("unset")) state = null;
            else if (args[3].equalsIgnoreCase("true")) state = true;
            else if (args[3].equalsIgnoreCase("false")) state = false;
            else {
                sender.sendMessage(ChatColor.RED + "Invalid state: " + args[3]);
                return;
            }
        }

        try {
            ChatPointsTTV.permissions.valueOf(perm.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + "Invalid permission: " + perm);
            return;
        }

        if (targetName.equals("@s")) {
            if (sender.equals(Bukkit.getConsoleSender())) {
                sender.sendMessage(ChatColor.RED + "No entity was found.");
                return;
            }
            targetName = sender.getName();

        }

        if (targetName.equals("@a")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                setAttachment(p, "interlive." + perm, state);
            }
        } else {
            Player target = Bukkit.getPlayer(targetName);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Couldn't find player " + targetName + ".");
                return;
            }
            setAttachment(target, "interlive." + perm, state);
        }

        sender.sendMessage(ChatColor.GREEN + "Permission has been set successfully!");
    }

    private void setAttachment(Player p, String key, Boolean state) {
        if (state != null) {
            PermissionAttachment attachment = p.addAttachment(ChatPointsTTV.getPlugin(), key, state);
            p.setMetadata(key, new FixedMetadataValue(ChatPointsTTV.getPlugin(), attachment));
        } else {
            PermissionAttachment attachment = (PermissionAttachment) p.getMetadata(key).get(0).value();

            if (attachment != null) {
                p.removeAttachment(attachment);
                p.removeMetadata(key, ChatPointsTTV.getPlugin());
            }
        }
    }

    /**
     * /il test [tiktok|twitch]: direct access to the event tests. Streamers test their own channels; admins can also
     * pass a player name to test the channels of that streamer.
     */
    private void test(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "/il test can only be used in-game. From the console use /il tiktok test or /il twitch test.");
            return;
        }

        Player player = (Player) sender;
        boolean admin = player.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id);
        String subject = player.getName();
        Platforms filter = null;

        for (int i = 1; i < args.length; i++) {
            if (args[i].equalsIgnoreCase("tiktok")) filter = Platforms.TIKTOK;
            else if (args[i].equalsIgnoreCase("twitch")) filter = Platforms.TWITCH;
            else if (admin) subject = args[i];
            else {
                sender.sendMessage(ChatColor.RED + "Usage: /il test [tiktok|twitch]");
                return;
            }
        }

        Menus.openTest(player, subject, filter);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> available = new ArrayList<>();
        ArrayList<String> result = new ArrayList<>();

        if (!sender.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id)) { // Streamers only have "menu"
            if (sender.hasPermission(ChatPointsTTV.permissions.STREAMER.permission_id)) {
                if (args.length == 1) {
                    for (String option : new String[] {"menu", "test"}) {
                        if (option.startsWith(args[0].toLowerCase())) result.add(option);
                    }
                } else if (args.length == 2 && args[0].equalsIgnoreCase("test")) {
                    for (String option : new String[] {"tiktok", "twitch"}) {
                        if (option.startsWith(args[1].toLowerCase())) result.add(option);
                    }
                }
            }
            return result;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("twitch")) {
            List<String> completions = twitchController.onTabComplete(sender, command, alias, Arrays.copyOfRange(args, 1, args.length));
            return completions != null ? completions : result;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("tiktok")) {
            List<String> completions = tiktokController.onTabComplete(sender, command, alias, Arrays.copyOfRange(args, 1, args.length));
            return completions != null ? completions : result;
        }

        if (args.length == 1) {
            available.add("twitch");
            available.add("tiktok");
            available.add("help");
            available.add("reload");
            available.add("status");
            available.add("set");
            available.add("menu");
            available.add("test");
            available.add("profile");
        }

        if (args[0].equalsIgnoreCase("test") && args.length >= 2) {
            available.add("tiktok");
            available.add("twitch");
            for (Player online : Bukkit.getOnlinePlayers()) available.add(online.getName());
        }

        if (args[0].equalsIgnoreCase("profile")) {
            if (args.length == 2) {
                available.add("create");
                available.add("reset");
                available.add("list");
                available.add("rename");
                available.add("delete");
                available.addAll(ProfileManager.list());
            } else if (args.length == 3 && (args[1].equalsIgnoreCase("rename") || args[1].equalsIgnoreCase("delete"))) {
                for (String profile : ProfileManager.list()) {
                    if (!profile.equals(ProfileManager.DEFAULT)) available.add(profile);
                }
            } else if (args.length == 3 && !args[1].equalsIgnoreCase("create")) {
                if (!args[1].equalsIgnoreCase("reset")) available.add("all");
                for (List<ProfileManager.LinkedChannel> channels : ProfileManager.getStreamers().values()) {
                    available.add(channels.get(0).player);
                }
            }
        }

        if (args[0].equalsIgnoreCase("set")) {
            if (args.length == 2) {
                available.add("@s");
                available.add("@a");
                for (Player p : Bukkit.getOnlinePlayers()) {
                    available.add(p.getName());
                }
            } else if (args.length == 3) {
                for (ChatPointsTTV.permissions p : ChatPointsTTV.permissions.values()) {
                    available.add(p.permission_id.replace("interlive.", ""));
                }
            } else if (args.length == 4) {
                available.add("true");
                available.add("false");
                available.add("unset");
            }
        }

        for (String s : available) {
            if (s.startsWith(args[args.length - 1])) {
                result.add(s);
            }
        }

        return result;
    }
}
