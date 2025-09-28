package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

public class RemoveMerchantsCommandExecutor implements CommandExecutor {

    private final MerchantManager merchantManager;

    public RemoveMerchantsCommandExecutor(MerchantManager merchantManager) {
        this.merchantManager = merchantManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("dinero.admin.removemerchants")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to remove merchants.");
            return true;
        }

        // Count and remove all Dinero merchants across all worlds
        int removedCount = 0;
        
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (merchantManager.isDineroMerchant(entity)) {
                    String merchantName = ChatColor.stripColor(entity.getCustomName());
                    entity.remove();
                    removedCount++;
                    player.sendMessage(ChatColor.YELLOW + "Removed: " + merchantName + " in world " + world.getName());
                }
            }
        }

        if (removedCount > 0) {
            player.sendMessage(ChatColor.GREEN + "Successfully removed " + ChatColor.GOLD + removedCount + 
                             ChatColor.GREEN + " Dinero merchant(s) from the server.");
        } else {
            player.sendMessage(ChatColor.YELLOW + "No Dinero merchants found on the server.");
        }

        return true;
    }
}
