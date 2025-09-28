package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MerchantTradeCommandExecutor implements CommandExecutor {
    private final UniteAndDie plugin;
    private final MerchantManager merchantManager;
    private final DineroManager dineroManager;
    private final MarketEconomyManager marketManager;
    
    // Track pending confirmations
    private final Map<UUID, PendingTrade> pendingTrades = new HashMap<>();
    
    private static class PendingTrade {
        String action; // "buy" or "sell"
        String itemName;
        int quantity;
        int totalCost;
        String merchantType;
        long timestamp;
        
        PendingTrade(String action, String itemName, int quantity, int totalCost, String merchantType) {
            this.action = action;
            this.itemName = itemName;
            this.quantity = quantity;
            this.totalCost = totalCost;
            this.merchantType = merchantType;
            this.timestamp = System.currentTimeMillis();
        }
        
        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > 30000; // 30 seconds
        }
    }
    
    public MerchantTradeCommandExecutor(UniteAndDie plugin, MerchantManager merchantManager, 
                                      DineroManager dineroManager, MarketEconomyManager marketManager) {
        this.plugin = plugin;
        this.merchantManager = merchantManager;
        this.dineroManager = dineroManager;
        this.marketManager = marketManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can use merchant commands!");
            return true;
        }
        
        Player player = (Player) sender;
        
        // Handle different commands
        switch (label.toLowerCase()) {
            case "buy":
                return handleBuyCommand(player, args);
            case "sell":
                return handleSellCommand(player, args);
            case "confirm":
                return handleConfirmCommand(player);
            case "merchant":
                return handleMerchantCommand(player, args);
            default:
                return false;
        }
    }
    
    private boolean handleBuyCommand(Player player, String[] args) {
        if (args.length < 1) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /buy <item>");
            player.sendMessage(ChatColor.YELLOW + "💡 Use /merchant help to see available items");
            return true;
        }
        
        // Check if near a command-based merchant
        Entity nearbyMerchant = findNearbyCommandMerchant(player);
        if (nearbyMerchant == null) {
            player.sendMessage(ChatColor.RED + "❌ You must be within 5 blocks of a High-Level or Premium Merchant!");
            return true;
        }
        
        String merchantType = merchantManager.getMerchantType(nearbyMerchant);
        String itemName = args[0].toLowerCase();
        
        // Get item info
        ItemInfo itemInfo = getItemInfo(merchantType, itemName, "buy");
        if (itemInfo == null) {
            player.sendMessage(ChatColor.RED + "❌ Item '" + itemName + "' is not available from this merchant!");
            player.sendMessage(ChatColor.YELLOW + "💡 Use /merchant help to see available items");
            return true;
        }
        
        // Check if player has enough PHYSICAL Dinero
        int physicalDinero = dineroManager.countPhysicalDinero(player);
        if (physicalDinero < itemInfo.price) {
            player.sendMessage(ChatColor.RED + "❌ Insufficient physical Dinero!");
            player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + itemInfo.price + " Physical Dinero");
            player.sendMessage(ChatColor.YELLOW + "You have: " + ChatColor.WHITE + physicalDinero + " Physical Dinero");
            player.sendMessage(ChatColor.GRAY + "💡 You need physical Dinero (gold nuggets) in your inventory to trade with premium merchants!");
            return true;
        }
        
        // Create pending trade
        PendingTrade trade = new PendingTrade("buy", itemName, itemInfo.quantity, itemInfo.price, merchantType);
        pendingTrades.put(player.getUniqueId(), trade);
        
        // Show confirmation
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "🛒 Purchase Confirmation");
        player.sendMessage(ChatColor.WHITE + "Item: " + ChatColor.AQUA + itemInfo.displayName + 
                         (itemInfo.quantity > 1 ? " x" + itemInfo.quantity : ""));
        player.sendMessage(ChatColor.WHITE + "Cost: " + ChatColor.GREEN + itemInfo.price + " Physical Dinero");
        player.sendMessage(ChatColor.WHITE + "Merchant: " + ChatColor.GRAY + merchantType + "-level");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "Type /confirm to complete purchase");
        player.sendMessage(ChatColor.RED + "This offer expires in 30 seconds");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        
        return true;
    }
    
    private boolean handleSellCommand(Player player, String[] args) {
        if (args.length < 1) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /sell <item> [quantity]");
            player.sendMessage(ChatColor.YELLOW + "💡 Use /merchant help to see what items are accepted");
            return true;
        }
        
        // Check if near a command-based merchant
        Entity nearbyMerchant = findNearbyCommandMerchant(player);
        if (nearbyMerchant == null) {
            player.sendMessage(ChatColor.RED + "❌ You must be within 5 blocks of a High-Level or Premium Merchant!");
            return true;
        }
        
        String merchantType = merchantManager.getMerchantType(nearbyMerchant);
        String itemName = args[0].toLowerCase();
        int quantity = 1;
        
        if (args.length > 1) {
            try {
                quantity = Integer.parseInt(args[1]);
                if (quantity <= 0) {
                    player.sendMessage(ChatColor.RED + "❌ Quantity must be positive!");
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "❌ Invalid quantity: " + args[1]);
                return true;
            }
        }
        
        // Get item info
        ItemInfo itemInfo = getItemInfo(merchantType, itemName, "sell");
        if (itemInfo == null) {
            player.sendMessage(ChatColor.RED + "❌ This merchant doesn't buy '" + itemName + "'!");
            player.sendMessage(ChatColor.YELLOW + "💡 Use /merchant help to see accepted items");
            return true;
        }
        
        // Check if player has the items
        Material material = itemInfo.material;
        int playerHas = countPlayerItems(player, material);
        int totalNeeded = itemInfo.quantity * quantity;
        
        if (playerHas < totalNeeded) {
            player.sendMessage(ChatColor.RED + "❌ You don't have enough " + itemInfo.displayName + "!");
            player.sendMessage(ChatColor.YELLOW + "Needed: " + ChatColor.WHITE + totalNeeded + 
                             ChatColor.YELLOW + " | You have: " + ChatColor.WHITE + playerHas);
            return true;
        }
        
        int totalPayment = itemInfo.price * quantity;
        
        // Create pending trade
        PendingTrade trade = new PendingTrade("sell", itemName, totalNeeded, totalPayment, merchantType);
        pendingTrades.put(player.getUniqueId(), trade);
        
        // Show confirmation
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "💰 Sale Confirmation");
        player.sendMessage(ChatColor.WHITE + "Item: " + ChatColor.AQUA + itemInfo.displayName + " x" + totalNeeded);
        player.sendMessage(ChatColor.WHITE + "Payment: " + ChatColor.GREEN + totalPayment + " Physical Dinero");
        player.sendMessage(ChatColor.WHITE + "Merchant: " + ChatColor.GRAY + merchantType + "-level");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "Type /confirm to complete sale");
        player.sendMessage(ChatColor.RED + "This offer expires in 30 seconds");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        
        return true;
    }
    
    private boolean handleConfirmCommand(Player player) {
        PendingTrade trade = pendingTrades.get(player.getUniqueId());
        
        if (trade == null) {
            player.sendMessage(ChatColor.RED + "❌ No pending trade to confirm!");
            return true;
        }
        
        if (trade.isExpired()) {
            pendingTrades.remove(player.getUniqueId());
            player.sendMessage(ChatColor.RED + "❌ Trade offer has expired!");
            return true;
        }
        
        // Check if still near merchant
        Entity nearbyMerchant = findNearbyCommandMerchant(player);
        if (nearbyMerchant == null) {
            pendingTrades.remove(player.getUniqueId());
            player.sendMessage(ChatColor.RED + "❌ You must stay near the merchant to complete the trade!");
            return true;
        }
        
        // Execute the trade
        boolean success = false;
        if ("buy".equals(trade.action)) {
            success = executeBuyTrade(player, trade);
        } else if ("sell".equals(trade.action)) {
            success = executeSellTrade(player, trade);
        }
        
        // Remove pending trade
        pendingTrades.remove(player.getUniqueId());
        
        if (success) {
            player.sendMessage(ChatColor.GREEN + "✅ Trade completed successfully!");
        }
        
        return true;
    }
    
    private boolean handleMerchantCommand(Player player, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("help")) {
            player.sendMessage(ChatColor.RED + "❌ Usage: /merchant help");
            return true;
        }
        
        // Check if near a command-based merchant
        Entity nearbyMerchant = findNearbyCommandMerchant(player);
        if (nearbyMerchant == null) {
            player.sendMessage(ChatColor.RED + "❌ You must be within 5 blocks of a High-Level or Premium Merchant!");
            return true;
        }
        
        String merchantType = merchantManager.getMerchantType(nearbyMerchant);
        showMerchantHelp(player, merchantType);
        
        return true;
    }
    
    private Entity findNearbyCommandMerchant(Player player) {
        Location playerLoc = player.getLocation();
        
        for (Entity entity : player.getNearbyEntities(5, 5, 5)) {
            if (merchantManager.isCommandBasedMerchant(entity)) {
                return entity;
            }
        }
        return null;
    }
    
    private ItemInfo getItemInfo(String merchantType, String itemName, String action) {
        // Define items for each merchant type with DATABASE PRICES
        Map<String, ItemInfo> items = new HashMap<>();
        
        if ("high".equals(merchantType)) {
            if ("buy".equals(action)) {
                // High-Level Merchant SELLS (player buys) - GET PRICES FROM DATABASE
                items.put("diamond_pickaxe", new ItemInfo("Diamond Pickaxe", Material.DIAMOND_PICKAXE, 1, getDatabasePrice("diamond_pickaxe")));
                items.put("diamond_sword", new ItemInfo("Diamond Sword", Material.DIAMOND_SWORD, 1, getDatabasePrice("diamond_sword")));
                items.put("diamond_chestplate", new ItemInfo("Diamond Chestplate", Material.DIAMOND_CHESTPLATE, 1, getDatabasePrice("diamond_chestplate")));
                items.put("diamond_leggings", new ItemInfo("Diamond Leggings", Material.DIAMOND_LEGGINGS, 1, getDatabasePrice("diamond_leggings")));
                items.put("ender_pearl_4x", new ItemInfo("Ender Pearl x4", Material.ENDER_PEARL, 4, getDatabasePrice("ender_pearl_4x")));
                items.put("golden_apple", new ItemInfo("Golden Apple", Material.GOLDEN_APPLE, 1, getDatabasePrice("golden_apple")));
                items.put("name_tag", new ItemInfo("Name Tag", Material.NAME_TAG, 1, getDatabasePrice("name_tag")));
            } else {
                // High-Level Merchant BUYS (player sells) - DATABASE PRICES
                items.put("diamond", new ItemInfo("Diamond", Material.DIAMOND, 1, getDatabasePrice("diamond")));
                items.put("emerald", new ItemInfo("Emerald", Material.EMERALD, 1, getDatabasePrice("emerald")));
                items.put("ghast_tear", new ItemInfo("Ghast Tear", Material.GHAST_TEAR, 1, getDatabasePrice("ghast_tear")));
                items.put("blaze_rod", new ItemInfo("Blaze Rod", Material.BLAZE_ROD, 1, getDatabasePrice("blaze_rod")));
            }
        } else if ("premium".equals(merchantType)) {
            if ("buy".equals(action)) {
                // Premium Merchant SELLS (player buys) - DATABASE PRICES
                items.put("diamond_pickaxe", new ItemInfo("Diamond Pickaxe", Material.DIAMOND_PICKAXE, 1, getDatabasePrice("diamond_pickaxe")));
                items.put("diamond_sword", new ItemInfo("Diamond Sword", Material.DIAMOND_SWORD, 1, getDatabasePrice("diamond_sword")));
                items.put("diamond_chestplate", new ItemInfo("Diamond Chestplate", Material.DIAMOND_CHESTPLATE, 1, getDatabasePrice("diamond_chestplate")));
                items.put("diamond_leggings", new ItemInfo("Diamond Leggings", Material.DIAMOND_LEGGINGS, 1, getDatabasePrice("diamond_leggings")));
                items.put("ender_pearl_4x", new ItemInfo("Ender Pearl x4", Material.ENDER_PEARL, 4, getDatabasePrice("ender_pearl_4x")));
                items.put("golden_apple", new ItemInfo("Golden Apple", Material.GOLDEN_APPLE, 1, getDatabasePrice("golden_apple")));
                items.put("name_tag", new ItemInfo("Name Tag", Material.NAME_TAG, 1, getDatabasePrice("name_tag")));
            } else {
                // Premium Merchant BUYS (player sells) - DATABASE PRICES
                items.put("diamond", new ItemInfo("Diamond", Material.DIAMOND, 1, getDatabasePrice("diamond")));
                items.put("emerald", new ItemInfo("Emerald", Material.EMERALD, 1, getDatabasePrice("emerald")));
                items.put("ghast_tear", new ItemInfo("Ghast Tear", Material.GHAST_TEAR, 1, getDatabasePrice("ghast_tear")));
                items.put("blaze_rod", new ItemInfo("Blaze Rod", Material.BLAZE_ROD, 1, getDatabasePrice("blaze_rod")));
                items.put("ender_pearl", new ItemInfo("Ender Pearl", Material.ENDER_PEARL, 1, getDatabasePrice("ender_pearl")));
            }
        }
        
        return items.get(itemName);
    }
    
    private void showMerchantHelp(Player player, String merchantType) {
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "🏪 " + merchantType.toUpperCase() + "-LEVEL MERCHANT");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        
        player.sendMessage(ChatColor.GREEN + "🛒 ITEMS FOR SALE:");
        Map<String, ItemInfo> buyItems = new HashMap<>();
        if ("high".equals(merchantType)) {
            // Use DATABASE PRICES for High-Level Merchant
            buyItems.put("diamond_pickaxe", new ItemInfo("Diamond Pickaxe", Material.DIAMOND_PICKAXE, 1, getDatabasePrice("diamond_pickaxe")));
            buyItems.put("diamond_sword", new ItemInfo("Diamond Sword", Material.DIAMOND_SWORD, 1, getDatabasePrice("diamond_sword")));
            buyItems.put("diamond_chestplate", new ItemInfo("Diamond Chestplate", Material.DIAMOND_CHESTPLATE, 1, getDatabasePrice("diamond_chestplate")));
            buyItems.put("diamond_leggings", new ItemInfo("Diamond Leggings", Material.DIAMOND_LEGGINGS, 1, getDatabasePrice("diamond_leggings")));
            buyItems.put("ender_pearl_4x", new ItemInfo("Ender Pearl x4", Material.ENDER_PEARL, 4, getDatabasePrice("ender_pearl_4x")));
            buyItems.put("golden_apple", new ItemInfo("Golden Apple", Material.GOLDEN_APPLE, 1, getDatabasePrice("golden_apple")));
            buyItems.put("name_tag", new ItemInfo("Name Tag", Material.NAME_TAG, 1, getDatabasePrice("name_tag")));
        } else if ("premium".equals(merchantType)) {
            // Use DATABASE PRICES for Premium Merchant
            buyItems.put("diamond_pickaxe", new ItemInfo("Diamond Pickaxe", Material.DIAMOND_PICKAXE, 1, getDatabasePrice("diamond_pickaxe")));
            buyItems.put("diamond_sword", new ItemInfo("Diamond Sword", Material.DIAMOND_SWORD, 1, getDatabasePrice("diamond_sword")));
            buyItems.put("diamond_chestplate", new ItemInfo("Diamond Chestplate", Material.DIAMOND_CHESTPLATE, 1, getDatabasePrice("diamond_chestplate")));
            buyItems.put("diamond_leggings", new ItemInfo("Diamond Leggings", Material.DIAMOND_LEGGINGS, 1, getDatabasePrice("diamond_leggings")));
            buyItems.put("ender_pearl_4x", new ItemInfo("Ender Pearl x4", Material.ENDER_PEARL, 4, getDatabasePrice("ender_pearl_4x")));
            buyItems.put("golden_apple", new ItemInfo("Golden Apple", Material.GOLDEN_APPLE, 1, getDatabasePrice("golden_apple")));
            buyItems.put("name_tag", new ItemInfo("Name Tag", Material.NAME_TAG, 1, getDatabasePrice("name_tag")));
        }
        
        for (Map.Entry<String, ItemInfo> entry : buyItems.entrySet()) {
            ItemInfo item = entry.getValue();
            player.sendMessage(ChatColor.WHITE + "  /buy " + entry.getKey() + ChatColor.GRAY + " - " + 
                             item.displayName + (item.quantity > 1 ? " x" + item.quantity : "") + 
                             ChatColor.YELLOW + " (" + item.price + " Physical Dinero)");
        }
        
        player.sendMessage("");
        player.sendMessage(ChatColor.BLUE + "💰 ITEMS WE BUY:");
        Map<String, ItemInfo> sellItems = new HashMap<>();
        if ("high".equals(merchantType)) {
            // Use DATABASE PRICES for High-Level Merchant
            sellItems.put("diamond", new ItemInfo("Diamond", Material.DIAMOND, 1, getDatabasePrice("diamond")));
            sellItems.put("emerald", new ItemInfo("Emerald", Material.EMERALD, 1, getDatabasePrice("emerald")));
            sellItems.put("ghast_tear", new ItemInfo("Ghast Tear", Material.GHAST_TEAR, 1, getDatabasePrice("ghast_tear")));
            sellItems.put("blaze_rod", new ItemInfo("Blaze Rod", Material.BLAZE_ROD, 1, getDatabasePrice("blaze_rod")));
        } else if ("premium".equals(merchantType)) {
            // Use DATABASE PRICES for Premium Merchant
            sellItems.put("diamond", new ItemInfo("Diamond", Material.DIAMOND, 1, getDatabasePrice("diamond")));
            sellItems.put("emerald", new ItemInfo("Emerald", Material.EMERALD, 1, getDatabasePrice("emerald")));
            sellItems.put("ghast_tear", new ItemInfo("Ghast Tear", Material.GHAST_TEAR, 1, getDatabasePrice("ghast_tear")));
            sellItems.put("blaze_rod", new ItemInfo("Blaze Rod", Material.BLAZE_ROD, 1, getDatabasePrice("blaze_rod")));
            sellItems.put("ender_pearl", new ItemInfo("Ender Pearl", Material.ENDER_PEARL, 1, getDatabasePrice("ender_pearl")));
        }
        
        for (Map.Entry<String, ItemInfo> entry : sellItems.entrySet()) {
            ItemInfo item = entry.getValue();
            player.sendMessage(ChatColor.WHITE + "  /sell " + entry.getKey() + " [qty]" + ChatColor.GRAY + " - " + 
                             item.displayName + ChatColor.YELLOW + " (" + item.price + " Physical Dinero each)");
        }
        
        player.sendMessage("");
        player.sendMessage(ChatColor.GRAY + "💡 Use /buy <item> or /sell <item> [quantity]");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
    }
    
    private boolean executeBuyTrade(Player player, PendingTrade trade) {
        // Check if player still has enough physical Dinero
        int physicalDinero = dineroManager.countPhysicalDinero(player);
        if (physicalDinero < trade.totalCost) {
            player.sendMessage(ChatColor.RED + "❌ Insufficient physical Dinero! You need " + trade.totalCost + " but only have " + physicalDinero);
            return false;
        }
        
        // Remove physical Dinero from inventory
        if (!dineroManager.removePhysicalDinero(player, trade.totalCost)) {
            player.sendMessage(ChatColor.RED + "❌ Failed to remove physical Dinero from inventory!");
            return false;
        }
        
        // Give item to player
        ItemInfo itemInfo = getItemInfo(trade.merchantType, trade.itemName, "buy");
        if (itemInfo == null) {
            // Refund physical Dinero on error
            dineroManager.givePhysicalDinero(player, trade.totalCost);
            player.sendMessage(ChatColor.RED + "❌ Error: Item not found!");
            return false;
        }
        
        ItemStack item = new ItemStack(itemInfo.material, itemInfo.quantity);
        
        // Try to add to inventory, drop if full
        if (player.getInventory().firstEmpty() != -1) {
            player.getInventory().addItem(item);
        } else {
            player.getWorld().dropItemNaturally(player.getLocation(), item);
            player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Item dropped at your feet.");
        }
        
        // Record market activity
        marketManager.recordPurchase(trade.itemName, trade.quantity);
        
        return true;
    }
    
    private boolean executeSellTrade(Player player, PendingTrade trade) {
        ItemInfo itemInfo = getItemInfo(trade.merchantType, trade.itemName, "sell");
        if (itemInfo == null) {
            player.sendMessage(ChatColor.RED + "❌ Error: Item not found!");
            return false;
        }
        
        // Remove items from player inventory
        if (!removePlayerItems(player, itemInfo.material, trade.quantity)) {
            player.sendMessage(ChatColor.RED + "❌ Failed to remove items from inventory!");
            return false;
        }
        
        // Give physical Dinero to player
        dineroManager.givePhysicalDinero(player, trade.totalCost);
        
        // Record market activity
        marketManager.recordSale(trade.itemName, trade.quantity / itemInfo.quantity);
        
        return true;
    }
    
    private int countPlayerItems(Player player, Material material) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
            }
        }
        return count;
    }
    
    private boolean removePlayerItems(Player player, Material material, int amount) {
        int remaining = amount;
        
        for (int i = 0; i < player.getInventory().getSize(); i++) {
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
                
                if (remaining <= 0) break;
            }
        }
        
        return remaining == 0;
    }
    
    /**
     * Get current price from database (same as merchants use)
     */
    private int getDatabasePrice(String itemName) {
        try {
            double price = marketManager.getCurrentPrice(itemName).join();
            return (int) Math.ceil(price); // Round up like merchants do
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to get database price for " + itemName + ": " + e.getMessage());
            return 99; // Fallback price
        }
    }
    
    private static class ItemInfo {
        String displayName;
        Material material;
        int quantity;
        int price;
        
        ItemInfo(String displayName, Material material, int quantity, int price) {
            this.displayName = displayName;
            this.material = material;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
