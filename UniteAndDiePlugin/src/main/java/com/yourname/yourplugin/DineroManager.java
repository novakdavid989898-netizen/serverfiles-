package com.yourname.yourplugin;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;

public class DineroManager {

    private final JavaPlugin plugin;
    private final UniteAndDie main;

    public DineroManager(JavaPlugin plugin, UniteAndDie main) {
        this.plugin = plugin;
        this.main = main;
    }

    public CompletableFuture<Integer> getBalance(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT balance FROM player_balances WHERE uuid = ?";
            try (Connection conn = main.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, uuid.toString());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    return rs.getInt("balance");
                } else {
                    // Player not in DB, add them with 0 balance
                    String insertSql = "INSERT OR IGNORE INTO player_balances (uuid, balance) VALUES (?, 0)";
                     try (PreparedStatement insertPstmt = conn.prepareStatement(insertSql)) {
                        insertPstmt.setString(1, uuid.toString());
                        insertPstmt.executeUpdate();
                    }
                    return 0;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Database error in getBalance: " + e.getMessage());
                return 0; // Return default value on error
            }
        });
    }

    public CompletableFuture<Boolean> setBalance(UUID uuid, int amount) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = main.getNewConnection()) {
                // First try to update existing record
                String updateSql = "UPDATE player_balances SET balance = ? WHERE uuid = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setInt(1, amount);
                    updateStmt.setString(2, uuid.toString());
                    int rowsUpdated = updateStmt.executeUpdate();
                    
                    if (rowsUpdated > 0) {
                        return true; // Successfully updated existing record
                    }
                }
                
                // If no rows were updated, insert new record
                String insertSql = "INSERT INTO player_balances (uuid, balance) VALUES (?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setString(1, uuid.toString());
                    insertStmt.setInt(2, amount);
                    insertStmt.executeUpdate();
                    return true;
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Database error in setBalance: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    public CompletableFuture<Boolean> addBalance(UUID uuid, int amount) {
        return getBalance(uuid).thenCompose(currentBalance -> {
            return setBalance(uuid, currentBalance + amount);
        });
    }

    public CompletableFuture<Boolean> removeBalance(UUID uuid, int amount) {
        return getBalance(uuid).thenCompose(currentBalance -> {
            if (currentBalance < amount) {
                return CompletableFuture.completedFuture(false); // Not enough funds
            }
            return setBalance(uuid, currentBalance - amount);
        });
    }

    public CompletableFuture<UUID> getUUIDFromName(String name) {
        return CompletableFuture.supplyAsync(() -> {
            OfflinePlayer player = Bukkit.getOfflinePlayer(name);
            return player != null ? player.getUniqueId() : null;
        });
    }
    
    /**
     * Count physical Dinero items in player's inventory
     */
    public int countPhysicalDinero(Player player) {
        int count = 0;
        Inventory inventory = player.getInventory();
        
        for (ItemStack item : inventory.getContents()) {
            if (UniteAndDie.isDineroItem(item)) {
                count += item.getAmount();
            }
        }
        
        return count;
    }
    
    /**
     * Remove physical Dinero from player's inventory
     */
    public boolean removePhysicalDinero(Player player, int amount) {
        if (countPhysicalDinero(player) < amount) {
            return false;
        }
        
        Inventory inventory = player.getInventory();
        int remaining = amount;
        
        for (int i = 0; i < inventory.getSize() && remaining > 0; i++) {
            ItemStack item = inventory.getItem(i);
            if (UniteAndDie.isDineroItem(item)) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    // Remove entire stack
                    inventory.setItem(i, null);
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
     * Give physical Dinero to player
     */
    public void givePhysicalDinero(Player player, int amount) {
        while (amount > 0) {
            int stackSize = Math.min(amount, 64); // Max stack size for gold nuggets
            ItemStack dineroStack = UniteAndDie.createDineroItem(stackSize);
            
            // Try to add to inventory, drop if full
            if (player.getInventory().firstEmpty() != -1) {
                player.getInventory().addItem(dineroStack);
            } else {
                player.getWorld().dropItem(player.getLocation(), dineroStack);
            }
            
            amount -= stackSize;
        }
    }
}
