package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.MerchantInventory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JobInteractionListener implements Listener {
    
    private final UniteAndDie plugin;
    private final JobManager jobManager;
    private final MerchantManager merchantManager;
    
    public JobInteractionListener(UniteAndDie plugin, JobManager jobManager, MerchantManager merchantManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
        this.merchantManager = merchantManager;
    }
    
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        // We only care about the main hand right-click interaction.
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Entity entity = event.getRightClicked();
        Player player = event.getPlayer();
        
        // --- FIX: Check if the clicked entity is any known merchant first ---
        if (merchantManager.isDineroMerchant(entity)) {
            // If it's a merchant, do nothing and let the trade window open.
            return;
        }

        // Check if it's a villager
        if (!(entity instanceof Villager)) {
            return;
        }
        
        Villager villager = (Villager) entity;
        plugin.getLogger().info("DEBUG: Player " + player.getName() + " right-clicked villager with UUID: " + entity.getUniqueId());
        plugin.getLogger().info("DEBUG: Villager custom name: " + (villager.getCustomName() != null ? villager.getCustomName() : "null"));
        
        // Check if this villager is a registered job master from our database.
        String jobType = getJobTypeForNPC(entity.getUniqueId().toString());
        plugin.getLogger().info("DEBUG: Database lookup result for UUID " + entity.getUniqueId() + " = " + (jobType != null ? jobType : "null"));
        
        if (jobType != null) {
            // This IS a Job Master. Cancel the default Villager GUI immediately.
            plugin.getLogger().info("DEBUG: Found Job Master of type " + jobType + ", cancelling event and handling job interaction");
            event.setCancelled(true);
            
            // Now, handle our custom job interaction logic.
            handleJobInteraction(player, jobType, villager);
        } else {
            plugin.getLogger().info("DEBUG: Villager is NOT a Job Master, allowing normal trade interaction");
        }
        // If it's a regular villager (jobType is null), we do nothing and let the trade window open.
    }
    
    /**
     * Emergency fallback: If somehow a merchant inventory opens for a Job Master, close it immediately.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        
        if (!(event.getInventory() instanceof MerchantInventory)) {
            return;
        }
        
        MerchantInventory merchantInv = (MerchantInventory) event.getInventory();
        if (merchantInv.getMerchant() instanceof Villager) {
            Villager villager = (Villager) merchantInv.getMerchant();
            String jobType = getJobTypeForNPC(villager.getUniqueId().toString());
            
            if (jobType != null) {
                // This is a Job Master's trade window - close it immediately!
                event.setCancelled(true);
                Player player = (Player) event.getPlayer();
                player.sendMessage(ChatColor.GOLD + "[TIP] " + ChatColor.YELLOW + "Right-click me to interact with job deliveries, not to trade!");
                
                // Force-close any GUI that might have opened
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    player.closeInventory();
                });
            }
        }
    }
    
    
    /**
     * Prevents players from hurting Job Masters and handles left-click interaction.
     */
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Villager)) {
            return; // The entity being damaged is not a Villager
        }
        
        if (!(event.getDamager() instanceof Player)) {
            return; // The one causing damage is not a Player
        }
        
        Villager villager = (Villager) event.getEntity();
        Player player = (Player) event.getDamager();
        
        // Check if this villager is a job master
        String jobType = getJobTypeForNPC(villager.getUniqueId().toString());
        if (jobType != null) {
            // It's a job master, so cancel the damage.
            event.setCancelled(true); 
            
            // Inform the player how to interact correctly.
            player.sendMessage(ChatColor.GOLD + "[TIP] " + ChatColor.YELLOW + "Right-click me to make a delivery or check job info!");
        }
    }
    
    private void handleJobInteraction(Player player, String jobType, Villager jobMaster) {
        // Check if player is sneaking - show info instead of delivery
        if (player.isSneaking()) {
            showJobInfo(player, jobType);
            return;
        }
        
        // Handle delivery
        player.sendMessage(ChatColor.YELLOW + "Processing delivery...");
        
        jobManager.handleDelivery(player, jobType).thenAccept(result -> {
            player.sendMessage(result);
            
            // Make the villager "speak"
            if (result.contains("Delivery completed")) {
                String[] thankYouMessages = {
                    "Excellent work! Come back in 2 days.",
                    "Perfect! Your dedication is appreciated.",
                    "Well done! I'll have more work soon.",
                    "Great job! See you in a couple days.",
                    "Outstanding! Keep up the good work."
                };
                String message = thankYouMessages[(int) (Math.random() * thankYouMessages.length)];
                player.sendMessage(ChatColor.ITALIC + "" + ChatColor.GRAY + jobMaster.getCustomName() + " says: \"" + message + "\"");
            } else if (result.contains("You need")) {
                String[] needMoreMessages = {
                    "Come back when you have what I need.",
                    "I can't pay you without the full delivery.",
                    "Bring me everything on the list, then we can talk.",
                    "No partial deliveries - I need the full amount."
                };
                String message = needMoreMessages[(int) (Math.random() * needMoreMessages.length)];
                player.sendMessage(ChatColor.ITALIC + "" + ChatColor.GRAY + jobMaster.getCustomName() + " says: \"" + message + "\"");
            } else if (result.contains("don't work for me")) {
                String[] notEmployedMessages = {
                    "I don't know you. Are you looking for work?",
                    "You're not one of my workers. Want a job?",
                    "I only deal with my employees. Interested in working?",
                    "Are you here about the job opening?"
                };
                String message = notEmployedMessages[(int) (Math.random() * notEmployedMessages.length)];
                player.sendMessage(ChatColor.ITALIC + "" + ChatColor.GRAY + jobMaster.getCustomName() + " says: \"" + message + "\"");
                player.sendMessage(ChatColor.GOLD + "Tip: Use /job take " + jobType + " to work for this master!");
            }
        });
    }
    
    private void showJobInfo(Player player, String jobType) {
        player.sendMessage(ChatColor.GOLD + "=== JOB MASTER INFO ===");
        player.sendMessage(ChatColor.YELLOW + "Job Type: " + ChatColor.WHITE + jobType.substring(0, 1).toUpperCase() + jobType.substring(1));
        player.sendMessage(ChatColor.YELLOW + "Right-click: " + ChatColor.WHITE + "Deliver items (if you work here)");
        player.sendMessage(ChatColor.YELLOW + "Commands: " + ChatColor.WHITE + "/job take " + jobType + " to start working");
        player.sendMessage(ChatColor.GRAY + "Sneak + right-click to see this info again");
    }
    
    private String getJobTypeForNPC(String npcUuid) {
        try (Connection conn = plugin.getNewConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT job_type FROM job_npcs WHERE npc_uuid = ?")) {
            
            pstmt.setString(1, npcUuid);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("job_type");
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting job type for NPC: " + e.getMessage());
        }
        
        return null;
    }
}
