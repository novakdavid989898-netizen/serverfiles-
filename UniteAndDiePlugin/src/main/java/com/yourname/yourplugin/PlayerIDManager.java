package com.yourname.yourplugin;

import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class PlayerIDManager {
    
    private final UniteAndDie plugin;
    
    // Characters for ID generation (avoiding confusing chars like 0/O, 1/I/l)
    private static final String ID_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int ID_LENGTH = 9;
    private final Random random = new Random();
    
    public PlayerIDManager(UniteAndDie plugin) {
        this.plugin = plugin;
    }
    
    /**
     * Get or generate a player ID for the given player
     * @param player The player to get/generate ID for
     * @return CompletableFuture with the player ID
     */
    public CompletableFuture<String> getOrGeneratePlayerID(Player player) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                
                // First, check if player already has an ID
                String existingID = getExistingPlayerID(conn, player.getUniqueId());
                if (existingID != null) {
                    return existingID;
                }
                
                // Generate a new unique ID
                String newID = generateUniquePlayerID(conn);
                
                // Store the new ID
                storePlayerID(conn, player.getUniqueId(), newID);
                
                plugin.getLogger().info("Generated new Player ID for " + player.getName() + ": " + newID);
                return newID;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error managing Player ID for " + player.getName() + ": " + e.getMessage());
                return null;
            }
        });
    }
    
    /**
     * Get player UUID by their Player ID
     * @param playerID The 9-character player ID
     * @return CompletableFuture with the player UUID
     */
    public CompletableFuture<UUID> getPlayerUUIDByID(String playerID) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "SELECT uuid FROM player_balances WHERE player_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, playerID.toUpperCase());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            return UUID.fromString(rs.getString("uuid"));
                        }
                        return null;
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error getting UUID for Player ID " + playerID + ": " + e.getMessage());
                return null;
            }
        });
    }
    
    /**
     * Check if a Player ID exists in the system
     * @param playerID The 9-character player ID
     * @return CompletableFuture with boolean result
     */
    public CompletableFuture<Boolean> playerIDExists(String playerID) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "SELECT COUNT(*) FROM player_balances WHERE player_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, playerID.toUpperCase());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        return rs.next() && rs.getInt(1) > 0;
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error checking Player ID existence: " + e.getMessage());
                return false;
            }
        });
    }
    
    private String getExistingPlayerID(Connection conn, UUID playerUUID) throws SQLException {
        String sql = "SELECT player_id FROM player_balances WHERE uuid = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerUUID.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("player_id");
                }
                return null;
            }
        }
    }
    
    private String generateUniquePlayerID(Connection conn) throws SQLException {
        String newID;
        int attempts = 0;
        int maxAttempts = 100; // Prevent infinite loop
        
        do {
            newID = generateRandomID();
            attempts++;
            
            if (attempts > maxAttempts) {
                throw new SQLException("Could not generate unique Player ID after " + maxAttempts + " attempts");
            }
            
        } while (isPlayerIDTaken(conn, newID));
        
        return newID;
    }
    
    private String generateRandomID() {
        StringBuilder id = new StringBuilder(ID_LENGTH);
        
        for (int i = 0; i < ID_LENGTH; i++) {
            int index = random.nextInt(ID_CHARS.length());
            id.append(ID_CHARS.charAt(index));
        }
        
        return id.toString();
    }
    
    private boolean isPlayerIDTaken(Connection conn, String playerID) throws SQLException {
        String sql = "SELECT COUNT(*) FROM player_balances WHERE player_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerID);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    
    private void storePlayerID(Connection conn, UUID playerUUID, String playerID) throws SQLException {
        // First ensure the player exists in the balances table
        String insertSQL = "INSERT OR IGNORE INTO player_balances (uuid, balance) VALUES (?, 0)";
        try (PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {
            insertStmt.setString(1, playerUUID.toString());
            insertStmt.executeUpdate();
        }
        
        // Then update with the Player ID
        String updateSQL = "UPDATE player_balances SET player_id = ? WHERE uuid = ?";
        try (PreparedStatement updateStmt = conn.prepareStatement(updateSQL)) {
            updateStmt.setString(1, playerID);
            updateStmt.setString(2, playerUUID.toString());
            updateStmt.executeUpdate();
        }
    }
}
