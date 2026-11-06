package me.gosdev.chatpointsttv.GUI;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import net.md_5.bungee.api.ChatColor;

/** /streamermenu: opens the streamer menu, where a streamer controls their own account. */
public class StreamerMenuCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "The menu can only be opened in-game.");
            return true;
        }

        Player player = (Player) sender;
        if (!player.hasPermission(ChatPointsTTV.permissions.STREAMER.permission_id) && !player.hasPermission(ChatPointsTTV.permissions.MANAGE.permission_id)) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use the streamer menu.");
            return true;
        }

        Menus.openStreamerMenu(player);
        return true;
    }
}
