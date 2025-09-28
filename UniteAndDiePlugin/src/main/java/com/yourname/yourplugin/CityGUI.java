package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class CityGUI implements Listener {
    private final UniteAndDie plugin;
    private final CityManager cityManager;
    private final TradeOrderManager tradeOrderManager;
    private final DineroManager dineroManager;
    
    // Track open GUIs
    private final Map<UUID, String> openTradeMenus = new HashMap<>(); // Player UUID -> City Name
    private final Map<UUID, String> openCityBrowser = new HashMap<>(); // Player UUID -> Current City
    
    public CityGUI(UniteAndDie plugin, CityManager cityManager, TradeOrderManager tradeOrderManager, DineroManager dineroManager) {
        this.plugin = plugin;
        this.cityManager = cityManager;
        this.tradeOrderManager = tradeOrderManager;
        this.dineroManager = dineroManager;
    }
    
    /**
     * Open the main city trade menu
     */
    public void openCityTradeMenu(Player player, String cityName) {
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City not found: " + cityName);
            return;
        }
        
        // Create inventory
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.GOLD + cityName + " Warehouse");
        
        // Track this GUI
        openTradeMenus.put(player.getUniqueId(), cityName);
        
        // Fill the inventory
        populateCityTradeMenu(inv, city, player);
        
        // Open for player
        player.openInventory(inv);
    }
    
    /**
     * Populate the city trade menu
     */
    private void populateCityTradeMenu(Inventory inv, CityManager.City city, Player player) {
        // Clear inventory
        inv.clear();
        
        // Header info
        ItemStack header = new ItemStack(Material.EMERALD_BLOCK);
        ItemMeta headerMeta = header.getItemMeta();
        headerMeta.setDisplayName(ChatColor.GOLD + city.getName() + " Warehouse");
        List<String> headerLore = new ArrayList<>();
        headerLore.add(ChatColor.YELLOW + "Specialization: " + ChatColor.WHITE + city.getSpecialization());
        headerLore.add("");
        
        // Show citizenship status
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        if (isCitizen) {
            headerLore.add(ChatColor.GREEN + "👑 You are a citizen!");
            headerLore.add(ChatColor.GREEN + "10% discount on all trades");
        } else {
            headerLore.add(ChatColor.GRAY + "Not a citizen");
            headerLore.add(ChatColor.GRAY + "Use /city join to become one");
        }
        
        headerLore.add("");
        headerLore.add(ChatColor.YELLOW + "Your Balance: " + ChatColor.WHITE + dineroManager.getBalance(player.getUniqueId()) + " Dinero");
        headerMeta.setLore(headerLore);
        header.setItemMeta(headerMeta);
        inv.setItem(4, header);
        
        // Exports section (what this city sells)
        ItemStack exportsHeader = new ItemStack(Material.CHEST);
        ItemMeta exportsMeta = exportsHeader.getItemMeta();
        exportsMeta.setDisplayName(ChatColor.GREEN + "🚚 EXPORTS (We Sell)");
        List<String> exportsLore = new ArrayList<>();
        exportsLore.add(ChatColor.GRAY + "Items this city produces");
        exportsLore.add(ChatColor.GRAY + "Click an item to purchase");
        exportsMeta.setLore(exportsLore);
        exportsHeader.setItemMeta(exportsMeta);
        inv.setItem(18, exportsHeader);
        
        // Add export items
        int exportSlot = 19;
        for (CityManager.CityItem export : city.getExports().values()) {
            if (exportSlot >= 27) break; // Don't overflow
            
            ItemStack exportItem = createTradeItemStack(export, "export", isCitizen);
            inv.setItem(exportSlot, exportItem);
            exportSlot++;
        }
        
        // Imports section (what this city buys)
        ItemStack importsHeader = new ItemStack(Material.HOPPER);
        ItemMeta importsMeta = importsHeader.getItemMeta();
        importsMeta.setDisplayName(ChatColor.BLUE + "📦 IMPORTS (We Buy)");
        List<String> importsLore = new ArrayList<>();
        importsLore.add(ChatColor.GRAY + "Items this city needs");
        importsLore.add(ChatColor.GRAY + "Click an item to sell");
        importsMeta.setLore(importsLore);
        importsHeader.setItemMeta(importsMeta);
        inv.setItem(27, importsHeader);
        
        // Add import items
        int importSlot = 28;
        for (CityManager.CityItem import_ : city.getImports().values()) {
            if (importSlot >= 36) break; // Don't overflow
            
            ItemStack importItem = createTradeItemStack(import_, "import", isCitizen);
            inv.setItem(importSlot, importItem);
            importSlot++;
        }
        
        // Inter-city trading section
        ItemStack interCityHeader = new ItemStack(Material.COMPASS);
        ItemMeta interCityMeta = interCityHeader.getItemMeta();
        interCityMeta.setDisplayName(ChatColor.YELLOW + "🌍 INTER-CITY TRADES");
        List<String> interCityLore = new ArrayList<>();
        interCityLore.add(ChatColor.GRAY + "Browse other cities");
        interCityLore.add(ChatColor.GRAY + "Place trade orders");
        interCityLore.add(ChatColor.GREEN + "Click to browse!");
        interCityMeta.setLore(interCityLore);
        interCityHeader.setItemMeta(interCityMeta);
        inv.setItem(40, interCityHeader);
        
        // My orders section
        ItemStack ordersHeader = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta ordersMeta = ordersHeader.getItemMeta();
        ordersMeta.setDisplayName(ChatColor.AQUA + "📋 MY ORDERS");
        List<String> ordersLore = new ArrayList<>();
        ordersLore.add(ChatColor.GRAY + "View your pending orders");
        ordersLore.add(ChatColor.GRAY + "Track delivery status");
        ordersLore.add(ChatColor.GREEN + "Click to view!");
        ordersMeta.setLore(ordersLore);
        ordersHeader.setItemMeta(ordersMeta);
        inv.setItem(42, ordersHeader);
        
        // Close button
        ItemStack closeButton = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        closeMeta.setDisplayName(ChatColor.RED + "❌ Close");
        closeButton.setItemMeta(closeMeta);
        inv.setItem(49, closeButton);
    }
    
    /**
     * Create an ItemStack for a trade item
     */
    private ItemStack createTradeItemStack(CityManager.CityItem cityItem, String tradeType, boolean isCitizen) {
        // Parse material from item name
        Material material = parseMaterialFromItemName(cityItem.getItemName());
        ItemStack item = new ItemStack(material);
        
        ItemMeta meta = item.getItemMeta();
        
        // Set display name
        String displayName = formatItemDisplayName(cityItem.getItemName());
        if ("export".equals(tradeType)) {
            meta.setDisplayName(ChatColor.GREEN + "🛒 " + displayName);
        } else {
            meta.setDisplayName(ChatColor.BLUE + "💰 " + displayName);
        }
        
        // Set lore
        List<String> lore = new ArrayList<>();
        
        // Calculate price with citizen benefits
        double price = cityItem.getPrice();
        
        if (isCitizen && "export".equals(tradeType)) {
            price *= 0.9; // 10% citizen discount
            lore.add(ChatColor.GREEN + "Price: " + ChatColor.WHITE + (int)Math.ceil(price) + " Dinero " + 
                    ChatColor.GOLD + "★ " + ChatColor.GREEN + "Citizen Discount!");
            lore.add(ChatColor.GRAY + "Original: " + ChatColor.STRIKETHROUGH + (int)Math.ceil(cityItem.getPrice()) + " Dinero");
        } else if ("export".equals(tradeType)) {
            lore.add(ChatColor.YELLOW + "Price: " + ChatColor.WHITE + (int)Math.ceil(price) + " Dinero");
            if (!isCitizen) {
                lore.add(ChatColor.GRAY + "💡 Join this city for 10% discount!");
            }
        } else {
            // Import (selling to city)
            if (isCitizen) {
                price *= 1.1; // 10% citizen bonus
                lore.add(ChatColor.GREEN + "Payment: " + ChatColor.WHITE + (int)Math.ceil(price) + " Dinero " + 
                        ChatColor.GOLD + "★ " + ChatColor.GREEN + "Citizen Bonus!");
                lore.add(ChatColor.GRAY + "Base: " + ChatColor.STRIKETHROUGH + (int)Math.ceil(cityItem.getPrice()) + " Dinero");
            } else {
                lore.add(ChatColor.YELLOW + "Payment: " + ChatColor.WHITE + (int)Math.ceil(price) + " Dinero");
                lore.add(ChatColor.GRAY + "💡 Join this city for 10% bonus!");
            }
        }
        
        if ("export".equals(tradeType)) {
            lore.add(ChatColor.GRAY + "Stock: " + cityItem.getStockQuantity());
            
            // Add market trend information
            // Note: We'd need city name here, but for now show generic trend info
            lore.add("");
            lore.add(ChatColor.AQUA + "📊 Market Info:");
            lore.add(ChatColor.GRAY + "Base Price: " + (int)Math.ceil(cityItem.getPrice() / 1.1) + " Dinero");
            lore.add(ChatColor.YELLOW + "💡 Prices change based on demand!");
            lore.add("");
            lore.add(ChatColor.GREEN + "Left-click: Buy 1");
            lore.add(ChatColor.GREEN + "Right-click: Buy 5");
            lore.add(ChatColor.GREEN + "Shift+click: Buy 10");
        } else {
            lore.add(ChatColor.GRAY + "We are buying this item");
            lore.add("");
            lore.add(ChatColor.AQUA + "📊 Market Info:");
            lore.add(ChatColor.GRAY + "Base Price: " + (int)Math.ceil(cityItem.getPrice() / 0.9) + " Dinero");
            lore.add(ChatColor.YELLOW + "💡 Prices change based on supply!");
            lore.add("");
            lore.add(ChatColor.BLUE + "Left-click: Sell 1");
            lore.add(ChatColor.BLUE + "Right-click: Sell 5");
            lore.add(ChatColor.BLUE + "Shift+click: Sell 10");
        }
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Parse Material from item name
     */
    private Material parseMaterialFromItemName(String itemName) {
        // Handle bulk items (e.g., "wheat_64x")
        String materialName = itemName;
        
        if (itemName.contains("_")) {
            String[] parts = itemName.split("_");
            materialName = parts[0];
        }
        
        // Convert to Material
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
            case "enchantedbook": return Material.ENCHANTED_BOOK;
            default:
                try {
                    return Material.valueOf(materialName.toUpperCase());
                } catch (IllegalArgumentException e) {
                    return Material.PAPER; // Fallback
                }
        }
    }
    
    /**
     * Format item display name
     */
    private String formatItemDisplayName(String itemName) {
        // Convert "wheat_64x" to "Wheat (64x)"
        if (itemName.contains("_")) {
            String[] parts = itemName.split("_");
            String name = parts[0];
            
            // Capitalize first letter
            name = name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
            
            // Add quantity if present
            if (parts.length > 1 && parts[parts.length - 1].endsWith("x")) {
                name += " (" + parts[parts.length - 1] + ")";
            }
            
            return name;
        }
        
        // Simple capitalization
        return itemName.substring(0, 1).toUpperCase() + itemName.substring(1).toLowerCase();
    }
    
    /**
     * Handle inventory clicks
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        
        Player player = (Player) event.getWhoClicked();
        UUID playerUuid = player.getUniqueId();
        
        // Check if this is a city trade menu
        String cityName = openTradeMenus.get(playerUuid);
        if (cityName == null) return;
        
        event.setCancelled(true); // Cancel all clicks in our GUI
        
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) return;
        
        // Handle different button clicks
        if (clickedItem.getType() == Material.BARRIER) {
            // Close button
            player.closeInventory();
            return;
        }
        
        if (clickedItem.getType() == Material.COMPASS) {
            // Inter-city trading
            openInterCityBrowser(player, cityName);
            return;
        }
        
        if (clickedItem.getType() == Material.WRITABLE_BOOK) {
            // My orders
            showPlayerOrders(player);
            return;
        }
        
        if (clickedItem.getType() == Material.EMERALD_BLOCK) {
            // City selection in inter-city browser
            String targetCityName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName()).replace("🏙️ ", "");
            String currentCity = openCityBrowser.get(playerUuid);
            if (currentCity != null) {
                openInterCityItemBrowser(player, currentCity, targetCityName);
                return;
            }
        }
        
        // Handle inter-city item clicks (📦 prefix)
        String itemDisplayName = clickedItem.getItemMeta().getDisplayName();
        if (itemDisplayName.startsWith(ChatColor.GREEN + "📦")) {
            InterCityContext context = interCityContext.get(playerUuid);
            if (context != null) {
                String itemName = extractItemNameFromDisplay(itemDisplayName);
                // Default to quantity 1, but allow different click types
                int quantity = 1;
                switch (event.getClick()) {
                    case RIGHT:
                        quantity = 5;
                        break;
                    case SHIFT_LEFT:
                    case SHIFT_RIGHT:
                        quantity = 10;
                        break;
                }
                openDeliveryTierSelection(player, context.targetCity, context.currentCity, itemName, quantity);
                return;
            }
        }
        
        // Handle delivery tier selection
        if (itemDisplayName.contains("DELIVERY")) {
            InterCityContext context = interCityContext.get(playerUuid);
            if (context != null && context.itemName != null) {
                TradeOrderManager.DeliveryType deliveryType;
                if (itemDisplayName.contains("INSTANT")) {
                    deliveryType = TradeOrderManager.DeliveryType.INSTANT;
                } else if (itemDisplayName.contains("BULK")) {
                    deliveryType = TradeOrderManager.DeliveryType.BULK;
                } else {
                    deliveryType = TradeOrderManager.DeliveryType.STANDARD;
                }
                
                // Place the order
                tradeOrderManager.placeOrder(playerUuid, context.targetCity, context.currentCity, 
                                           context.itemName, context.quantity, deliveryType)
                    .thenAccept(success -> {
                        plugin.getServer().getScheduler().runTask(plugin, () -> {
                            if (success) {
                                player.sendMessage(ChatColor.GREEN + "✅ Order placed successfully!");
                                player.sendMessage(ChatColor.YELLOW + "📦 " + context.quantity + "x " + 
                                                 formatItemDisplayName(context.itemName) + " ordered from " + context.targetCity);
                                player.sendMessage(ChatColor.GRAY + "Delivery: " + deliveryType.name().toLowerCase());
                            } else {
                                player.sendMessage(ChatColor.RED + "❌ Order failed! Check your balance and stock availability.");
                            }
                            player.closeInventory();
                        });
                    });
                return;
            }
        }
        
        // Handle back buttons
        if (clickedItem.getType() == Material.ARROW) {
            InterCityContext context = interCityContext.get(playerUuid);
            if (context != null) {
                if (context.itemName != null) {
                    // Back from delivery selection to item browser
                    openInterCityItemBrowser(player, context.currentCity, context.targetCity);
                } else {
                    // Back from item browser to city browser
                    openInterCityBrowser(player, context.currentCity);
                }
                return;
            }
        }
        
        // Handle order history GUI
        if (orderHistoryMenus.containsKey(playerUuid)) {
            if (clickedItem.getType() == Material.COMPASS && itemDisplayName.contains("Refresh")) {
                // Refresh orders
                showPlayerOrders(player);
                return;
            } else if (clickedItem.getType() == Material.LIME_SHULKER_BOX) {
                // Collect ready order
                handleOrderCollection(player, clickedItem);
                return;
            }
        }
        
        // Handle trade item clicks
        if (itemDisplayName.startsWith(ChatColor.GREEN + "🛒") || itemDisplayName.startsWith(ChatColor.BLUE + "💰")) {
            handleTradeItemClick(player, cityName, clickedItem, event.getClick());
        }
    }
    
    /**
     * Handle trade item clicks
     */
    private void handleTradeItemClick(Player player, String cityName, ItemStack clickedItem, org.bukkit.event.inventory.ClickType clickType) {
        // Extract item information from the clicked item
        String displayName = clickedItem.getItemMeta().getDisplayName();
        boolean isExport = displayName.startsWith(ChatColor.GREEN + "🛒");
        
        // Extract item name from display name
        String itemName = extractItemNameFromDisplay(displayName);
        if (itemName == null) {
            player.sendMessage(ChatColor.RED + "❌ Could not identify item!");
            return;
        }
        
        // Determine quantity based on click type
        int quantity = 1;
        switch (clickType) {
            case RIGHT:
                quantity = 5;
                break;
            case SHIFT_LEFT:
            case SHIFT_RIGHT:
                quantity = 10;
                break;
            default:
                quantity = 1;
                break;
        }
        
        if (isExport) {
            // Player buying from city (export)
            handleExportTrade(player, cityName, itemName, quantity);
        } else {
            // Player selling to city (import)
            handleImportTrade(player, cityName, itemName, quantity);
        }
    }
    
    /**
     * Extract item name from display name
     */
    private String extractItemNameFromDisplay(String displayName) {
        // Remove color codes and prefixes
        String clean = ChatColor.stripColor(displayName);
        clean = clean.replace("🛒 ", "").replace("💰 ", "");
        
        // Convert back to internal format
        clean = clean.toLowerCase().replace(" ", "").replace("(", "_").replace(")", "");
        
        return clean;
    }
    
    /**
     * Handle buying from city (export trading)
     */
    private void handleExportTrade(Player player, String cityName, String itemName, int quantity) {
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City not found!");
            return;
        }
        
        CityManager.CityItem exportItem = city.getExports().get(itemName);
        if (exportItem == null) {
            player.sendMessage(ChatColor.RED + "❌ This city doesn't sell " + itemName + "!");
            return;
        }
        
        // Check stock
        if (exportItem.getStockQuantity() < quantity) {
            player.sendMessage(ChatColor.RED + "❌ Not enough stock! Available: " + exportItem.getStockQuantity());
            return;
        }
        
        // Calculate cost (with citizenship discount)
        double basePrice = exportItem.getPrice();
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        if (isCitizen) {
            basePrice *= 0.9; // 10% discount for citizens
        }
        
        int totalCost = (int) Math.ceil(basePrice * quantity);
        
        // Check player balance
        int playerBalance = dineroManager.getBalance(player.getUniqueId()).join();
        if (playerBalance < totalCost) {
            player.sendMessage(ChatColor.RED + "❌ Not enough Dinero! Need: " + totalCost + ", Have: " + playerBalance);
            return;
        }
        
        // Process transaction
        if (!dineroManager.removeBalance(player.getUniqueId(), totalCost).join()) {
            player.sendMessage(ChatColor.RED + "❌ Payment failed!");
            return;
        }
        
        if (!cityManager.removeStock(cityName, itemName, quantity).join()) {
            // Refund on failure
            dineroManager.addBalance(player.getUniqueId(), totalCost);
            player.sendMessage(ChatColor.RED + "❌ Stock removal failed!");
            return;
        }
        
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
        player.sendMessage(ChatColor.YELLOW + "Bought: " + ChatColor.WHITE + quantity + "x " + formatItemDisplayName(itemName));
        player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + totalCost + " Dinero" + 
                          (isCitizen ? ChatColor.GREEN + " (Citizen Discount!)" : ""));
        
        // Refresh GUI
        openCityTradeMenu(player, cityName);
    }
    
    /**
     * Open inter-city browser
     */
    private void openInterCityBrowser(Player player, String currentCity) {
        // Create inventory for city selection
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_BLUE + "🌍 Inter-City Trading");
        
        // Header
        ItemStack header = new ItemStack(Material.COMPASS);
        ItemMeta headerMeta = header.getItemMeta();
        headerMeta.setDisplayName(ChatColor.GOLD + "🌍 Select Destination City");
        List<String> headerLore = new ArrayList<>();
        headerLore.add(ChatColor.GRAY + "Choose where to order items from");
        headerLore.add(ChatColor.YELLOW + "Current City: " + ChatColor.WHITE + currentCity);
        headerMeta.setLore(headerLore);
        header.setItemMeta(headerMeta);
        inv.setItem(4, header);
        
        // Add available cities
        int slot = 19;
        for (CityManager.City city : cityManager.getAllCities()) {
            if (city.getName().equals(currentCity)) continue; // Skip current city
            
            ItemStack cityItem = new ItemStack(Material.EMERALD_BLOCK);
            ItemMeta cityMeta = cityItem.getItemMeta();
            cityMeta.setDisplayName(ChatColor.GREEN + "🏙️ " + city.getName());
            
            List<String> cityLore = new ArrayList<>();
            cityLore.add(ChatColor.GRAY + "Specialization: " + ChatColor.YELLOW + city.getSpecialization());
            cityLore.add(ChatColor.GRAY + "Available Items: " + ChatColor.WHITE + city.getExports().size());
            cityLore.add("");
            cityLore.add(ChatColor.GREEN + "Click to browse items!");
            
            cityMeta.setLore(cityLore);
            cityItem.setItemMeta(cityMeta);
            inv.setItem(slot, cityItem);
            slot++;
            
            if (slot >= 35) break; // Don't overflow
        }
        
        // Close button
        ItemStack closeButton = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        closeMeta.setDisplayName(ChatColor.RED + "❌ Close");
        closeButton.setItemMeta(closeMeta);
        inv.setItem(49, closeButton);
        
        // Track this as city browser
        openCityBrowser.put(player.getUniqueId(), currentCity);
        player.openInventory(inv);
    }
    
    /**
     * Open inter-city item browser for a specific target city
     */
    private void openInterCityItemBrowser(Player player, String currentCity, String targetCity) {
        CityManager.City city = cityManager.getCity(targetCity);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ Target city not found!");
            return;
        }
        
        // Create inventory for item selection
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_GREEN + "🛒 " + targetCity + " Items");
        
        // Header
        ItemStack header = new ItemStack(Material.ENDER_CHEST);
        ItemMeta headerMeta = header.getItemMeta();
        headerMeta.setDisplayName(ChatColor.GOLD + "🛒 Order from " + targetCity);
        List<String> headerLore = new ArrayList<>();
        headerLore.add(ChatColor.GRAY + "Select items to order");
        headerLore.add(ChatColor.YELLOW + "Delivering to: " + ChatColor.WHITE + currentCity);
        headerMeta.setLore(headerLore);
        header.setItemMeta(headerMeta);
        inv.setItem(4, header);
        
        // Add export items from target city
        int slot = 19;
        for (CityManager.CityItem export : city.getExports().values()) {
            if (slot >= 35) break; // Don't overflow
            
            ItemStack exportItem = createInterCityTradeItem(export, targetCity, currentCity);
            inv.setItem(slot, exportItem);
            slot++;
        }
        
        // Back button
        ItemStack backButton = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setDisplayName(ChatColor.YELLOW + "⬅️ Back to Cities");
        backButton.setItemMeta(backMeta);
        inv.setItem(45, backButton);
        
        // Close button
        ItemStack closeButton = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        closeMeta.setDisplayName(ChatColor.RED + "❌ Close");
        closeButton.setItemMeta(closeMeta);
        inv.setItem(49, closeButton);
        
        // Store context for inter-city trading
        interCityContext.put(player.getUniqueId(), new InterCityContext(currentCity, targetCity, null, 0, null));
        player.openInventory(inv);
    }
    
    /**
     * Create trade item for inter-city trading
     */
    private ItemStack createInterCityTradeItem(CityManager.CityItem cityItem, String fromCity, String toCity) {
        Material material = parseMaterialFromItemName(cityItem.getItemName());
        ItemStack item = new ItemStack(material);
        
        ItemMeta meta = item.getItemMeta();
        String displayName = formatItemDisplayName(cityItem.getItemName());
        meta.setDisplayName(ChatColor.GREEN + "📦 " + displayName);
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.YELLOW + "Base Price: " + ChatColor.WHITE + (int)Math.ceil(cityItem.getPrice()) + " Dinero");
        lore.add(ChatColor.GRAY + "Stock: " + cityItem.getStockQuantity());
        lore.add(ChatColor.GRAY + "From: " + ChatColor.YELLOW + fromCity);
        lore.add(ChatColor.GRAY + "To: " + ChatColor.YELLOW + toCity);
        lore.add("");
        lore.add(ChatColor.GREEN + "Click to select delivery options!");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    /**
     * Open delivery tier selection GUI
     */
    private void openDeliveryTierSelection(Player player, String fromCity, String toCity, String itemName, int quantity) {
        CityManager.City city = cityManager.getCity(fromCity);
        if (city == null) return;
        
        CityManager.CityItem item = city.getExports().get(itemName);
        if (item == null) return;
        
        // Create inventory for delivery selection
        Inventory inv = Bukkit.createInventory(null, 27, ChatColor.DARK_PURPLE + "🚚 Delivery Options");
        
        // Header
        ItemStack header = new ItemStack(Material.MINECART);
        ItemMeta headerMeta = header.getItemMeta();
        headerMeta.setDisplayName(ChatColor.GOLD + "🚚 Choose Delivery Speed");
        List<String> headerLore = new ArrayList<>();
        headerLore.add(ChatColor.GRAY + "Item: " + ChatColor.WHITE + formatItemDisplayName(itemName));
        headerLore.add(ChatColor.GRAY + "Quantity: " + ChatColor.WHITE + quantity);
        headerLore.add(ChatColor.GRAY + "Route: " + ChatColor.YELLOW + fromCity + " → " + toCity);
        headerMeta.setLore(headerLore);
        header.setItemMeta(headerMeta);
        inv.setItem(4, header);
        
        double basePrice = item.getPrice() * quantity;
        
        // Instant delivery
        ItemStack instantItem = new ItemStack(Material.ELYTRA);
        ItemMeta instantMeta = instantItem.getItemMeta();
        instantMeta.setDisplayName(ChatColor.RED + "⚡ INSTANT DELIVERY");
        List<String> instantLore = new ArrayList<>();
        instantLore.add(ChatColor.GRAY + "Delivery Time: " + ChatColor.WHITE + "Immediate");
        instantLore.add(ChatColor.GRAY + "Price Modifier: " + ChatColor.RED + "+50%");
        instantLore.add(ChatColor.YELLOW + "Total Cost: " + ChatColor.WHITE + (int)Math.ceil(basePrice * 1.5) + " Dinero");
        instantLore.add("");
        instantLore.add(ChatColor.GREEN + "Click to order!");
        instantMeta.setLore(instantLore);
        instantItem.setItemMeta(instantMeta);
        inv.setItem(11, instantItem);
        
        // Standard delivery
        ItemStack standardItem = new ItemStack(Material.MINECART);
        ItemMeta standardMeta = standardItem.getItemMeta();
        standardMeta.setDisplayName(ChatColor.YELLOW + "🚛 STANDARD DELIVERY");
        List<String> standardLore = new ArrayList<>();
        standardLore.add(ChatColor.GRAY + "Delivery Time: " + ChatColor.WHITE + "5 minutes");
        standardLore.add(ChatColor.GRAY + "Price Modifier: " + ChatColor.GREEN + "Normal");
        standardLore.add(ChatColor.YELLOW + "Total Cost: " + ChatColor.WHITE + (int)Math.ceil(basePrice) + " Dinero");
        standardLore.add("");
        standardLore.add(ChatColor.GREEN + "Click to order!");
        standardMeta.setLore(standardLore);
        standardItem.setItemMeta(standardMeta);
        inv.setItem(13, standardItem);
        
        // Bulk delivery
        ItemStack bulkItem = new ItemStack(Material.CHEST_MINECART);
        ItemMeta bulkMeta = bulkItem.getItemMeta();
        bulkMeta.setDisplayName(ChatColor.BLUE + "📦 BULK DELIVERY");
        List<String> bulkLore = new ArrayList<>();
        bulkLore.add(ChatColor.GRAY + "Delivery Time: " + ChatColor.WHITE + "15 minutes");
        bulkLore.add(ChatColor.GRAY + "Price Modifier: " + ChatColor.GREEN + "-20%");
        bulkLore.add(ChatColor.YELLOW + "Total Cost: " + ChatColor.WHITE + (int)Math.ceil(basePrice * 0.8) + " Dinero");
        bulkLore.add("");
        bulkLore.add(ChatColor.GREEN + "Click to order!");
        bulkMeta.setLore(bulkLore);
        bulkItem.setItemMeta(bulkMeta);
        inv.setItem(15, bulkItem);
        
        // Back button
        ItemStack backButton = new ItemStack(Material.ARROW);
        ItemMeta backMeta = backButton.getItemMeta();
        backMeta.setDisplayName(ChatColor.YELLOW + "⬅️ Back");
        backButton.setItemMeta(backMeta);
        inv.setItem(22, backButton);
        
        // Store context
        interCityContext.put(player.getUniqueId(), new InterCityContext(toCity, fromCity, itemName, quantity, null));
        player.openInventory(inv);
    }
    
    /**
     * Context for inter-city trading
     */
    private static class InterCityContext {
        public final String currentCity;
        public final String targetCity;
        public final String itemName;
        public final int quantity;
        public final TradeOrderManager.DeliveryType deliveryType;
        
        public InterCityContext(String currentCity, String targetCity, String itemName, int quantity, TradeOrderManager.DeliveryType deliveryType) {
            this.currentCity = currentCity;
            this.targetCity = targetCity;
            this.itemName = itemName;
            this.quantity = quantity;
            this.deliveryType = deliveryType;
        }
    }
    
    // Add context tracking
    private final Map<UUID, InterCityContext> interCityContext = new HashMap<>();
    
    /**
     * Show player orders
     */
    private void showPlayerOrders(Player player) {
        player.sendMessage(ChatColor.AQUA + "📋 Loading your orders...");
        
        tradeOrderManager.getPlayerOrders(player.getUniqueId()).thenAccept(orders -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                openOrderHistoryGUI(player, orders);
            });
        });
    }
    
    /**
     * Open order history GUI
     */
    private void openOrderHistoryGUI(Player player, java.util.List<TradeOrderManager.TradeOrder> orders) {
        // Create inventory for order history
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_AQUA + "📋 Your Trade Orders");
        
        // Header
        ItemStack header = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta headerMeta = header.getItemMeta();
        headerMeta.setDisplayName(ChatColor.GOLD + "📋 Trade Order History");
        List<String> headerLore = new ArrayList<>();
        headerLore.add(ChatColor.GRAY + "Total Orders: " + ChatColor.WHITE + orders.size());
        headerLore.add(ChatColor.GRAY + "Click orders to collect or view details");
        headerMeta.setLore(headerLore);
        header.setItemMeta(headerMeta);
        inv.setItem(4, header);
        
        if (orders.isEmpty()) {
            // No orders message
            ItemStack noOrdersItem = new ItemStack(Material.BARRIER);
            ItemMeta noOrdersMeta = noOrdersItem.getItemMeta();
            noOrdersMeta.setDisplayName(ChatColor.RED + "No Orders Found");
            List<String> noOrdersLore = new ArrayList<>();
            noOrdersLore.add(ChatColor.GRAY + "You haven't placed any orders yet.");
            noOrdersLore.add(ChatColor.YELLOW + "Visit cities to start trading!");
            noOrdersMeta.setLore(noOrdersLore);
            noOrdersItem.setItemMeta(noOrdersMeta);
            inv.setItem(22, noOrdersItem);
        } else {
            // Add order items
            int slot = 19;
            for (TradeOrderManager.TradeOrder order : orders) {
                if (slot >= 35) break; // Don't overflow
                
                ItemStack orderItem = createOrderItemStack(order);
                inv.setItem(slot, orderItem);
                slot++;
            }
        }
        
        // Navigation buttons
        ItemStack refreshButton = new ItemStack(Material.COMPASS);
        ItemMeta refreshMeta = refreshButton.getItemMeta();
        refreshMeta.setDisplayName(ChatColor.GREEN + "🔄 Refresh");
        List<String> refreshLore = new ArrayList<>();
        refreshLore.add(ChatColor.GRAY + "Update order status");
        refreshMeta.setLore(refreshLore);
        refreshButton.setItemMeta(refreshMeta);
        inv.setItem(45, refreshButton);
        
        // Close button
        ItemStack closeButton = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        closeMeta.setDisplayName(ChatColor.RED + "❌ Close");
        closeButton.setItemMeta(closeMeta);
        inv.setItem(49, closeButton);
        
        // Track this as order history
        orderHistoryMenus.put(player.getUniqueId(), true);
        player.openInventory(inv);
    }
    
    /**
     * Create ItemStack for trade order
     */
    private ItemStack createOrderItemStack(TradeOrderManager.TradeOrder order) {
        // Determine item material based on order status
        Material material;
        ChatColor statusColor;
        String statusText;
        
        if (order.isReady() && !order.isCollected()) {
            material = Material.LIME_SHULKER_BOX;
            statusColor = ChatColor.GREEN;
            statusText = "Ready for Collection!";
        } else if (order.isCollected()) {
            material = Material.GRAY_SHULKER_BOX;
            statusColor = ChatColor.GRAY;
            statusText = "Collected";
        } else {
            material = Material.YELLOW_SHULKER_BOX;
            statusColor = ChatColor.YELLOW;
            statusText = "In Transit";
        }
        
        ItemStack orderItem = new ItemStack(material);
        ItemMeta orderMeta = orderItem.getItemMeta();
        
        // Set display name
        orderMeta.setDisplayName(statusColor + "📦 " + formatItemDisplayName(order.getItemName()));
        
        // Set lore
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Quantity: " + ChatColor.WHITE + order.getQuantity());
        lore.add(ChatColor.GRAY + "Route: " + ChatColor.YELLOW + order.getFromCity() + " → " + order.getToCity());
        lore.add(ChatColor.GRAY + "Cost: " + ChatColor.WHITE + order.getTotalCost() + " Dinero");
        lore.add(ChatColor.GRAY + "Delivery: " + ChatColor.WHITE + order.getDeliveryType().name().toLowerCase());
        lore.add(ChatColor.GRAY + "Status: " + statusColor + statusText);
        lore.add("");
        
        if (order.isReady() && !order.isCollected()) {
            lore.add(ChatColor.GREEN + "Click to collect your items!");
        } else if (!order.isReady()) {
            // Calculate remaining time
            long remainingMinutes = java.time.Duration.between(
                java.time.LocalDateTime.now(), 
                order.getDeliveryTime()
            ).toMinutes();
            
            if (remainingMinutes > 0) {
                lore.add(ChatColor.YELLOW + "ETA: " + remainingMinutes + " minutes");
            } else {
                lore.add(ChatColor.GREEN + "Should be ready soon...");
            }
        } else {
            lore.add(ChatColor.GRAY + "Already collected");
        }
        
        orderMeta.setLore(lore);
        orderItem.setItemMeta(orderMeta);
        
        return orderItem;
    }
    
    // Add order history tracking
    private final Map<UUID, Boolean> orderHistoryMenus = new HashMap<>();
    
    /**
     * Handle order collection
     */
    private void handleOrderCollection(Player player, ItemStack orderItem) {
        // Extract order information from item lore
        List<String> lore = orderItem.getItemMeta().getLore();
        if (lore == null || lore.size() < 4) return;
        
        // Parse item name from display name
        String displayName = orderItem.getItemMeta().getDisplayName();
        String itemName = ChatColor.stripColor(displayName).replace("📦 ", "").toLowerCase().replace(" ", "");
        
        // Attempt to collect the order
        tradeOrderManager.collectOrder(player.getUniqueId(), itemName).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "✅ Order collected successfully!");
                    // Refresh the GUI
                    showPlayerOrders(player);
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to collect order! It may not be ready yet.");
                }
            });
        });
    }
    
    /**
     * Handle selling items to city (import trading)
     */
    private void handleImportTrade(Player player, String cityName, String itemName, int quantity) {
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City not found!");
            return;
        }
        
        CityManager.CityItem importItem = city.getImports().get(itemName);
        if (importItem == null) {
            player.sendMessage(ChatColor.RED + "❌ This city doesn't buy " + itemName + "!");
            return;
        }
        
        // Check if player has the items
        Material material = parseMaterialFromItemName(itemName);
        if (!hasPlayerItems(player, material, quantity)) {
            player.sendMessage(ChatColor.RED + "❌ You don't have enough " + formatItemDisplayName(itemName) + "!");
            return;
        }
        
        // Calculate payment (with citizenship discount)
        double basePrice = importItem.getPrice();
        boolean isCitizen = city.isCitizen(player.getUniqueId());
        if (isCitizen) {
            basePrice *= 1.1; // 10% bonus for citizens when selling
        }
        
        int totalPayment = (int) Math.ceil(basePrice * quantity);
        
        // Remove items from player
        if (!removePlayerItems(player, material, quantity)) {
            player.sendMessage(ChatColor.RED + "❌ Failed to remove items from inventory!");
            return;
        }
        
        // Add payment to player
        dineroManager.addBalance(player.getUniqueId(), totalPayment);
        
        // Add stock to city
        cityManager.addStock(cityName, itemName, quantity);
        
        // Record sale for dynamic pricing
        cityManager.recordSale(cityName, itemName, quantity);
        
        // Notify player
        player.sendMessage(ChatColor.GREEN + "✅ Trade completed!");
        player.sendMessage(ChatColor.YELLOW + "Sold: " + ChatColor.WHITE + quantity + "x " + formatItemDisplayName(itemName));
        player.sendMessage(ChatColor.YELLOW + "Payment: " + ChatColor.WHITE + totalPayment + " Dinero" + 
                          (isCitizen ? ChatColor.GREEN + " (Citizen Bonus!)" : ""));
        
        // Refresh GUI
        openCityTradeMenu(player, cityName);
    }
    
    /**
     * Check if player has enough items
     */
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
    
    /**
     * Remove items from player inventory
     */
    private boolean removePlayerItems(Player player, Material material, int amount) {
        int remaining = amount;
        
        for (int i = 0; i < player.getInventory().getSize() && remaining > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == material) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    // Remove entire stack
                    player.getInventory().setItem(i, null);
                    remaining -= stackAmount;
                } else {
                    // Remove partial stack
                    item.setAmount(stackAmount - remaining);
                    remaining = 0;
                }
            }
        }
        
        return remaining == 0;
    }
    
    /**
     * Handle inventory close
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            Player player = (Player) event.getPlayer();
            UUID playerUuid = player.getUniqueId();
            
            // Remove from tracking
            openTradeMenus.remove(playerUuid);
            openCityBrowser.remove(playerUuid);
            interCityContext.remove(playerUuid);
            orderHistoryMenus.remove(playerUuid);
        }
    }
}
