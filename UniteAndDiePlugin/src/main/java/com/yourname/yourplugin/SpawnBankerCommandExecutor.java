package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpawnBankerCommandExecutor implements CommandExecutor {

    private final BankerManager bankerManager;

    public SpawnBankerCommandExecutor(BankerManager bankerManager) {
        this.bankerManager = bankerManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;
        if (!player.hasPermission("uniteanddie.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to spawn NPCs.");
            return true;
        }

        bankerManager.spawnBanker(player.getLocation());
        player.sendMessage(ChatColor.GREEN + "Banker NPC spawned at your location!");
        return true;
    }
}
