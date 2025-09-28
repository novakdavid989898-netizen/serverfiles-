package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class CityTradeCommandExecutor implements CommandExecutor {
    private final UniteAndDie plugin;
    private final CityManager cityManager;
    private final TradeOrderManager tradeOrderManager;
    private final DineroManager dineroManager;
    private final TradeCommissionerManager tradeCommissionerManager;
    
    public CityTradeCommandExecutor(UniteAndDie plugin, CityManager cityManager, 
                                   TradeOrderManager tradeOrderManager, DineroManager dineroManager,
                                   TradeCommissionerManager tradeCommissionerManager) {
        this.plugin = plugin;
        this.cityManager = cityManager;
        this.tradeOrderManager = tradeOrderManager;
        this.dineroManager = dineroManager;
        this.tradeCommissionerManager = tradeCommissionerManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            sendHelpMessage(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "help":
                sendHelpMessage(player);
                break;
            case "cities":
                handleCitiesCommand(player);
                break;
            case "browse":
                handleBrowseCommand(player, args);
                break;
            case "buy":
                handleBuyCommand(player, args);
                break;
            case "sell":
                handleSellCommand(player, args);
                break;
            case "order":
                handleOrderCommand(player, args);
                break;
            case "orders":
                handleOrdersCommand(player);
                break;
            case "collect":
                handleCollectCommand(player, args);
                break;
            case "cancel":
                handleCancelCommand(player, args);
                break;
            case "confirm":
                handleConfirmCommand(player);
                break;
            default:
                sendHelpMessage(player);
                break;
        }
        
        return true;
    }
    
    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.GOLD + "═══ Inter-City Trading Commands ═══");
        player.sendMessage(ChatColor.YELLOW + "/citytrade cities" + ChatColor.GRAY + " - List all cities");
        player.sendMessage(ChatColor.YELLOW + "/citytrade browse <city>" + ChatColor.GRAY + " - View city's items");
        player.sendMessage(ChatColor.YELLOW + "/citytrade buy <city> <item> [qty]" + ChatColor.GRAY + " - Buy from local city");
        player.sendMessage(ChatColor.YELLOW + "/citytrade sell <city> <item> [qty]" + ChatColor.GRAY + " - Sell to local city");
        player.sendMessage(ChatColor.YELLOW + "/citytrade order <city> <item> [qty] [delivery]" + ChatColor.GRAY + " - Order inter-city");
        player.sendMessage(ChatColor.YELLOW + "/citytrade orders" + ChatColor.GRAY + " - View your orders");
        player.sendMessage(ChatColor.YELLOW + "/citytrade collect <id>" + ChatColor.GRAY + " - Collect delivered order");
        player.sendMessage(ChatColor.YELLOW + "/citytrade cancel <id>" + ChatColor.GRAY + " - Cancel pending order");
        player.sendMessage(ChatColor.YELLOW + "/citytrade confirm" + ChatColor.GRAY + " - Confirm pending order");
        player.sendMessage("");
        player.sendMessage(ChatColor.AQUA + "Delivery Types: " + ChatColor.WHITE + "instant (+50%), standard (normal), bulk (-20%)");
        player.sendMessage(ChatColor.GRAY + "💡 You must be near a Trade Commissioner to trade!");
    }
    
    /**
     * List all available cities
     */
    private void handleCitiesCommand(Player player) {
        Collection<CityManager.City> cities = cityManager.getAllCities();
        
        if (cities.isEmpty()) {
            player.sendMessage(ChatColor.RED + "❌ No cities available!");
            return;
        }
        
        player.sendMessage(ChatColor.GOLD + "🏙️ Available Cities:");
        player.sendMessage("");
        
        for (CityManager.City city : cities) {
            boolean isCitizen = city.isCitizen(player.getUniqueId());
            ChatColor nameColor = isCitizen ? ChatColor.GREEN : ChatColor.YELLOW;
            
            player.sendMessage(nameColor + "🏙️ " + city.getName() + ChatColor.GRAY + " (" + city.getSpecialization() + ")");
            player.sendMessage(ChatColor.GRAY + "  Exports: " + ChatColor.WHITE + city.getExports().size() + 
                             ChatColor.GRAY + " items | Imports: " + ChatColor.WHITE + city.getImports().size() + " items");
            
            if (isCitizen) {
                player.sendMessage(ChatColor.GREEN + "  ⭐ You are a citizen! (10% discount)");
            }
            player.sendMessage("");
        }
        
        player.sendMessage(ChatColor.AQUA + "Use " + ChatColor.WHITE + "/citytrade browse <city>" + ChatColor.AQUA + " to view items!");
    }
    
    /**
     * Browse a specific city's items
     */
    private void handleBrowseCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade browse <city>");
            return;
        }
        
        String cityName = args[1];
        CityManager.City city = cityManager.getCity(cityName);
        
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City '" + cityName + "' not found!");
            return;
        }
        
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        
        player.sendMessage(ChatColor.GOLD + "🛒 " + cityName + " Trading Post");
        player.sendMessage(ChatColor.GRAY + "Specialization: " + ChatColor.YELLOW + city.getSpecialization());
        
        if (isCitizen) {
            player.sendMessage(ChatColor.GREEN + "⭐ Citizen Benefits: 10% discount on purchases, 10% bonus on sales");
        }
        
        player.sendMessage("");
        
        // Show exports (what city sells)
        if (!city.getExports().isEmpty()) {
            player.sendMessage(ChatColor.GREEN + "🛒 EXPORTS (City Sells):");
            for (CityManager.CityItem item : city.getExports().values()) {
                double price = item.getPrice();
                if (isCitizen) price *= 0.9; // Citizen discount
                
                ChatColor stockColor = item.getStockQuantity() > 10 ? ChatColor.GREEN : 
                                     item.getStockQuantity() > 0 ? ChatColor.YELLOW : ChatColor.RED;
                
                player.sendMessage(ChatColor.WHITE + "  • " + formatItemName(item.getItemName()) + 
                                 ChatColor.GRAY + " - " + ChatColor.YELLOW + (int)Math.ceil(price) + " Dinero" +
                                 stockColor + " (Stock: " + item.getStockQuantity() + ")");
            }
            player.sendMessage("");
        }
        
        // Show imports (what city buys)
        if (!city.getImports().isEmpty()) {
            player.sendMessage(ChatColor.BLUE + "💰 IMPORTS (City Buys):");
            for (CityManager.CityItem item : city.getImports().values()) {
                double price = item.getPrice();
                if (isCitizen) price *= 1.1; // Citizen bonus
                
                player.sendMessage(ChatColor.WHITE + "  • " + formatItemName(item.getItemName()) + 
                                 ChatColor.GRAY + " - " + ChatColor.YELLOW + (int)Math.ceil(price) + " Dinero");
            }
            player.sendMessage("");
        }
        
        player.sendMessage(ChatColor.AQUA + "💡 Use /citytrade buy/sell <city> <item> to trade locally");
        player.sendMessage(ChatColor.AQUA + "💡 Use /citytrade order <city> <item> for inter-city delivery");
    }
    
    /**
     * Buy items from a city (local trading only)
     */
    private void handleBuyCommand(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade buy <city> <item> [quantity]");
            return;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        int quantity = args.length > 3 ? parseQuantity(args[3]) : 1;
        
        if (quantity <= 0) {
            player.sendMessage(ChatColor.RED + "❌ Invalid quantity!");
            return;
        }
        
        // Check if player is near a Trade Commissioner for this city
        if (!isNearTradeCommissioner(player, cityName)) {
            player.sendMessage(ChatColor.RED + "❌ You must be near the " + cityName + " Trade Commissioner to trade!");
            return;
        }
        
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City '" + cityName + "' not found!");
            return;
        }
        
        CityManager.CityItem exportItem = city.getExports().get(itemName);
        if (exportItem == null) {
            player.sendMessage(ChatColor.RED + "❌ " + cityName + " doesn't sell " + formatItemName(itemName) + "!");
            return;
        }
        
        // Check stock
        if (exportItem.getStockQuantity() < quantity) {
            player.sendMessage(ChatColor.RED + "❌ Not enough stock! Available: " + exportItem.getStockQuantity());
            return;
        }
        
        // Calculate cost with citizen discount
        double basePrice = exportItem.getPrice();
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        if (isCitizen) basePrice *= 0.9;
        
        int totalCost = (int) Math.ceil(basePrice * quantity);
        
        // Check player balance
        int playerBalance = dineroManager.getBalance(player.getUniqueId()).join();
        if (playerBalance < totalCost) {
            player.sendMessage(ChatColor.RED + "❌ Not enough Dinero! Need: " + totalCost + ", Have: " + playerBalance);
            return;
        }
        
        // Process transaction
        CompletableFuture.allOf(
            dineroManager.removeBalance(player.getUniqueId(), totalCost),
            cityManager.removeStock(cityName, itemName, quantity)
        ).thenRun(() -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                // Give items to player
                Material material = parseMaterialFromItemName(itemName);
                ItemStack itemStack = new ItemStack(material, quantity);
                
                if (player.getInventory().firstEmpty() != -1) {
                    player.getInventory().addItem(itemStack);
                } else {
                    player.getWorld().dropItem(player.getLocation(), itemStack);
                    player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Items dropped at your feet.");
                }
                
                // Record purchase for dynamic pricing
                cityManager.recordPurchase(cityName, itemName, quantity);
                
                // Notify player
                player.sendMessage(ChatColor.GREEN + "✅ Purchase completed!");
                player.sendMessage(ChatColor.YELLOW + "Bought: " + ChatColor.WHITE + quantity + "x " + formatItemName(itemName));
                player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + totalCost + " Dinero" + 
                                  (isCitizen ? ChatColor.GREEN + " (Citizen Discount!)" : ""));
            });
        }).exceptionally(throwable -> {
            player.sendMessage(ChatColor.RED + "❌ Transaction failed! Please try again.");
            return null;
        });
    }
    
    /**
     * Sell items to a city (local trading only)
     */
    private void handleSellCommand(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade sell <city> <item> [quantity]");
            return;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        int quantity = args.length > 3 ? parseQuantity(args[3]) : 1;
        
        if (quantity <= 0) {
            player.sendMessage(ChatColor.RED + "❌ Invalid quantity!");
            return;
        }
        
        // Check if player is near a Trade Commissioner for this city
        if (!isNearTradeCommissioner(player, cityName)) {
            player.sendMessage(ChatColor.RED + "❌ You must be near the " + cityName + " Trade Commissioner to trade!");
            return;
        }
        
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City '" + cityName + "' not found!");
            return;
        }
        
        CityManager.CityItem importItem = city.getImports().get(itemName);
        if (importItem == null) {
            player.sendMessage(ChatColor.RED + "❌ " + cityName + " doesn't buy " + formatItemName(itemName) + "!");
            return;
        }
        
        // Check if player has the items
        Material material = parseMaterialFromItemName(itemName);
        if (!hasPlayerItems(player, material, quantity)) {
            player.sendMessage(ChatColor.RED + "❌ You don't have enough " + formatItemName(itemName) + "!");
            return;
        }
        
        // Calculate payment with citizen bonus
        double basePrice = importItem.getPrice();
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        if (isCitizen) basePrice *= 1.1;
        
        int totalPayment = (int) Math.ceil(basePrice * quantity);
        
        // Process transaction
        if (!removePlayerItems(player, material, quantity)) {
            player.sendMessage(ChatColor.RED + "❌ Failed to remove items from inventory!");
            return;
        }
        
        CompletableFuture.allOf(
            dineroManager.addBalance(player.getUniqueId(), totalPayment),
            cityManager.addStock(cityName, itemName, quantity)
        ).thenRun(() -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                // Record sale for dynamic pricing
                cityManager.recordSale(cityName, itemName, quantity);
                
                // Notify player
                player.sendMessage(ChatColor.GREEN + "✅ Sale completed!");
                player.sendMessage(ChatColor.YELLOW + "Sold: " + ChatColor.WHITE + quantity + "x " + formatItemName(itemName));
                player.sendMessage(ChatColor.YELLOW + "Payment: " + ChatColor.WHITE + totalPayment + " Dinero" + 
                                  (isCitizen ? ChatColor.GREEN + " (Citizen Bonus!)" : ""));
            });
        });
    }
    
    /**
     * Place an inter-city delivery order
     */
    private void handleOrderCommand(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade order <city> <item> [quantity] [delivery_type]");
            player.sendMessage(ChatColor.GRAY + "Delivery types: instant, standard, bulk");
            return;
        }
        
        String fromCity = args[1];
        String itemName = args[2];
        int quantity = args.length > 3 ? parseQuantity(args[3]) : 1;
        String deliveryTypeStr = args.length > 4 ? args[4] : "standard";
        
        if (quantity <= 0) {
            player.sendMessage(ChatColor.RED + "❌ Invalid quantity!");
            return;
        }
        
        // Parse delivery type
        TradeOrderManager.DeliveryType deliveryType;
        try {
            deliveryType = TradeOrderManager.DeliveryType.valueOf(deliveryTypeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "❌ Invalid delivery type! Use: instant, standard, or bulk");
            return;
        }
        
        // Find player's current city (where they are)
        String currentCity = getCurrentPlayerCity(player);
        if (currentCity == null) {
            player.sendMessage(ChatColor.RED + "❌ You must be near a Trade Commissioner to place orders!");
            return;
        }
        
        if (fromCity.equals(currentCity)) {
            player.sendMessage(ChatColor.RED + "❌ Use /citytrade buy for local purchases!");
            return;
        }
        
        // Show order confirmation
        CityManager.City city = cityManager.getCity(fromCity);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City '" + fromCity + "' not found!");
            return;
        }
        
        CityManager.CityItem item = city.getExports().get(itemName);
        if (item == null) {
            player.sendMessage(ChatColor.RED + "❌ " + fromCity + " doesn't sell " + formatItemName(itemName) + "!");
            return;
        }
        
        double basePrice = item.getPrice() * quantity;
        int totalCost = (int) Math.ceil(basePrice * deliveryType.getPriceMultiplier());
        
        player.sendMessage(ChatColor.GOLD + "📦 Order Confirmation:");
        player.sendMessage(ChatColor.YELLOW + "Item: " + ChatColor.WHITE + quantity + "x " + formatItemName(itemName));
        player.sendMessage(ChatColor.YELLOW + "From: " + ChatColor.WHITE + fromCity + " → " + currentCity);
        player.sendMessage(ChatColor.YELLOW + "Delivery: " + ChatColor.WHITE + deliveryType.name().toLowerCase() + 
                          ChatColor.GRAY + " (" + getDeliveryDescription(deliveryType) + ")");
        player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + totalCost + " Dinero");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "Use " + ChatColor.WHITE + "/citytrade confirm" + ChatColor.GREEN + " to place this order!");
        
        // Store pending order for confirmation
        storePendingOrder(player, fromCity, currentCity, itemName, quantity, deliveryType, totalCost);
    }
    
    /**
     * View player's orders
     */
    private void handleOrdersCommand(Player player) {
        tradeOrderManager.getPlayerOrders(player.getUniqueId()).thenAccept(orders -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (orders.isEmpty()) {
                    player.sendMessage(ChatColor.GRAY + "📦 You have no orders.");
                    return;
                }
                
                player.sendMessage(ChatColor.GOLD + "📦 Your Trade Orders (" + orders.size() + "):");
                player.sendMessage("");
                
                for (TradeOrderManager.TradeOrder order : orders) {
                    ChatColor statusColor;
                    String statusText;
                    
                    if (order.isReady() && !order.isCollected()) {
                        statusColor = ChatColor.GREEN;
                        statusText = "Ready for Collection";
                    } else if (order.isCollected()) {
                        statusColor = ChatColor.GRAY;
                        statusText = "Collected";
                    } else {
                        statusColor = ChatColor.YELLOW;
                        statusText = "In Transit";
                    }
                    
                    player.sendMessage(statusColor + "[" + order.getId() + "] " + ChatColor.WHITE + 
                                     order.getQuantity() + "x " + formatItemName(order.getItemName()));
                    player.sendMessage(ChatColor.GRAY + "  Route: " + order.getFromCity() + " → " + order.getToCity());
                    player.sendMessage(ChatColor.GRAY + "  Status: " + statusColor + statusText);
                    
                    if (order.isReady() && !order.isCollected()) {
                        player.sendMessage(ChatColor.GREEN + "  💡 Use /citytrade collect " + order.getId());
                    }
                    player.sendMessage("");
                }
            });
        });
    }
    
    /**
     * Collect a delivered order
     */
    private void handleCollectCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade collect <order_id>");
            return;
        }
        
        int orderId;
        try {
            orderId = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "❌ Invalid order ID!");
            return;
        }
        
        tradeOrderManager.collectOrderById(player.getUniqueId(), orderId).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "✅ Order #" + orderId + " collected successfully!");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to collect order! Order not found or not ready.");
                }
            });
        });
    }
    
    /**
     * Cancel a pending order
     */
    private void handleCancelCommand(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /citytrade cancel <order_id>");
            return;
        }
        
        int orderId;
        try {
            orderId = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "❌ Invalid order ID!");
            return;
        }
        
        // TODO: Implement order cancellation
        player.sendMessage(ChatColor.YELLOW + "⚠️ Order cancellation coming soon!");
    }
    
    // ===== HELPER METHODS =====
    
    private String formatItemName(String itemName) {
        // Convert "wheat_64x" to "Wheat (64x)"
        if (itemName.contains("_")) {
            String[] parts = itemName.split("_");
            String name = parts[0];
            name = name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
            
            if (parts.length > 1 && parts[parts.length - 1].endsWith("x")) {
                name += " (" + parts[parts.length - 1] + ")";
            }
            
            return name;
        }
        
        return itemName.substring(0, 1).toUpperCase() + itemName.substring(1).toLowerCase();
    }
    
    private int parseQuantity(String str) {
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
    
    private boolean isNearTradeCommissioner(Player player, String cityName) {
        // Check if player is within 10 blocks of a Trade Commissioner for this city
        return tradeCommissionerManager.isNearCommissioner(player, cityName);
    }
    
    private String getCurrentPlayerCity(Player player) {
        // Find which city the player is currently near
        for (CityManager.City city : cityManager.getAllCities()) {
            if (isNearTradeCommissioner(player, city.getName())) {
                return city.getName();
            }
        }
        return null;
    }
    
    private Material parseMaterialFromItemName(String itemName) {
        String materialName = itemName.contains("_") ? itemName.split("_")[0] : itemName;
        
        switch (materialName.toLowerCase()) {
            case "wheat": return Material.WHEAT;
            case "bread": return Material.BREAD;
            case "carrot": return Material.CARROT;
            case "potato": return Material.POTATO;
            case "coal": return Material.COAL;
            case "ironingot": return Material.IRON_INGOT;
            case "goldingot": return Material.GOLD_INGOT;
            case "stone": return Material.STONE;
            case "oaklog": return Material.OAK_LOG;
            case "cod": return Material.COD;
            case "salmon": return Material.SALMON;
            case "kelp": return Material.KELP;
            case "prismarine": return Material.PRISMARINE;
            case "ironpickaxe": return Material.IRON_PICKAXE;
            case "ironsword": return Material.IRON_SWORD;
            case "ironaxe": return Material.IRON_AXE;
            default:
                try {
                    return Material.valueOf(materialName.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return Material.PAPER;
                }
        }
    }
    
    private boolean hasPlayerItems(Player player, Material material, int amount) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
                if (count >= amount) return true;
            }
        }
        return false;
    }
    
    private boolean removePlayerItems(Player player, Material material, int amount) {
        int remaining = amount;
        
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == material) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    player.getInventory().setItem(i, null);
                    remaining -= stackAmount;
                } else {
                    item.setAmount(stackAmount - remaining);
                    remaining = 0;
                }
            }
        }
        
        return remaining == 0;
    }
    
    private String getDeliveryDescription(TradeOrderManager.DeliveryType type) {
        switch (type) {
            case INSTANT: return "+50% cost, immediate";
            case STANDARD: return "normal cost, 5 min";
            case BULK: return "-20% cost, 15 min";
            default: return "unknown";
        }
    }
    
    // Simple pending order storage (in-memory for now)
    private final Map<UUID, PendingOrder> pendingOrders = new HashMap<>();
    
    private static class PendingOrder {
        final String fromCity, toCity, itemName;
        final int quantity, totalCost;
        final TradeOrderManager.DeliveryType deliveryType;
        
        PendingOrder(String fromCity, String toCity, String itemName, int quantity, 
                    TradeOrderManager.DeliveryType deliveryType, int totalCost) {
            this.fromCity = fromCity;
            this.toCity = toCity;
            this.itemName = itemName;
            this.quantity = quantity;
            this.deliveryType = deliveryType;
            this.totalCost = totalCost;
        }
    }
    
    private void storePendingOrder(Player player, String fromCity, String toCity, String itemName, 
                                 int quantity, TradeOrderManager.DeliveryType deliveryType, int totalCost) {
        pendingOrders.put(player.getUniqueId(), new PendingOrder(fromCity, toCity, itemName, quantity, deliveryType, totalCost));
    }
    
    /**
     * Confirm a pending order
     */
    private void handleConfirmCommand(Player player) {
        PendingOrder pendingOrder = pendingOrders.get(player.getUniqueId());
        
        if (pendingOrder == null) {
            player.sendMessage(ChatColor.RED + "❌ No pending order to confirm! Use /citytrade order first.");
            return;
        }
        
        // Check if player has enough balance
        int playerBalance = dineroManager.getBalance(player.getUniqueId()).join();
        if (playerBalance < pendingOrder.totalCost) {
            player.sendMessage(ChatColor.RED + "❌ Not enough Dinero! Need: " + pendingOrder.totalCost + ", Have: " + playerBalance);
            return;
        }
        
        // Check if city still has stock
        CityManager.City city = cityManager.getCity(pendingOrder.fromCity);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ Source city no longer exists!");
            pendingOrders.remove(player.getUniqueId());
            return;
        }
        
        CityManager.CityItem item = city.getExports().get(pendingOrder.itemName);
        if (item == null || item.getStockQuantity() < pendingOrder.quantity) {
            player.sendMessage(ChatColor.RED + "❌ Item no longer available or insufficient stock!");
            pendingOrders.remove(player.getUniqueId());
            return;
        }
        
        // Place the order with detailed error reporting
        tradeOrderManager.placeOrderWithResult(player.getUniqueId(), pendingOrder.fromCity, pendingOrder.toCity, 
                                             pendingOrder.itemName, pendingOrder.quantity, pendingOrder.deliveryType)
                .thenAccept(result -> {
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (result.equals("SUCCESS")) {
                            player.sendMessage(ChatColor.GREEN + "✅ Order confirmed and placed!");
                            player.sendMessage(ChatColor.YELLOW + "📦 " + pendingOrder.quantity + "x " + 
                                             formatItemName(pendingOrder.itemName) + " ordered from " + pendingOrder.fromCity);
                            player.sendMessage(ChatColor.GRAY + "Use /citytrade orders to track your order.");
                            
                            pendingOrders.remove(player.getUniqueId());
                        } else {
                            // Show specific error message
                            if (result.startsWith("ERROR: ")) {
                                player.sendMessage(ChatColor.RED + "❌ " + result.substring(7)); // Remove "ERROR: " prefix
                            } else {
                                player.sendMessage(ChatColor.RED + "❌ Failed to place order! Please try again.");
                            }
                            pendingOrders.remove(player.getUniqueId()); // Clear pending order on failure
                        }
                    });
                });
    }
}
