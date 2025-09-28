package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class InterCityTradeListener implements Listener {
    private final UniteAndDie plugin;
    private final CityManager cityManager;
    private final TradeCommissionerManager tradeCommissionerManager;
    private final TradeOrderManager tradeOrderManager;
    public InterCityTradeListener(UniteAndDie plugin, CityManager cityManager, 
                                 TradeCommissionerManager tradeCommissionerManager,
                                 TradeOrderManager tradeOrderManager, CityGUI cityGUI) {
        this.plugin = plugin;
        this.cityManager = cityManager;
        this.tradeCommissionerManager = tradeCommissionerManager;
        this.tradeOrderManager = tradeOrderManager;
        // CityGUI removed - now using command-based system
    }
    
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        Entity entity = event.getRightClicked();
        
        // Check if the entity is a Trade Commissioner
        if (tradeCommissionerManager.isTradeCommissioner(entity)) {
            handleTradeCommissionerInteraction(player, entity, event);
            return;
        }
        
        // Check if the entity is a command-based merchant (High-Level or Premium)
        MerchantManager merchantManager = plugin.getMerchantManager();
        if (merchantManager.isCommandBasedMerchant(entity)) {
            handleCommandBasedMerchantInteraction(player, entity, event);
            return;
        }
        
        // For other merchants (Low/Mid level), let them work normally
    }
    
    private void handleTradeCommissionerInteraction(Player player, Entity entity, PlayerInteractEntityEvent event) {
        
        // Cancel the event to prevent default villager GUI
        event.setCancelled(true);
        
        // Get the city for this Trade Commissioner
        String cityName = tradeCommissionerManager.getCommissionerCity(entity);
        if (cityName == null) {
            player.sendMessage(ChatColor.RED + "❌ Error: Could not identify Trade Commissioner's city!");
            plugin.getLogger().warning("Trade Commissioner interaction failed - no city found for entity: " + entity.getUniqueId());
            return;
        }
        
        // Check if player is near the warehouse
        if (!cityManager.isNearWarehouse(player, cityName)) {
            player.sendMessage(ChatColor.RED + "❌ You must be within 10 blocks of the " + cityName + " warehouse to trade!");
            return;
        }
        
        // Debug logging
        plugin.getLogger().info("Player " + player.getName() + " interacting with Trade Commissioner for " + cityName);
        
        // Open the trading interface
        openTradingInterface(player, cityName);
    }
    
    private void handleCommandBasedMerchantInteraction(Player player, Entity entity, PlayerInteractEntityEvent event) {
        // Cancel the event to prevent default villager GUI
        event.setCancelled(true);
        
        MerchantManager merchantManager = plugin.getMerchantManager();
        String merchantType = merchantManager.getMerchantType(entity);
        
        // Show command help message
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "🏪 " + entity.getCustomName());
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.WHITE + "Welcome! I use a special command-based trading system.");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "Available Commands:");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.AQUA + "/buy <item>" + ChatColor.GRAY + " - Purchase items");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.AQUA + "/sell <item> [qty]" + ChatColor.GRAY + " - Sell items");
        player.sendMessage(ChatColor.WHITE + "• " + ChatColor.AQUA + "/merchant help" + ChatColor.GRAY + " - View all available trades");
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "💡 Stay within 5 blocks of me to trade!");
        player.sendMessage(ChatColor.GRAY + "This system allows for higher-value transactions beyond the 99 Dinero limit.");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
    }
    
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryOpen(InventoryOpenEvent event) {
        // Prevent any merchant inventory from opening for Trade Commissioners
        if (event.getPlayer() instanceof Player) {
            Player player = (Player) event.getPlayer();
            
            // Check if there's a Trade Commissioner nearby that might have triggered this
            for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
                if (tradeCommissionerManager.isTradeCommissioner(entity)) {
                    // If a Trade Commissioner is nearby and a merchant inventory is opening, cancel it
                    if (event.getInventory().getHolder() == entity) {
                        event.setCancelled(true);
                        plugin.getLogger().info("Blocked merchant inventory for Trade Commissioner: " + entity.getCustomName());
                        return;
                    }
                }
            }
        }
    }
    
    /**
     * Open the trading interface for a player
     */
    private void openTradingInterface(Player player, String cityName) {
        // First, check if player has any completed orders to collect
        CompletableFuture<List<ItemStack>> collectionFuture = tradeOrderManager.collectOrders(player.getUniqueId());
        
        collectionFuture.thenAccept(collectedItems -> {
            // Give collected items to player (on main thread)
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!collectedItems.isEmpty()) {
                    for (ItemStack item : collectedItems) {
                        // Try to add to inventory, drop if full
                        if (player.getInventory().firstEmpty() != -1) {
                            player.getInventory().addItem(item);
                        } else {
                            player.getWorld().dropItemNaturally(player.getLocation(), item);
                            player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Items dropped at your feet.");
                        }
                    }
                    
                    player.sendMessage(ChatColor.GREEN + "📦 Collected " + collectedItems.size() + " completed orders!");
                }
                
                // Show command-based trading help instead of GUI
                showTradingCommands(player, cityName);
            });
        }).exceptionally(throwable -> {
            plugin.getLogger().severe("Error collecting orders for player " + player.getName() + ": " + throwable.getMessage());
            throwable.printStackTrace();
            
            // Still show commands even if collection failed
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                showTradingCommands(player, cityName);
            });
            
            return null;
        });
    }
    
    /**
     * Handle proximity check for warehouse access
     */
    public boolean checkWarehouseProximity(Player player, String cityName) {
        if (!cityManager.isNearWarehouse(player, cityName)) {
            player.sendMessage(ChatColor.RED + "❌ You must be within 10 blocks of the " + cityName + " warehouse!");
            player.sendMessage(ChatColor.YELLOW + "💡 Find the Trade Commissioner near the warehouse building.");
            return false;
        }
        return true;
    }
    
    /**
     * Send helpful messages to players
     */
    private void sendWelcomeMessage(Player player, String cityName) {
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "🏪 Welcome to " + ChatColor.WHITE + cityName + ChatColor.YELLOW + " Warehouse!");
        player.sendMessage(ChatColor.GRAY + "• Browse exports and imports");
        player.sendMessage(ChatColor.GRAY + "• Place inter-city trade orders");
        player.sendMessage(ChatColor.GRAY + "• Collect completed deliveries");
        
        // Show city specialization
        CityManager.City city = cityManager.getCity(cityName);
        if (city != null) {
            player.sendMessage(ChatColor.YELLOW + "Specialization: " + ChatColor.WHITE + city.getSpecialization());
        }
        
        // Show citizenship status
        if (city != null && city.isCitizen(player.getUniqueId())) {
            player.sendMessage(ChatColor.GREEN + "👑 You are a citizen! (10% discount applies)");
        } else {
            player.sendMessage(ChatColor.GRAY + "💡 Use /city join " + cityName.toLowerCase().replace(" ", "") + " to become a citizen");
        }
        
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════════");
    }
    
    /**
     * Show command-based trading help
     */
    private void showTradingCommands(Player player, String cityName) {
        player.sendMessage(ChatColor.GOLD + "═══ " + cityName + " Trade Commissioner ═══");
        player.sendMessage(ChatColor.YELLOW + "Welcome to " + cityName + "! Use these commands to trade:");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "/citytrade browse " + cityName + ChatColor.GRAY + " - View available items");
        player.sendMessage(ChatColor.GREEN + "/citytrade buy " + cityName + " <item> [qty]" + ChatColor.GRAY + " - Buy items locally");
        player.sendMessage(ChatColor.GREEN + "/citytrade sell " + cityName + " <item> [qty]" + ChatColor.GRAY + " - Sell items locally");
        player.sendMessage(ChatColor.GREEN + "/citytrade order <city> <item> [qty] [delivery]" + ChatColor.GRAY + " - Order from other cities");
        player.sendMessage(ChatColor.GREEN + "/citytrade orders" + ChatColor.GRAY + " - Check your pending orders");
        player.sendMessage("");
        player.sendMessage(ChatColor.AQUA + "💡 Type " + ChatColor.WHITE + "/citytrade help" + ChatColor.AQUA + " for more info!");
    }
}
