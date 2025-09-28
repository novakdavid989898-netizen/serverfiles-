package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MerchantCommandExecutor implements CommandExecutor {

    private final UniteAndDie plugin;
    private final MerchantManager merchantManager;

    public MerchantCommandExecutor(UniteAndDie plugin, MerchantManager merchantManager) {
        this.plugin = plugin;
        this.merchantManager = merchantManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("dinero.merchant.spawn")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to spawn merchants.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /spawnmerchant <type>");
            return true;
        }

        String merchantType = args[0].toLowerCase();

        switch (merchantType) {
            case "low":
                merchantManager.spawnLowLevelMerchant(player.getLocation());
                player.sendMessage(ChatColor.GREEN + "Low-Level Dinero Merchant spawned!");
                break;
            case "mid":
                merchantManager.spawnMidLevelMerchant(player.getLocation());
                player.sendMessage(ChatColor.GREEN + "Mid-Level Dinero Merchant spawned!");
                break;
            case "high":
                merchantManager.spawnHighLevelMerchant(player.getLocation());
                player.sendMessage(ChatColor.GREEN + "High-Level Dinero Merchant spawned!");
                break;
            case "premium":
                merchantManager.spawnPremiumMerchant(player.getLocation());
                player.sendMessage(ChatColor.GREEN + "Premium Dinero Merchant spawned!");
                break;
            default:
                player.sendMessage(ChatColor.RED + "Unknown merchant type. Available: low, mid, high, premium");
                break;
        }

        return true;
    }
}
