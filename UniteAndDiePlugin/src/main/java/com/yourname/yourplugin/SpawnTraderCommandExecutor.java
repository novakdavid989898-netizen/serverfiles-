package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

public class SpawnTraderCommandExecutor implements CommandExecutor {
    private final UniteAndDie plugin;
    private final CityManager cityManager;
    private final TradeCommissionerManager tradeCommissionerManager;
    
    public SpawnTraderCommandExecutor(UniteAndDie plugin, CityManager cityManager, TradeCommissionerManager tradeCommissionerManager) {
        this.plugin = plugin;
        this.cityManager = cityManager;
        this.tradeCommissionerManager = tradeCommissionerManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("uniteanddie.spawntrader")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to spawn Trade Commissioners!");
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can spawn Trade Commissioners!");
            return true;
        }
        
        if (args.length < 1) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /spawntrader <cityname>");
            sender.sendMessage(ChatColor.YELLOW + "Available cities:");
            
            for (String cityName : cityManager.getCityNames()) {
                sender.sendMessage(ChatColor.WHITE + "• " + cityName);
            }
            
            return true;
        }
        
        Player player = (Player) sender;
        String cityName = args[0];
        
        // Check if city exists
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City not found: " + cityName);
            player.sendMessage(ChatColor.YELLOW + "Available cities:");
            
            for (String availableCity : cityManager.getCityNames()) {
                player.sendMessage(ChatColor.WHITE + "• " + availableCity);
            }
            
            return true;
        }
        
        Location spawnLocation = player.getLocation();
        
        player.sendMessage(ChatColor.YELLOW + "🔨 Spawning Trade Commissioner for " + cityName + "...");
        
        tradeCommissionerManager.spawnTradeCommissioner(spawnLocation, cityName).thenAccept(commissioner -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (commissioner != null) {
                    player.sendMessage(ChatColor.GREEN + "✅ Trade Commissioner spawned successfully!");
                    player.sendMessage(ChatColor.YELLOW + "City: " + ChatColor.WHITE + cityName);
                    player.sendMessage(ChatColor.YELLOW + "Location: " + ChatColor.WHITE + 
                        spawnLocation.getBlockX() + ", " + spawnLocation.getBlockY() + ", " + spawnLocation.getBlockZ());
                    player.sendMessage(ChatColor.GRAY + "💡 Players can right-click the commissioner to access " + cityName + " warehouse");
                    
                    // Check if this is near the city's warehouse
                    if (city.getWarehouseLocation() != null) {
                        double distance = spawnLocation.distance(city.getWarehouseLocation());
                        if (distance <= 10.0) {
                            player.sendMessage(ChatColor.GREEN + "✅ Commissioner is within warehouse range (" + String.format("%.1f", distance) + " blocks)");
                        } else {
                            player.sendMessage(ChatColor.YELLOW + "⚠️ Commissioner is " + String.format("%.1f", distance) + " blocks from warehouse");
                            player.sendMessage(ChatColor.GRAY + "Players must be within 10 blocks of warehouse to trade");
                        }
                    } else {
                        player.sendMessage(ChatColor.RED + "⚠️ " + cityName + " has no warehouse set! Use /city setwarehouse " + cityName);
                    }
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to spawn Trade Commissioner!");
                }
            });
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Error spawning Trade Commissioner: " + throwable.getMessage());
            throwable.printStackTrace();
            
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.sendMessage(ChatColor.RED + "❌ Error spawning Trade Commissioner. Check console for details.");
            });
            
            return null;
        });
        
        return true;
    }
}
