package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;

public class DineroTrackingListener implements Listener {
    
    private final UniteAndDie plugin;
    private final DineroManager dineroManager;
    
    public DineroTrackingListener(UniteAndDie plugin, DineroManager dineroManager) {
        this.plugin = plugin;
        this.dineroManager = dineroManager;
    }
    
    /**
     * Handle when a player picks up Dinero items
     */
    @EventHandler
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        // Only handle if it's a player picking up the item
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        
        ItemStack item = event.getItem().getItemStack();

        // Check if the picked up item is Dinero
        if (UniteAndDie.isDineroItem(item)) {
            Player player = (Player) event.getEntity();
            int dineroAmount = item.getAmount();

            // --- BULLETPROOF PICKUP FIX ---
            // 1. Cancel the original event to prevent the item from vanishing or being handled by other plugins.
            event.setCancelled(true);
            
            // 2. Manually add a copy of the item to the player's inventory.
            player.getInventory().addItem(item.clone());
            
            // 3. Remove the original item from the world.
            event.getItem().remove();

            // 4. Play a sound to simulate the pickup, since we cancelled the real one.
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.5f, 1.5f);

            // 5. Send the confirmation message.
            player.sendMessage(ChatColor.GOLD + "" + dineroAmount + " Dinero" + ChatColor.GREEN + " added to your physical wallet.");
        }
    }
    
    // The onPlayerDropItem logic is no longer needed with the new physical currency system.
    // Players should be able to drop items freely.
    
}
