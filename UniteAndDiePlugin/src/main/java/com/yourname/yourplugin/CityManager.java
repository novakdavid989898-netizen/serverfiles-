package com.yourname.yourplugin;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class CityManager {
    private final UniteAndDie plugin;
    private final Map<String, City> cities = new HashMap<>();
    
    public CityManager(UniteAndDie plugin) {
        this.plugin = plugin;
        loadCitiesFromDatabase();
        
        // Start automatic stock replenishment (every 10 minutes)
        startStockReplenishment();
    }
    
    /**
     * Start automatic stock replenishment system
     */
    private void startStockReplenishment() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            replenishLowStock();
        }, 12000L, 12000L); // Run every 10 minutes (12000 ticks)
    }
    
    /**
     * Replenish low stock items automatically
     */
    private void replenishLowStock() {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Find items with low stock (less than 50)
                String selectSql = "SELECT city_name, item_name, item_type, stock_quantity FROM city_items WHERE stock_quantity < 50 AND item_type = 'export'";
                List<String[]> lowStockItems = new ArrayList<>();
                
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    ResultSet rs = selectStmt.executeQuery();
                    while (rs.next()) {
                        lowStockItems.add(new String[]{
                            rs.getString("city_name"),
                            rs.getString("item_name"),
                            String.valueOf(rs.getInt("stock_quantity"))
                        });
                    }
                }
                
                if (!lowStockItems.isEmpty()) {
                    // Replenish stock to 200
                    String updateSql = "UPDATE city_items SET stock_quantity = 200 WHERE city_name = ? AND item_name = ? AND item_type = 'export'";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                        for (String[] item : lowStockItems) {
                            updateStmt.setString(1, item[0]); // city_name
                            updateStmt.setString(2, item[1]); // item_name
                            updateStmt.executeUpdate();
                            
                            // Update cache
                            City city = cities.get(item[0]);
                            if (city != null) {
                                CityItem cityItem = city.getExports().get(item[1]);
                                if (cityItem != null) {
                                    cityItem.setStockQuantity(200);
                                }
                            }
                        }
                    }
                    
                    plugin.getLogger().info("Replenished " + lowStockItems.size() + " low stock items");
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error replenishing stock: " + e.getMessage());
            }
        });
    }
    
    public static class City {
        private String name;
        private String specialization;
        private Location warehouseLocation;
        private Map<String, CityItem> exports = new HashMap<>();
        private Map<String, CityItem> imports = new HashMap<>();
        private Set<UUID> citizens = new HashSet<>();
        
        public City(String name, String specialization) {
            this.name = name;
            this.specialization = specialization;
        }
        
        // Getters and setters
        public String getName() { return name; }
        public String getSpecialization() { return specialization; }
        public Location getWarehouseLocation() { return warehouseLocation; }
        public void setWarehouseLocation(Location location) { this.warehouseLocation = location; }
        public Map<String, CityItem> getExports() { return exports; }
        public Map<String, CityItem> getImports() { return imports; }
        public Set<UUID> getCitizens() { return citizens; }
        
        public boolean isCitizen(UUID playerUuid) {
            return citizens.contains(playerUuid);
        }
        
        public void addCitizen(UUID playerUuid) {
            citizens.add(playerUuid);
        }
        
        public void removeCitizen(UUID playerUuid) {
            citizens.remove(playerUuid);
        }
    }
    
    public static class CityItem {
        private String itemName;
        private double price;
        private int stockQuantity;
        
        public CityItem(String itemName, double price, int stockQuantity) {
            this.itemName = itemName;
            this.price = price;
            this.stockQuantity = stockQuantity;
        }
        
        // Getters and setters
        public String getItemName() { return itemName; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        public int getStockQuantity() { return stockQuantity; }
        public void setStockQuantity(int quantity) { this.stockQuantity = quantity; }
        public void addStock(int amount) { this.stockQuantity += amount; }
        public boolean removeStock(int amount) {
            if (stockQuantity >= amount) {
                stockQuantity -= amount;
                return true;
            }
            return false;
        }
    }
    
    /**
     * Create a new city
     */
    public CompletableFuture<Boolean> createCity(String name, String specialization, Location warehouseLocation) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Check if city already exists
                String checkSql = "SELECT name FROM cities WHERE name = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, name);
                    ResultSet rs = checkStmt.executeQuery();
                    if (rs.next()) {
                        return false; // City already exists
                    }
                }
                
                // Insert new city
                String insertSql = "INSERT INTO cities (name, specialization, warehouse_world, warehouse_x, warehouse_y, warehouse_z) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setString(1, name);
                    insertStmt.setString(2, specialization);
                    insertStmt.setString(3, warehouseLocation.getWorld().getName());
                    insertStmt.setDouble(4, warehouseLocation.getX());
                    insertStmt.setDouble(5, warehouseLocation.getY());
                    insertStmt.setDouble(6, warehouseLocation.getZ());
                    insertStmt.executeUpdate();
                }
                
                // Create city object and add to cache
                City city = new City(name, specialization);
                city.setWarehouseLocation(warehouseLocation);
                cities.put(name, city);
                
                // Initialize default items based on specialization
                initializeDefaultItems(city);
                
                plugin.getLogger().info("Created city: " + name + " (" + specialization + ")");
                return true;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error creating city: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    /**
     * Initialize default items for a city based on specialization
     */
    private void initializeDefaultItems(City city) {
        String spec = city.getSpecialization().toLowerCase();
        
        switch (spec) {
            case "agricultural":
                addCityItem(city.getName(), "wheat_64x", "export", 96.0, 1000);
                addCityItem(city.getName(), "bread_32x", "export", 72.0, 500);
                addCityItem(city.getName(), "carrot_64x", "export", 80.0, 800);
                addCityItem(city.getName(), "potato_64x", "export", 75.0, 800);
                
                addCityItem(city.getName(), "iron_pickaxe", "import", 75.0, 0);
                addCityItem(city.getName(), "coal_64x", "import", 45.0, 0);
                addCityItem(city.getName(), "stone_128x", "import", 32.0, 0);
                break;
                
            case "mining":
                addCityItem(city.getName(), "iron_ingot_32x", "export", 120.0, 800);
                addCityItem(city.getName(), "gold_ingot_16x", "export", 200.0, 200);
                addCityItem(city.getName(), "coal_64x", "export", 25.0, 1500);
                addCityItem(city.getName(), "stone_128x", "export", 20.0, 2000);
                
                addCityItem(city.getName(), "wheat_64x", "import", 80.0, 0);  // Lower price than agricultural export
                addCityItem(city.getName(), "bread_32x", "import", 60.0, 0);  // Lower price than agricultural export
                addCityItem(city.getName(), "oak_log_64x", "import", 85.0, 0);
                break;
                
            case "fishing":
                addCityItem(city.getName(), "cod_32x", "export", 48.0, 600);
                addCityItem(city.getName(), "salmon_32x", "export", 56.0, 400);
                addCityItem(city.getName(), "kelp_64x", "export", 24.0, 800);
                addCityItem(city.getName(), "prismarine_16x", "export", 80.0, 200);
                
                addCityItem(city.getName(), "iron_pickaxe", "import", 75.0, 0);
                addCityItem(city.getName(), "wheat_64x", "import", 110.0, 0);
                addCityItem(city.getName(), "oak_log_64x", "import", 90.0, 0);
                break;
                
            case "industrial":
                addCityItem(city.getName(), "iron_pickaxe", "export", 45.0, 300);
                addCityItem(city.getName(), "iron_sword", "export", 38.0, 200);
                addCityItem(city.getName(), "iron_axe", "export", 42.0, 250);
                addCityItem(city.getName(), "enchanted_book", "export", 150.0, 50);
                
                addCityItem(city.getName(), "iron_ingot_32x", "import", 140.0, 0);
                addCityItem(city.getName(), "coal_64x", "import", 35.0, 0);
                addCityItem(city.getName(), "wheat_64x", "import", 115.0, 0);
                break;
        }
    }
    
    /**
     * Add or update a city item
     */
    public CompletableFuture<Boolean> addCityItem(String cityName, String itemName, String itemType, double price, int stockQuantity) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Insert or update city item
                String sql = "INSERT OR REPLACE INTO city_items (city_name, item_name, item_type, price, stock_quantity) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, cityName);
                    stmt.setString(2, itemName);
                    stmt.setString(3, itemType);
                    stmt.setDouble(4, price);
                    stmt.setInt(5, stockQuantity);
                    stmt.executeUpdate();
                }
                
                // Update cache
                City city = cities.get(cityName);
                if (city != null) {
                    CityItem cityItem = new CityItem(itemName, price, stockQuantity);
                    if ("export".equals(itemType)) {
                        city.getExports().put(itemName, cityItem);
                    } else {
                        city.getImports().put(itemName, cityItem);
                    }
                }
                
                return true;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error adding city item: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    /**
     * Load all cities from database
     */
    private void loadCitiesFromDatabase() {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Load cities
                String citySql = "SELECT * FROM cities";
                try (PreparedStatement cityStmt = conn.prepareStatement(citySql)) {
                    ResultSet cityRs = cityStmt.executeQuery();
                    
                    while (cityRs.next()) {
                        String name = cityRs.getString("name");
                        String specialization = cityRs.getString("specialization");
                        String worldName = cityRs.getString("warehouse_world");
                        double x = cityRs.getDouble("warehouse_x");
                        double y = cityRs.getDouble("warehouse_y");
                        double z = cityRs.getDouble("warehouse_z");
                        
                        City city = new City(name, specialization);
                        
                        // Set warehouse location if world exists
                        if (worldName != null) {
                            World world = Bukkit.getWorld(worldName);
                            if (world != null) {
                                city.setWarehouseLocation(new Location(world, x, y, z));
                            }
                        }
                        
                        cities.put(name, city);
                    }
                }
                
                // Load city items
                String itemSql = "SELECT * FROM city_items";
                try (PreparedStatement itemStmt = conn.prepareStatement(itemSql)) {
                    ResultSet itemRs = itemStmt.executeQuery();
                    
                    while (itemRs.next()) {
                        String cityName = itemRs.getString("city_name");
                        String itemName = itemRs.getString("item_name");
                        String itemType = itemRs.getString("item_type");
                        double price = itemRs.getDouble("price");
                        int stockQuantity = itemRs.getInt("stock_quantity");
                        
                        City city = cities.get(cityName);
                        if (city != null) {
                            CityItem cityItem = new CityItem(itemName, price, stockQuantity);
                            if ("export".equals(itemType)) {
                                city.getExports().put(itemName, cityItem);
                            } else {
                                city.getImports().put(itemName, cityItem);
                            }
                        }
                    }
                }
                
                // Load city citizens
                String citizenSql = "SELECT * FROM city_citizens";
                try (PreparedStatement citizenStmt = conn.prepareStatement(citizenSql)) {
                    ResultSet citizenRs = citizenStmt.executeQuery();
                    
                    while (citizenRs.next()) {
                        String cityName = citizenRs.getString("city_name");
                        String playerUuidStr = citizenRs.getString("player_uuid");
                        UUID playerUuid = UUID.fromString(playerUuidStr);
                        
                        City city = cities.get(cityName);
                        if (city != null) {
                            city.addCitizen(playerUuid);
                        }
                    }
                }
                
                plugin.getLogger().info("Loaded " + cities.size() + " cities from database");
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error loading cities from database: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    /**
     * Add a player as citizen to a city
     */
    public CompletableFuture<Boolean> addCitizen(UUID playerUuid, String cityName, int citizenshipFee) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Check if player is already a citizen of any city
                String checkSql = "SELECT city_name FROM city_citizens WHERE player_uuid = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, playerUuid.toString());
                    ResultSet rs = checkStmt.executeQuery();
                    if (rs.next()) {
                        return false; // Already a citizen
                    }
                }
                
                // Insert citizenship
                String insertSql = "INSERT INTO city_citizens (player_uuid, city_name, citizenship_fee) VALUES (?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setString(1, playerUuid.toString());
                    insertStmt.setString(2, cityName);
                    insertStmt.setInt(3, citizenshipFee);
                    insertStmt.executeUpdate();
                }
                
                // Update cache
                City city = cities.get(cityName);
                if (city != null) {
                    city.addCitizen(playerUuid);
                }
                
                return true;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error adding citizen: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    /**
     * Check if player is near a city warehouse
     */
    public boolean isNearWarehouse(Player player, String cityName) {
        City city = cities.get(cityName);
        if (city == null || city.getWarehouseLocation() == null) {
            return false;
        }
        
        Location warehouseLocation = city.getWarehouseLocation();
        Location playerLocation = player.getLocation();
        
        // Check if in same world
        if (!warehouseLocation.getWorld().equals(playerLocation.getWorld())) {
            return false;
        }
        
        // Check distance (10 blocks)
        return playerLocation.distance(warehouseLocation) <= 10.0;
    }
    
    /**
     * Get city by name
     */
    public City getCity(String name) {
        return cities.get(name);
    }
    
    /**
     * Get all cities
     */
    public Collection<City> getAllCities() {
        return cities.values();
    }
    
    /**
     * Update cache after stock change (called from TradeOrderManager)
     */
    public void updateCacheAfterStockChange(String cityName, String itemName, int stockChange) {
        City city = cities.get(cityName);
        if (city != null) {
            CityItem item = city.getExports().get(itemName);
            if (item != null) {
                int newStock = Math.max(0, item.getStockQuantity() + stockChange);
                item.setStockQuantity(newStock);
                plugin.getLogger().info("Updated cache: " + cityName + " " + itemName + " stock: " + newStock);
            }
        }
    }
    
    /**
     * Get city names
     */
    public Set<String> getCityNames() {
        return cities.keySet();
    }
    
    /**
     * Get player's city (if citizen)
     */
    public String getPlayerCity(UUID playerUuid) {
        for (City city : cities.values()) {
            if (city.isCitizen(playerUuid)) {
                return city.getName();
            }
        }
        return null;
    }
    
    /**
     * Remove stock from city (when players buy)
     */
    public CompletableFuture<Boolean> removeStock(String cityName, String itemName, int amount) {
        return CompletableFuture.supplyAsync(() -> {
            City city = cities.get(cityName);
            if (city == null) return false;
            
            CityItem item = city.getExports().get(itemName);
            if (item == null || !item.removeStock(amount)) {
                return false; // Not enough stock
            }
            
            // Update database
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "UPDATE city_items SET stock_quantity = ? WHERE city_name = ? AND item_name = ? AND item_type = 'export'";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, item.getStockQuantity());
                    stmt.setString(2, cityName);
                    stmt.setString(3, itemName);
                    stmt.executeUpdate();
                }
                return true;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error updating stock: " + e.getMessage());
                // Rollback in-memory change
                item.addStock(amount);
                return false;
            }
        });
    }
    
    /**
     * Add stock to city (when players sell or admin restocks)
     */
    public CompletableFuture<Boolean> addStock(String cityName, String itemName, int amount) {
        return CompletableFuture.supplyAsync(() -> {
            City city = cities.get(cityName);
            if (city == null) return false;
            
            // Check both exports and imports
            CityItem item = city.getExports().get(itemName);
            String itemType = "export";
            if (item == null) {
                item = city.getImports().get(itemName);
                itemType = "import";
            }
            
            if (item == null) return false;
            
            item.addStock(amount);
            
            // Update database
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "UPDATE city_items SET stock_quantity = ? WHERE city_name = ? AND item_name = ? AND item_type = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, item.getStockQuantity());
                    stmt.setString(2, cityName);
                    stmt.setString(3, itemName);
                    stmt.setString(4, itemType);
                    stmt.executeUpdate();
                }
                return true;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error updating stock: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Check if city has enough stock for purchase
     */
    public boolean hasStock(String cityName, String itemName, int amount) {
        City city = cities.get(cityName);
        if (city == null) return false;
        
        CityItem item = city.getExports().get(itemName);
        return item != null && item.getStockQuantity() >= amount;
    }
    
    /**
     * Get current stock level
     */
    public int getStock(String cityName, String itemName) {
        City city = cities.get(cityName);
        if (city == null) return 0;
        
        CityItem item = city.getExports().get(itemName);
        if (item == null) {
            item = city.getImports().get(itemName);
        }
        
        return item != null ? item.getStockQuantity() : 0;
    }
    
    /**
     * Update warehouse location for a city
     */
    public CompletableFuture<Boolean> setWarehouseLocation(String cityName, Location location) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "UPDATE cities SET warehouse_world = ?, warehouse_x = ?, warehouse_y = ?, warehouse_z = ? WHERE name = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, location.getWorld().getName());
                    stmt.setDouble(2, location.getX());
                    stmt.setDouble(3, location.getY());
                    stmt.setDouble(4, location.getZ());
                    stmt.setString(5, cityName);
                    
                    int updated = stmt.executeUpdate();
                    if (updated > 0) {
                        // Update cache
                        City city = cities.get(cityName);
                        if (city != null) {
                            city.setWarehouseLocation(location);
                        }
                        return true;
                    }
                }
                return false;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error setting warehouse location: " + e.getMessage());
                e.printStackTrace();
                return false;
            }
        });
    }
    
    
    /**
     * Get citizenship benefits for a player in a city
     */
    public CitizenshipBenefits getCitizenshipBenefits(UUID playerUuid, String cityName) {
        City city = getCity(cityName);
        if (city == null || !city.isCitizen(playerUuid)) {
            return new CitizenshipBenefits(false, 0.0, 0.0, false);
        }
        
        return new CitizenshipBenefits(
            true,           // isCitizen
            0.10,          // purchaseDiscount (10%)
            0.10,          // sellBonus (10%)
            true           // priorityAccess
        );
    }
    
    /**
     * Citizenship benefits data class
     */
    public static class CitizenshipBenefits {
        public final boolean isCitizen;
        public final double purchaseDiscount;
        public final double sellBonus;
        public final boolean priorityAccess;
        
        public CitizenshipBenefits(boolean isCitizen, double purchaseDiscount, double sellBonus, boolean priorityAccess) {
            this.isCitizen = isCitizen;
            this.purchaseDiscount = purchaseDiscount;
            this.sellBonus = sellBonus;
            this.priorityAccess = priorityAccess;
        }
    }
    
    /**
     * Remove export item from city
     */
    public CompletableFuture<Boolean> removeExportItem(String cityName, String itemName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Remove from database
                String sql = "DELETE FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = 'export'";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, cityName);
                    stmt.setString(2, itemName);
                    int affected = stmt.executeUpdate();
                    
                    if (affected > 0) {
                        // Remove from cache
                        City city = cities.get(cityName);
                        if (city != null) {
                            city.getExports().remove(itemName);
                        }
                        return true;
                    }
                }
                return false;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing export item: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Remove import item from city
     */
    public CompletableFuture<Boolean> removeImportItem(String cityName, String itemName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Remove from database
                String sql = "DELETE FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = 'import'";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, cityName);
                    stmt.setString(2, itemName);
                    int affected = stmt.executeUpdate();
                    
                    if (affected > 0) {
                        // Remove from cache
                        City city = cities.get(cityName);
                        if (city != null) {
                            city.getImports().remove(itemName);
                        }
                        return true;
                    }
                }
                return false;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing import item: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Set stock for a specific item
     */
    public CompletableFuture<Boolean> setStock(String cityName, String itemName, int amount) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Update database
                String sql = "UPDATE city_items SET stock_quantity = ? WHERE city_name = ? AND item_name = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, amount);
                    stmt.setString(2, cityName);
                    stmt.setString(3, itemName);
                    int affected = stmt.executeUpdate();
                    
                    if (affected > 0) {
                        // Update cache
                        City city = cities.get(cityName);
                        if (city != null) {
                            CityItem exportItem = city.getExports().get(itemName);
                            if (exportItem != null) {
                                exportItem.setStockQuantity(amount);
                            } else {
                                CityItem importItem = city.getImports().get(itemName);
                                if (importItem != null) {
                                    importItem.setStockQuantity(amount);
                                }
                            }
                        }
                        return true;
                    }
                }
                return false;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error setting stock: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Restock all items in a city to default levels
     */
    public CompletableFuture<Boolean> restockCity(String cityName) {
        return CompletableFuture.supplyAsync(() -> {
            City city = cities.get(cityName);
            if (city == null) return false;
            
            try (Connection conn = plugin.getNewConnection()) {
                // Get default stock levels based on specialization
                Map<String, Integer> defaultStocks = getDefaultStockLevels(city.getSpecialization());
                
                for (Map.Entry<String, Integer> entry : defaultStocks.entrySet()) {
                    String itemName = entry.getKey();
                    int defaultStock = entry.getValue();
                    
                    // Update database
                    String sql = "UPDATE city_items SET stock_quantity = ? WHERE city_name = ? AND item_name = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setInt(1, defaultStock);
                        stmt.setString(2, cityName);
                        stmt.setString(3, itemName);
                        stmt.executeUpdate();
                    }
                    
                    // Update cache
                    CityItem exportItem = city.getExports().get(itemName);
                    if (exportItem != null) {
                        exportItem.setStockQuantity(defaultStock);
                    }
                }
                
                return true;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error restocking city: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Get default stock levels for specialization
     */
    private Map<String, Integer> getDefaultStockLevels(String specialization) {
        Map<String, Integer> defaults = new HashMap<>();
        
        switch (specialization.toLowerCase()) {
            case "agricultural":
                defaults.put("wheat_64x", 1200);
                defaults.put("bread_32x", 800);
                defaults.put("carrot_64x", 1000);
                defaults.put("potato_64x", 1000);
                break;
            case "mining":
                defaults.put("iron_ingot_32x", 800);
                defaults.put("gold_ingot_16x", 200);
                defaults.put("coal_64x", 1500);
                defaults.put("stone_128x", 2000);
                break;
            case "fishing":
                defaults.put("cod_32x", 600);
                defaults.put("salmon_32x", 400);
                defaults.put("kelp_64x", 800);
                defaults.put("prismarine_16x", 200);
                break;
            case "trading":
                defaults.put("emerald_16x", 300);
                defaults.put("enchanted_book", 100);
                defaults.put("diamond_8x", 150);
                defaults.put("gold_ingot_32x", 400);
                break;
            case "crafting":
                defaults.put("iron_pickaxe", 200);
                defaults.put("iron_sword", 150);
                defaults.put("iron_axe", 180);
                defaults.put("enchanted_book", 120);
                break;
        }
        
        return defaults;
    }
    
    /**
     * Record a purchase for dynamic pricing
     */
    public void recordPurchase(String cityName, String itemName, int quantity) {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Update demand (increases price)
                String sql = "UPDATE city_items SET weekly_sold = weekly_sold + ?, last_price_update = CURRENT_TIMESTAMP WHERE city_name = ? AND item_name = ? AND item_type = 'export'";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, quantity);
                    stmt.setString(2, cityName);
                    stmt.setString(3, itemName);
                    stmt.executeUpdate();
                }
                
                // Update price based on new demand
                updateItemPrice(cityName, itemName, "export");
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error recording purchase: " + e.getMessage());
            }
        });
    }
    
    /**
     * Record a sale for dynamic pricing
     */
    public void recordSale(String cityName, String itemName, int quantity) {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Update supply (decreases price for imports, increases for exports)
                String sql = "UPDATE city_items SET weekly_bought = weekly_bought + ?, last_price_update = CURRENT_TIMESTAMP WHERE city_name = ? AND item_name = ? AND item_type = 'import'";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, quantity);
                    stmt.setString(2, cityName);
                    stmt.setString(3, itemName);
                    stmt.executeUpdate();
                }
                
                // Update price based on new supply
                updateItemPrice(cityName, itemName, "import");
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error recording sale: " + e.getMessage());
            }
        });
    }
    
    /**
     * Update item price based on supply and demand
     */
    private void updateItemPrice(String cityName, String itemName, String itemType) {
        try (Connection conn = plugin.getNewConnection()) {
            // Get current data
            String sql = "SELECT base_price, weekly_sold, weekly_bought FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, cityName);
                stmt.setString(2, itemName);
                stmt.setString(3, itemType);
                ResultSet rs = stmt.executeQuery();
                
                if (rs.next()) {
                    double basePrice = rs.getDouble("base_price");
                    int weeklySold = rs.getInt("weekly_sold");
                    int weeklyBought = rs.getInt("weekly_bought");
                    
                    // Calculate new price using supply/demand formula
                    double newPrice = calculateDynamicPrice(basePrice, weeklySold, weeklyBought, itemType);
                    
                    // Update price in database
                    String updateSql = "UPDATE city_items SET price = ? WHERE city_name = ? AND item_name = ? AND item_type = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                        updateStmt.setDouble(1, newPrice);
                        updateStmt.setString(2, cityName);
                        updateStmt.setString(3, itemName);
                        updateStmt.setString(4, itemType);
                        updateStmt.executeUpdate();
                    }
                    
                    // Update cache
                    City city = cities.get(cityName);
                    if (city != null) {
                        CityItem item = "export".equals(itemType) ? 
                            city.getExports().get(itemName) : 
                            city.getImports().get(itemName);
                        if (item != null) {
                            item.setPrice(newPrice);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error updating item price: " + e.getMessage());
        }
    }
    
    /**
     * Calculate dynamic price based on supply and demand
     */
    private double calculateDynamicPrice(double basePrice, int weeklySold, int weeklyBought, String itemType) {
        // Balance factor - higher means less price volatility
        double balanceFactor = 100.0;
        
        if ("export".equals(itemType)) {
            // For exports: high demand (sold) increases price, high supply (stock) decreases price
            double demandFactor = weeklySold / balanceFactor;
            return basePrice * (1.0 + demandFactor);
        } else {
            // For imports: high supply (bought from players) decreases price
            double supplyFactor = weeklyBought / balanceFactor;
            return basePrice * (1.0 - (supplyFactor * 0.5)); // Less volatile for imports
        }
    }
    
    /**
     * Reset weekly counters (should be called weekly)
     */
    public CompletableFuture<Void> resetWeeklyCounters() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "UPDATE city_items SET weekly_sold = 0, weekly_bought = 0";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.executeUpdate();
                }
                plugin.getLogger().info("Reset weekly trade counters for dynamic pricing");
            } catch (SQLException e) {
                plugin.getLogger().severe("Error resetting weekly counters: " + e.getMessage());
            }
        });
    }
    
    /**
     * Get market trend for an item
     */
    public MarketTrend getMarketTrend(String cityName, String itemName, String itemType) {
        try (Connection conn = plugin.getNewConnection()) {
            String sql = "SELECT base_price, price, weekly_sold, weekly_bought FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, cityName);
                stmt.setString(2, itemName);
                stmt.setString(3, itemType);
                ResultSet rs = stmt.executeQuery();
                
                if (rs.next()) {
                    double basePrice = rs.getDouble("base_price");
                    double currentPrice = rs.getDouble("price");
                    int weeklySold = rs.getInt("weekly_sold");
                    int weeklyBought = rs.getInt("weekly_bought");
                    
                    // Determine trend
                    double priceChange = ((currentPrice - basePrice) / basePrice) * 100;
                    TrendDirection direction;
                    
                    if (priceChange > 5) {
                        direction = TrendDirection.RISING;
                    } else if (priceChange < -5) {
                        direction = TrendDirection.FALLING;
                    } else {
                        direction = TrendDirection.STABLE;
                    }
                    
                    return new MarketTrend(direction, priceChange, weeklySold + weeklyBought);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting market trend: " + e.getMessage());
        }
        
        return new MarketTrend(TrendDirection.STABLE, 0.0, 0);
    }
    
    /**
     * Market trend data class
     */
    public static class MarketTrend {
        public final TrendDirection direction;
        public final double priceChangePercent;
        public final int weeklyVolume;
        
        public MarketTrend(TrendDirection direction, double priceChangePercent, int weeklyVolume) {
            this.direction = direction;
            this.priceChangePercent = priceChangePercent;
            this.weeklyVolume = weeklyVolume;
        }
    }
    
    /**
     * Trend direction enum
     */
    public enum TrendDirection {
        RISING("📈", ChatColor.GREEN),
        FALLING("📉", ChatColor.RED),
        STABLE("➡️", ChatColor.YELLOW);
        
        public final String icon;
        public final ChatColor color;
        
        TrendDirection(String icon, ChatColor color) {
            this.icon = icon;
            this.color = color;
        }
    }
    
    /**
     * Delete a city and all associated data
     */
    public CompletableFuture<Boolean> deleteCity(String cityName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Delete from all tables
                String[] tables = {"city_citizens", "city_items", "trade_orders", "cities"};
                
                for (String table : tables) {
                    String sql = "DELETE FROM " + table + " WHERE city_name = ?";
                    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                        stmt.setString(1, cityName);
                        stmt.executeUpdate();
                    }
                }
                
                // Remove from cache
                cities.remove(cityName);
                
                return true;
            } catch (SQLException e) {
                plugin.getLogger().severe("Error deleting city: " + e.getMessage());
                return false;
            }
        });
    }
}
