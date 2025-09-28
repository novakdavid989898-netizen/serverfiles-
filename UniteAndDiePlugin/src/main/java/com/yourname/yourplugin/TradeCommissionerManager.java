package com.yourname.yourplugin;

import org.bukkit.Location;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Entity;
import org.bukkit.World;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class TradeCommissionerManager {
    private final UniteAndDie plugin;
    private final Map<UUID, String> tradeCommissioners = new HashMap<>(); // NPC UUID -> City Name
    
    public TradeCommissionerManager(UniteAndDie plugin) {
        this.plugin = plugin;
    }
    
    /**
     * Spawn a Trade Commissioner for a city
     */
    public CompletableFuture<Villager> spawnTradeCommissioner(Location location, String cityName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Spawn the villager on the main thread
                return plugin.getServer().getScheduler().callSyncMethod(plugin, () -> {
                    Villager commissioner = location.getWorld().spawn(location, Villager.class);
                    
                    // Configure the Trade Commissioner
                    commissioner.setCustomName(ChatColor.GOLD + cityName + " Trade Commissioner");
                    commissioner.setCustomNameVisible(true);
                    commissioner.setProfession(Villager.Profession.CARTOGRAPHER);
                    commissioner.setVillagerType(Villager.Type.PLAINS);
                    commissioner.setVillagerLevel(1);
                    commissioner.setVillagerExperience(0);
                    commissioner.setAI(false);
                    commissioner.setPersistent(true);
                    commissioner.setInvulnerable(true);
                    commissioner.setRecipes(new ArrayList<>()); // No vanilla trades
                    
                    // Store in memory
                    tradeCommissioners.put(commissioner.getUniqueId(), cityName);
                    
                    // Save to database asynchronously
                    saveTradeCommissionerToDatabase(commissioner.getUniqueId(), cityName, location);
                    
                    plugin.getLogger().info("Spawned Trade Commissioner for " + cityName + " at " + 
                        location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ());
                    
                    return commissioner;
                }).get();
                
            } catch (Exception e) {
                plugin.getLogger().severe("Error spawning Trade Commissioner: " + e.getMessage());
                e.printStackTrace();
                return null;
            }
        });
    }
    
    /**
     * Save Trade Commissioner to database
     */
    private void saveTradeCommissionerToDatabase(UUID npcUuid, String cityName, Location location) {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "INSERT OR REPLACE INTO trade_commissioners (npc_uuid, city_name, world_name, x, y, z) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, npcUuid.toString());
                    stmt.setString(2, cityName);
                    stmt.setString(3, location.getWorld().getName());
                    stmt.setDouble(4, location.getX());
                    stmt.setDouble(5, location.getY());
                    stmt.setDouble(6, location.getZ());
                    stmt.executeUpdate();
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error saving Trade Commissioner to database: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    /**
     * Check if an entity is a Trade Commissioner
     */
    public boolean isTradeCommissioner(Entity entity) {
        if (!(entity instanceof Villager)) {
            return false;
        }
        
        Villager villager = (Villager) entity;
        String customName = villager.getCustomName();
        
        if (customName == null) {
            return false;
        }
        
        // Check if name contains "Trade Commissioner"
        return customName.contains("Trade Commissioner");
    }
    
    /**
     * Get city name for a Trade Commissioner
     */
    public String getCommissionerCity(Entity entity) {
        if (!isTradeCommissioner(entity)) {
            return null;
        }
        
        // First check memory cache
        String cityName = tradeCommissioners.get(entity.getUniqueId());
        if (cityName != null) {
            return cityName;
        }
        
        // If not in cache, check database
        try (Connection conn = plugin.getNewConnection()) {
            String sql = "SELECT city_name FROM trade_commissioners WHERE npc_uuid = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, entity.getUniqueId().toString());
                ResultSet rs = stmt.executeQuery();
                
                if (rs.next()) {
                    cityName = rs.getString("city_name");
                    // Add to cache for future lookups
                    tradeCommissioners.put(entity.getUniqueId(), cityName);
                    return cityName;
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting commissioner city from database: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }
    
    /**
     * Remove a Trade Commissioner
     */
    public CompletableFuture<Boolean> removeTradeCommissioner(UUID npcUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Remove from world (on main thread)
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    for (World world : plugin.getServer().getWorlds()) {
                        for (Entity entity : world.getEntities()) {
                            if (entity.getUniqueId().equals(npcUuid) && isTradeCommissioner(entity)) {
                                entity.remove();
                                plugin.getLogger().info("Removed Trade Commissioner: " + entity.getCustomName());
                                break;
                            }
                        }
                    }
                });
                
                // Remove from memory
                tradeCommissioners.remove(npcUuid);
                
                // Remove from database
                try (Connection conn = plugin.getNewConnection()) {
                    String sql = "DELETE FROM trade_commissioners WHERE npc_uuid = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setString(1, npcUuid.toString());
                        int deleted = stmt.executeUpdate();
                        return deleted > 0;
                    }
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing Trade Commissioner: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    /**
     * Remove all Trade Commissioners for a city
     */
    public CompletableFuture<Integer> removeAllTradeCommissioners(String cityName) {
        return CompletableFuture.supplyAsync(() -> {
            int removedCount = 0;
            
            try {
                // Get all commissioners for this city from database
                List<UUID> commissionerUuids = new ArrayList<>();
                
                try (Connection conn = plugin.getNewConnection()) {
                    String sql = "SELECT npc_uuid FROM trade_commissioners WHERE city_name = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setString(1, cityName);
                        ResultSet rs = stmt.executeQuery();
                        
                        while (rs.next()) {
                            String uuidStr = rs.getString("npc_uuid");
                            try {
                                commissionerUuids.add(UUID.fromString(uuidStr));
                            } catch (IllegalArgumentException e) {
                                plugin.getLogger().warning("Invalid UUID in database: " + uuidStr);
                            }
                        }
                    }
                }
                
                // Remove each commissioner
                for (UUID uuid : commissionerUuids) {
                    if (removeTradeCommissioner(uuid).join()) {
                        removedCount++;
                    }
                }
                
                plugin.getLogger().info("Removed " + removedCount + " Trade Commissioners for city: " + cityName);
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing Trade Commissioners for city: " + e.getMessage());
                e.printStackTrace();
            }
            
            return removedCount;
        });
    }
    
    /**
     * Remove all Trade Commissioners from the server
     */
    public CompletableFuture<Integer> removeAllTradeCommissioners() {
        return CompletableFuture.supplyAsync(() -> {
            int removedCount = 0;
            
            try {
                // Remove from world (on main thread)
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    for (World world : plugin.getServer().getWorlds()) {
                        Iterator<Entity> entityIterator = world.getEntities().iterator();
                        while (entityIterator.hasNext()) {
                            Entity entity = entityIterator.next();
                            if (isTradeCommissioner(entity)) {
                                entity.remove();
                                plugin.getLogger().info("Removed Trade Commissioner: " + entity.getCustomName());
                            }
                        }
                    }
                });
                
                // Clear memory cache
                int memoryCacheSize = tradeCommissioners.size();
                tradeCommissioners.clear();
                
                // Clear database
                try (Connection conn = plugin.getNewConnection()) {
                    String sql = "DELETE FROM trade_commissioners";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        removedCount = stmt.executeUpdate();
                    }
                }
                
                plugin.getLogger().info("Removed all Trade Commissioners. Database: " + removedCount + ", Cache: " + memoryCacheSize);
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing all Trade Commissioners: " + e.getMessage());
                e.printStackTrace();
            }
            
            return removedCount;
        });
    }
    
    /**
     * Load Trade Commissioners from database on startup
     */
    public void loadTradeCommissionersFromDatabase() {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "SELECT * FROM trade_commissioners";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    ResultSet rs = stmt.executeQuery();
                    
                    while (rs.next()) {
                        String npcUuidStr = rs.getString("npc_uuid");
                        String cityName = rs.getString("city_name");
                        
                        try {
                            UUID npcUuid = UUID.fromString(npcUuidStr);
                            tradeCommissioners.put(npcUuid, cityName);
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid Trade Commissioner UUID in database: " + npcUuidStr);
                        }
                    }
                }
                
                plugin.getLogger().info("Loaded " + tradeCommissioners.size() + " Trade Commissioners from database");
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error loading Trade Commissioners from database: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    /**
     * Get all Trade Commissioners for debugging
     */
    public Map<UUID, String> getAllTradeCommissioners() {
        return new HashMap<>(tradeCommissioners);
    }
    
    /**
     * Check if player is near a Trade Commissioner for a specific city
     */
    public boolean isNearCommissioner(Player player, String cityName) {
        for (Entity entity : player.getWorld().getEntities()) {
            if (isTradeCommissioner(entity)) {
                String commissionerCity = getCommissionerCity(entity);
                if (cityName.equals(commissionerCity)) {
                    double distance = entity.getLocation().distance(player.getLocation());
                    if (distance <= 10.0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
