package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class TradeCommandExecutor implements CommandExecutor {
    private final UniteAndDie plugin;
    private final TradeOrderManager tradeOrderManager;
    private final CityManager cityManager;
    
    public TradeCommandExecutor(UniteAndDie plugin, TradeOrderManager tradeOrderManager, CityManager cityManager) {
        this.plugin = plugin;
        this.tradeOrderManager = tradeOrderManager;
        this.cityManager = cityManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can use trade commands!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            sendHelpMessage(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "orders":
                return handleOrdersCommand(player);
            case "collect":
                return handleCollectCommand(player);
            case "cities":
                return handleCitiesCommand(player);
            case "help":
                sendHelpMessage(player);
                return true;
            default:
                sendHelpMessage(player);
                return true;
        }
    }
    
    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.GOLD + "═══ Trade Commands ═══");
        player.sendMessage(ChatColor.YELLOW + "Player Commands:");
        player.sendMessage(ChatColor.WHITE + "/trade orders " + ChatColor.GRAY + "- View your pending orders");
        player.sendMessage(ChatColor.WHITE + "/trade collect " + ChatColor.GRAY + "- Collect completed deliveries");
        player.sendMessage(ChatColor.WHITE + "/trade cities " + ChatColor.GRAY + "- List all trading cities");
        player.sendMessage("");
        player.sendMessage(ChatColor.GRAY + "💡 To place orders, visit a Trade Commissioner at any city warehouse!");
        player.sendMessage(ChatColor.GRAY + "💡 Use /city list to see all available cities");
    }
    
    private boolean handleOrdersCommand(Player player) {
        player.sendMessage(ChatColor.YELLOW + "📋 Loading your trade orders...");
        
        tradeOrderManager.getPlayerOrders(player.getUniqueId()).thenAccept(orders -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (orders.isEmpty()) {
                    player.sendMessage(ChatColor.GRAY + "You have no pending trade orders.");
                    player.sendMessage(ChatColor.YELLOW + "💡 Visit a city warehouse to place orders!");
                    return;
                }
                
                player.sendMessage(ChatColor.GOLD + "═══ Your Trade Orders (" + orders.size() + ") ═══");
                
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
                
                for (TradeOrderManager.TradeOrder order : orders) {
                    String statusColor;
                    String statusText;
                    
                    if (order.isReady()) {
                        statusColor = ChatColor.GREEN.toString();
                        statusText = "✅ Ready for collection";
                    } else if ("delivered".equals(order.getStatus())) {
                        statusColor = ChatColor.GREEN.toString();
                        statusText = "✅ Delivered - collect at any warehouse";
                    } else {
                        statusColor = ChatColor.YELLOW.toString();
                        statusText = "🚚 In transit - ETA: " + order.getDeliveryTime().format(formatter);
                    }
                    
                    player.sendMessage(ChatColor.WHITE + "• " + ChatColor.AQUA + order.getItemName() + 
                                     ChatColor.WHITE + " x" + order.getQuantity());
                    player.sendMessage(ChatColor.GRAY + "  From: " + order.getFromCity() + 
                                     " → To: " + order.getToCity());
                    player.sendMessage(ChatColor.GRAY + "  Cost: " + order.getTotalCost() + " Dinero" +
                                     " | Delivery: " + order.getDeliveryType().name());
                    player.sendMessage("  " + statusColor + statusText);
                    player.sendMessage("");
                }
                
                // Count ready orders
                long readyCount = orders.stream().filter(TradeOrderManager.TradeOrder::isReady).count();
                if (readyCount > 0) {
                    player.sendMessage(ChatColor.GREEN + "🎁 " + readyCount + " orders ready! Use /trade collect to get your items.");
                }
            });
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Error getting orders for player " + player.getName() + ": " + throwable.getMessage());
            throwable.printStackTrace();
            
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.sendMessage(ChatColor.RED + "❌ Error loading your orders. Please try again later.");
            });
            
            return null;
        });
        
        return true;
    }
    
    private boolean handleCollectCommand(Player player) {
        player.sendMessage(ChatColor.YELLOW + "📦 Collecting your completed orders...");
        
        tradeOrderManager.collectOrders(player.getUniqueId()).thenAccept(collectedItems -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (collectedItems.isEmpty()) {
                    player.sendMessage(ChatColor.GRAY + "No completed orders to collect.");
                    player.sendMessage(ChatColor.YELLOW + "💡 Use /trade orders to check your order status");
                    return;
                }
                
                // Give items to player
                int itemsGiven = 0;
                int itemsDropped = 0;
                
                for (org.bukkit.inventory.ItemStack item : collectedItems) {
                    if (player.getInventory().firstEmpty() != -1) {
                        player.getInventory().addItem(item);
                        itemsGiven++;
                    } else {
                        player.getWorld().dropItemNaturally(player.getLocation(), item);
                        itemsDropped++;
                    }
                }
                
                player.sendMessage(ChatColor.GREEN + "🎉 Collected " + collectedItems.size() + " trade orders!");
                
                if (itemsGiven > 0) {
                    player.sendMessage(ChatColor.WHITE + "✅ " + itemsGiven + " items added to your inventory");
                }
                
                if (itemsDropped > 0) {
                    player.sendMessage(ChatColor.YELLOW + "⚠️ " + itemsDropped + " items dropped (inventory full)");
                }
                
                player.sendMessage(ChatColor.GRAY + "💡 Thank you for using the inter-city trade system!");
            });
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Error collecting orders for player " + player.getName() + ": " + throwable.getMessage());
            throwable.printStackTrace();
            
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.sendMessage(ChatColor.RED + "❌ Error collecting your orders. Please try again later.");
            });
            
            return null;
        });
        
        return true;
    }
    
    private boolean handleCitiesCommand(Player player) {
        var cities = cityManager.getAllCities();
        
        if (cities.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "No trading cities are currently available.");
            return true;
        }
        
        player.sendMessage(ChatColor.GOLD + "═══ Trading Cities (" + cities.size() + ") ═══");
        
        for (CityManager.City city : cities) {
            String citizenMarker = "";
            if (city.isCitizen(player.getUniqueId())) {
                citizenMarker = ChatColor.GREEN + " 👑";
            }
            
            String warehouseStatus;
            if (city.getWarehouseLocation() != null) {
                warehouseStatus = ChatColor.GREEN + "✅ Warehouse available";
            } else {
                warehouseStatus = ChatColor.RED + "❌ No warehouse";
            }
            
            player.sendMessage(ChatColor.YELLOW + "🏘️ " + ChatColor.WHITE + city.getName() + citizenMarker);
            player.sendMessage(ChatColor.GRAY + "  Specialization: " + city.getSpecialization());
            player.sendMessage(ChatColor.GRAY + "  " + warehouseStatus);
            player.sendMessage(ChatColor.GRAY + "  Exports: " + city.getExports().size() + 
                             " | Imports: " + city.getImports().size() + 
                             " | Citizens: " + city.getCitizens().size());
            
            if (city.getWarehouseLocation() != null) {
                org.bukkit.Location loc = city.getWarehouseLocation();
                double distance = player.getLocation().distance(loc);
                player.sendMessage(ChatColor.GRAY + "  Distance: " + String.format("%.1f", distance) + " blocks");
            }
            
            player.sendMessage("");
        }
        
        player.sendMessage(ChatColor.YELLOW + "💡 Visit a city warehouse to browse their trades!");
        player.sendMessage(ChatColor.YELLOW + "💡 Use /city join <name> to become a citizen for discounts");
        
        return true;
    }
}
