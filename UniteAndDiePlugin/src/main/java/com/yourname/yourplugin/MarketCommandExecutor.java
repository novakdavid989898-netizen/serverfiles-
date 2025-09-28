package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MarketCommandExecutor implements CommandExecutor {
    
    private final UniteAndDie plugin;
    private final MarketEconomyManager marketManager;
    
    public MarketCommandExecutor(UniteAndDie plugin, MarketEconomyManager marketManager) {
        this.plugin = plugin;
        this.marketManager = marketManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use market commands.");
            return true;
        }
        
        Player player = (Player) sender;
        
        // Handle different market subcommands
        if (args.length == 0) {
            // Default: show market prices
            showMarketPrices(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "prices":
            case "list":
                showMarketPrices(player);
                break;
                
            case "info":
            case "help":
                showMarketHelp(player);
                break;
                
            case "trends":
                showMarketTrends(player);
                break;
                
            case "update":
                if (player.hasPermission("dinero.market.admin")) {
                    forceMarketUpdate(player);
                } else {
                    player.sendMessage(ChatColor.RED + "You don't have permission to update market prices.");
                }
                break;
                
            default:
                player.sendMessage(ChatColor.RED + "Unknown market command. Use " + ChatColor.YELLOW + "/market help" + ChatColor.RED + " for help.");
                break;
        }
        
        return true;
    }
    
    private void showMarketPrices(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Loading current market prices...");
        
        marketManager.getMarketSummary().thenAccept(summary -> {
            player.sendMessage(summary);
            player.sendMessage(ChatColor.GRAY + "Prices update hourly based on supply & demand.");
            player.sendMessage(ChatColor.GRAY + "Use " + ChatColor.GREEN + "/market help" + ChatColor.GRAY + " for more info.");
        });
    }
    
    private void showMarketHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== DINERO MARKET SYSTEM ===");
        player.sendMessage(ChatColor.YELLOW + "Commands:");
        player.sendMessage(ChatColor.GREEN + "/market" + ChatColor.WHITE + " - Show current prices");
        player.sendMessage(ChatColor.GREEN + "/market prices" + ChatColor.WHITE + " - Show current prices");
        player.sendMessage(ChatColor.GREEN + "/market trends" + ChatColor.WHITE + " - Show market trends");
        player.sendMessage(ChatColor.GREEN + "/market help" + ChatColor.WHITE + " - Show this help");
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "How it works:");
        player.sendMessage(ChatColor.WHITE + "• Prices change based on supply & demand");
        player.sendMessage(ChatColor.WHITE + "• High demand = higher prices");
        player.sendMessage(ChatColor.WHITE + "• Oversupply = lower prices");
        player.sendMessage(ChatColor.WHITE + "• Prices update every hour");
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "Price Indicators:");
        player.sendMessage(ChatColor.RED + "↗ Rising" + ChatColor.WHITE + " | " + 
                          ChatColor.GREEN + "↘ Falling" + ChatColor.WHITE + " | " + 
                          ChatColor.WHITE + "→ Stable");
    }
    
    private void showMarketTrends(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== MARKET TRENDS ===");
        player.sendMessage(ChatColor.YELLOW + "Current market analysis:");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.GREEN + "Green prices" + ChatColor.WHITE + " = Good time to buy");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.RED + "Red prices" + ChatColor.WHITE + " = Expensive, wait or sell");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.WHITE + "White prices" + ChatColor.WHITE + " = Normal market rates");
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "Market Categories:");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.AQUA + "Food & Tools" + ChatColor.WHITE + " - Most stable prices");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.GOLD + "Ores & Materials" + ChatColor.WHITE + " - Most volatile prices");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.GRAY + "Building Materials" + ChatColor.WHITE + " - Moderate changes");
        player.sendMessage("");
        player.sendMessage(ChatColor.GRAY + "Tip: Check prices regularly for best deals!");
    }
    
    private void forceMarketUpdate(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Forcing market price update...");
        
        marketManager.updateAllPrices();
        player.sendMessage(ChatColor.GREEN + "Market prices updated successfully!");
        player.sendMessage(ChatColor.GRAY + "All players have been notified of the price changes.");
    }
}
