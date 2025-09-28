package com.yourname.yourplugin;

import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.TradeSelectEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;


public class MerchantInteractionListener implements Listener {

    private final UniteAndDie plugin;
    private final MarketEconomyManager marketManager;

    public MerchantInteractionListener(UniteAndDie plugin, MarketEconomyManager marketManager) {
        this.plugin = plugin;
        this.marketManager = marketManager;
    }

    /**
     * Detects when a player opens a trade window with a merchant.
     * This starts a "trading session" to prevent Dinero duplication exploits.
     */
    @EventHandler
    public void onPlayerStartTrade(PlayerInteractEntityEvent event) {
        if (event.getRightClicked() instanceof Villager) {
            Villager villager = (Villager) event.getRightClicked();
            // We identify merchants as any villager with trades
            if (villager.getRecipeCount() > 0) {
                Player player = event.getPlayer();
                plugin.setPlayerTrading(player.getUniqueId(), true);
                plugin.getLogger().info(player.getName() + " started trading. Exploits prevented.");
            }
        }
    }

    /**
     * Detects when a player closes any inventory.
     * If it's a merchant inventory, the "trading session" ends.
     */
    @EventHandler
    public void onPlayerCloseInventory(InventoryCloseEvent event) {
        if (event.getInventory().getType() == InventoryType.MERCHANT) {
            Player player = (Player) event.getPlayer();
            plugin.setPlayerTrading(player.getUniqueId(), false);
            plugin.getLogger().info(player.getName() + " finished trading. Exploit prevention disabled.");
        }
    }

    /**
     * This is the NEW, BULLETPROOF way to record market data.
     * It listens for when a player successfully clicks the result slot in a trade.
     */
    @EventHandler
    public void onTradeComplete(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.MERCHANT) {
            return;
        }

        // We only care about clicks on the result slot
        if (event.getSlotType() != InventoryType.SlotType.RESULT) {
            return;
        }

        // We only care if the player successfully took items out
        if (!event.isShiftClick() && event.getCursor() == null) {
            return;
        }

        MerchantInventory inventory = (MerchantInventory) event.getInventory();
        MerchantRecipe recipe = inventory.getSelectedRecipe();
        if (recipe == null) return;
        
        Player player = (Player) event.getWhoClicked();
        
        // Determine if it was a buy or sell from the player's perspective
        boolean playerIsSelling = false;
        for (ItemStack ingredient : recipe.getIngredients()) {
            if (!UniteAndDie.isDineroItem(ingredient)) {
                playerIsSelling = true;
                break;
            }
        }

        String tradedItemName = findTradedItemName(recipe);
        if (tradedItemName == null) return;
        
        // The number of times the trade was completed in one click (for shift-click)
        int tradesCompleted = calculateTrades(event.getCurrentItem(), recipe.getResult());

        if (playerIsSelling) {
            marketManager.recordSale(tradedItemName, tradesCompleted);
            plugin.getLogger().info("Player " + player.getName() + " SOLD " + tradesCompleted + "x " + tradedItemName + ". Market data updated.");
        } else {
            marketManager.recordPurchase(tradedItemName, tradesCompleted);
            plugin.getLogger().info("Player " + player.getName() + " BOUGHT " + tradesCompleted + "x " + tradedItemName + ". Market data updated.");
        }
    }
    
    private int calculateTrades(ItemStack cursor, ItemStack result) {
        if (cursor == null || cursor.getAmount() == 0 || result == null) {
            return 1; // Default to a single trade
        }
        // When shift-clicking, the amount of items taken is the number of trades.
        return (int) Math.ceil((double) cursor.getAmount() / result.getAmount());
    }

    private String findTradedItemName(MerchantRecipe recipe) {
        // The result is what the player receives.
        if (!UniteAndDie.isDineroItem(recipe.getResult())) {
            // Player is buying an item
            return getItemNameKey(recipe.getResult());
        }
        
        // Player is selling an item for Dinero. We need to find the non-Dinero ingredient.
        for (ItemStack ingredient : recipe.getIngredients()) {
            if (!UniteAndDie.isDineroItem(ingredient)) {
                return getItemNameKey(ingredient);
            }
        }
        return null;
    }

    private String getItemNameKey(ItemStack item) {
        // This logic needs to match the keys used in MerchantManager and database
        // e.g., Material.OAK_PLANKS with amount 8 becomes "oak_planks_8x"
        String materialName = item.getType().toString().toLowerCase();
        if (item.getAmount() > 1) {
            return materialName + "_" + item.getAmount() + "x";
        }
        return materialName;
    }
}
