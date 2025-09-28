package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class TradeOrderManager {
    private final UniteAndDie plugin;
    private final DineroManager dineroManager;
    private final CityManager cityManager;
    
    public enum DeliveryType {
        INSTANT(1.5, 0),     // +50% cost, immediate
        STANDARD(1.0, 300),  // Normal cost, 5 minutes  
        BULK(0.8, 900);      // -20% cost, 15 minutes
        
        private final double priceMultiplier;
        private final int delaySeconds;
        
        DeliveryType(double priceMultiplier, int delaySeconds) {
            this.priceMultiplier = priceMultiplier;
            this.delaySeconds = delaySeconds;
        }
        
        public double getPriceMultiplier() { return priceMultiplier; }
        public int getDelaySeconds() { return delaySeconds; }
    }
    
    public static class TradeOrder {
        private int id;
        private UUID playerUuid;
        private String fromCity;
        private String toCity;
        private String itemName;
        private int quantity;
        private int totalCost;
        private DeliveryType deliveryType;
        private LocalDateTime orderTime;
        private LocalDateTime deliveryTime;
        private String status;
        private boolean collected;
        
        // Constructor and getters/setters
        public TradeOrder(UUID playerUuid, String fromCity, String toCity, String itemName, 
                         int quantity, int totalCost, DeliveryType deliveryType) {
            this.playerUuid = playerUuid;
            this.fromCity = fromCity;
            this.toCity = toCity;
            this.itemName = itemName;
            this.quantity = quantity;
            this.totalCost = totalCost;
            this.deliveryType = deliveryType;
            this.orderTime = LocalDateTime.now();
            this.deliveryTime = orderTime.plusSeconds(deliveryType.getDelaySeconds());
            this.status = "pending";
            this.collected = false;
        }
        
        // Getters
        public int getId() { return id; }
        public UUID getPlayerUuid() { return playerUuid; }
        public String getFromCity() { return fromCity; }
        public String getToCity() { return toCity; }
        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public int getTotalCost() { return totalCost; }
        public DeliveryType getDeliveryType() { return deliveryType; }
        public LocalDateTime getOrderTime() { return orderTime; }
        public LocalDateTime getDeliveryTime() { return deliveryTime; }
        public String getStatus() { return status; }
        public boolean isCollected() { return collected; }
        
        // Setters
        public void setId(int id) { this.id = id; }
        public void setStatus(String status) { this.status = status; }
        public void setCollected(boolean collected) { this.collected = collected; }
        
        public boolean isReady() {
            return LocalDateTime.now().isAfter(deliveryTime) && "pending".equals(status);
        }
    }
    
    public TradeOrderManager(UniteAndDie plugin, DineroManager dineroManager, CityManager cityManager) {
        this.plugin = plugin;
        this.dineroManager = dineroManager;
        this.cityManager = cityManager;
        
        // Start the delivery processor
        startDeliveryProcessor();
    }
    
    /**
     * Place a new trade order with detailed error reporting
     */
    public CompletableFuture<String> placeOrderWithResult(UUID playerUuid, String fromCity, String toCity, 
                                                         String itemName, int quantity, DeliveryType deliveryType) {
        return CompletableFuture.supplyAsync(() -> {
            Connection conn = null;
            boolean paymentDeducted = false;
            boolean stockReserved = false;
            
            try {
                conn = plugin.getNewConnection();
                conn.setAutoCommit(false); // Start transaction
                
                // Get item price from the source city
                double basePrice = getItemPrice(fromCity, itemName, "export");
                if (basePrice <= 0) {
                    return "ERROR: " + fromCity + " doesn't sell " + itemName + "!";
                }
                
                // Check if city has enough stock (double-check with database)
                int currentStock = getCurrentStockFromDB(conn, fromCity, itemName);
                if (currentStock < quantity) {
                    return "ERROR: Not enough stock! Available: " + currentStock + ", Requested: " + quantity;
                }
                
                // Calculate total cost with delivery multiplier
                int totalCost = (int) Math.ceil(basePrice * quantity * deliveryType.getPriceMultiplier());
                
                // Check if player has enough Dinero
                int playerBalance = dineroManager.getBalance(playerUuid).join();
                if (playerBalance < totalCost) {
                    return "ERROR: Not enough Dinero! Need: " + totalCost + ", Have: " + playerBalance;
                }
                
                // Deduct payment
                if (!dineroManager.removeBalance(playerUuid, totalCost).join()) {
                    return "ERROR: Payment processing failed!";
                }
                paymentDeducted = true;
                
                // Reserve stock atomically in database
                if (!reserveStockInDB(conn, fromCity, itemName, quantity)) {
                    return "ERROR: Stock reservation failed - item may have been purchased by another player!";
                }
                stockReserved = true;
                
                // Create order
                TradeOrder order = new TradeOrder(playerUuid, fromCity, toCity, itemName, quantity, totalCost, deliveryType);
                
                // For instant delivery, give items immediately and mark as collected
                if (deliveryType == DeliveryType.INSTANT) {
                    order.setStatus("delivered");
                    order.setCollected(true);
                    
                    // Give items immediately to player
                    Player player = Bukkit.getPlayer(playerUuid);
                    if (player != null && player.isOnline()) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            ItemStack item = createItemFromOrder(order);
                            if (item != null) {
                                if (player.getInventory().firstEmpty() != -1) {
                                    player.getInventory().addItem(item);
                                    player.sendMessage(ChatColor.GREEN + "⚡ Instant delivery completed! Items added to inventory.");
                                } else {
                                    player.getWorld().dropItem(player.getLocation(), item);
                                    player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Items dropped at your feet.");
                                }
                            }
                        });
                    }
                }
                
                // Save to database
                String sql = "INSERT INTO trade_orders (player_uuid, from_city, to_city, item_name, quantity, total_cost, delivery_type, order_time, delivery_time, status, collected) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                int orderId = -1;
                try (PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, playerUuid.toString());
                    stmt.setString(2, fromCity);
                    stmt.setString(3, toCity);
                    stmt.setString(4, itemName);
                    stmt.setInt(5, quantity);
                    stmt.setInt(6, totalCost);
                    stmt.setString(7, deliveryType.name());
                    stmt.setTimestamp(8, Timestamp.valueOf(order.getOrderTime()));
                    stmt.setTimestamp(9, Timestamp.valueOf(order.getDeliveryTime()));
                    stmt.setString(10, order.getStatus());
                    stmt.setBoolean(11, order.isCollected());
                    stmt.executeUpdate();
                    
                    // Get generated order ID
                    ResultSet generatedKeys = stmt.getGeneratedKeys();
                    if (generatedKeys.next()) {
                        orderId = generatedKeys.getInt(1);
                        order.setId(orderId);
                    }
                }
                
                // Notify player (only for non-instant deliveries, instant already notified above)
                if (deliveryType != DeliveryType.INSTANT) {
                    Player player = Bukkit.getPlayer(playerUuid);
                    if (player != null && player.isOnline()) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            player.sendMessage(ChatColor.GREEN + "✅ Trade order placed!");
                            player.sendMessage(ChatColor.YELLOW + "Item: " + ChatColor.WHITE + itemName + " x" + quantity);
                            player.sendMessage(ChatColor.YELLOW + "From: " + ChatColor.WHITE + fromCity + ChatColor.YELLOW + " → To: " + ChatColor.WHITE + toCity);
                            player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + totalCost + " Dinero");
                            
                            int minutes = deliveryType.getDelaySeconds() / 60;
                            player.sendMessage(ChatColor.YELLOW + "🚚 ETA: " + ChatColor.WHITE + minutes + " minutes");
                        });
                    }
                } else {
                    // For instant delivery, just log the transaction
                    Player player = Bukkit.getPlayer(playerUuid);
                    if (player != null && player.isOnline()) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            player.sendMessage(ChatColor.GREEN + "✅ Instant trade completed!");
                            player.sendMessage(ChatColor.YELLOW + "Purchased: " + ChatColor.WHITE + quantity + "x " + itemName);
                            player.sendMessage(ChatColor.YELLOW + "Cost: " + ChatColor.WHITE + totalCost + " Dinero");
                        });
                    }
                }
                
                // Commit transaction
                conn.commit();
                
                // Update cache
                cityManager.updateCacheAfterStockChange(fromCity, itemName, -quantity);
                
                plugin.getLogger().info("Trade order placed: " + playerUuid + " ordered " + quantity + "x " + itemName + " from " + fromCity);
                return "SUCCESS";
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error placing trade order: " + e.getMessage());
                e.printStackTrace();
                
                // Rollback transaction
                try {
                    if (conn != null) conn.rollback();
                } catch (SQLException rollbackEx) {
                    plugin.getLogger().severe("Failed to rollback transaction: " + rollbackEx.getMessage());
                }
                
                // Refund payment if it was deducted
                if (paymentDeducted) {
                    dineroManager.addBalance(playerUuid, (int) Math.ceil(getItemPrice(fromCity, itemName, "export") * quantity * deliveryType.getPriceMultiplier()));
                    plugin.getLogger().info("Refunded payment to player due to transaction failure");
                }
                
                return "ERROR: Database transaction failed!";
            } finally {
                // Close connection
                try {
                    if (conn != null) {
                        conn.setAutoCommit(true); // Reset auto-commit
                        conn.close();
                    }
                } catch (SQLException closeEx) {
                    plugin.getLogger().severe("Failed to close connection: " + closeEx.getMessage());
                }
            }
        });
    }
    
    /**
     * Place a new trade order (legacy method for compatibility)
     */
    public CompletableFuture<Boolean> placeOrder(UUID playerUuid, String fromCity, String toCity, 
                                               String itemName, int quantity, DeliveryType deliveryType) {
        return placeOrderWithResult(playerUuid, fromCity, toCity, itemName, quantity, deliveryType)
                .thenApply(result -> result.equals("SUCCESS"));
    }
    
    /**
     * Get current stock from database (atomic check)
     */
    private int getCurrentStockFromDB(Connection conn, String cityName, String itemName) throws SQLException {
        String sql = "SELECT stock_quantity FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = 'export'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, cityName);
            stmt.setString(2, itemName);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("stock_quantity");
            }
        }
        return 0;
    }
    
    /**
     * Reserve stock atomically in database
     */
    private boolean reserveStockInDB(Connection conn, String cityName, String itemName, int quantity) throws SQLException {
        // Use atomic UPDATE with WHERE condition to prevent race conditions
        String sql = "UPDATE city_items SET stock_quantity = stock_quantity - ? WHERE city_name = ? AND item_name = ? AND item_type = 'export' AND stock_quantity >= ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, quantity);
            stmt.setString(2, cityName);
            stmt.setString(3, itemName);
            stmt.setInt(4, quantity); // Only update if stock >= quantity
            
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0; // Returns true only if stock was actually reserved
        }
    }
    
    /**
     * Get item price from city
     */
    private double getItemPrice(String cityName, String itemName, String itemType) {
        try (Connection conn = plugin.getNewConnection()) {
            String sql = "SELECT price FROM city_items WHERE city_name = ? AND item_name = ? AND item_type = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, cityName);
                stmt.setString(2, itemName);
                stmt.setString(3, itemType);
                ResultSet rs = stmt.executeQuery();
                
                if (rs.next()) {
                    return rs.getDouble("price");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting item price: " + e.getMessage());
            e.printStackTrace();
        }
        return 0.0;
    }
    
    /**
     * Get pending orders for a player
     */
    public CompletableFuture<List<TradeOrder>> getPlayerOrders(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<TradeOrder> orders = new ArrayList<>();
            
            try (Connection conn = plugin.getNewConnection()) {
                String sql = "SELECT * FROM trade_orders WHERE player_uuid = ? AND collected = FALSE ORDER BY order_time DESC";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, playerUuid.toString());
                    ResultSet rs = stmt.executeQuery();
                    
                    while (rs.next()) {
                        TradeOrder order = createOrderFromResultSet(rs);
                        orders.add(order);
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error getting player orders: " + e.getMessage());
                e.printStackTrace();
            }
            
            return orders;
        });
    }
    
    /**
     * Collect completed orders
     */
    public CompletableFuture<List<ItemStack>> collectOrders(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<ItemStack> collectedItems = new ArrayList<>();
            
            try (Connection conn = plugin.getNewConnection()) {
                // Get ready orders
                String selectSql = "SELECT * FROM trade_orders WHERE player_uuid = ? AND status = 'delivered' AND collected = FALSE";
                List<TradeOrder> readyOrders = new ArrayList<>();
                
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    selectStmt.setString(1, playerUuid.toString());
                    ResultSet rs = selectStmt.executeQuery();
                    
                    while (rs.next()) {
                        TradeOrder order = createOrderFromResultSet(rs);
                        readyOrders.add(order);
                    }
                }
                
                // Mark orders as collected and create items
                String updateSql = "UPDATE trade_orders SET collected = TRUE WHERE id = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    for (TradeOrder order : readyOrders) {
                        // Create ItemStack for the order
                        ItemStack item = createItemFromOrder(order);
                        if (item != null) {
                            collectedItems.add(item);
                            
                            // Mark as collected
                            updateStmt.setInt(1, order.getId());
                            updateStmt.executeUpdate();
                        }
                    }
                }
                
                // Notify player
                if (!collectedItems.isEmpty()) {
                    Player player = Bukkit.getPlayer(playerUuid);
                    if (player != null && player.isOnline()) {
                        player.sendMessage(ChatColor.GREEN + "📦 Collected " + collectedItems.size() + " trade orders!");
                    }
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error collecting orders: " + e.getMessage());
                e.printStackTrace();
            }
            
            return collectedItems;
        });
    }
    
    /**
     * Create ItemStack from trade order
     */
    private ItemStack createItemFromOrder(TradeOrder order) {
        // Parse item name and quantity
        String itemName = order.getItemName();
        int quantity = order.getQuantity();
        
        // Handle bulk items (e.g., "wheat_64x")
        Material material;
        int stackSize = 1;
        
        if (itemName.contains("_")) {
            String[] parts = itemName.split("_");
            String materialName = parts[0].toUpperCase();
            
            // Try to get quantity from name (e.g., "64x")
            if (parts.length > 1 && parts[parts.length - 1].endsWith("x")) {
                try {
                    String quantityStr = parts[parts.length - 1].replace("x", "");
                    stackSize = Integer.parseInt(quantityStr);
                    
                    // Rebuild material name without quantity
                    StringBuilder materialBuilder = new StringBuilder();
                    for (int i = 0; i < parts.length - 1; i++) {
                        if (i > 0) materialBuilder.append("_");
                        materialBuilder.append(parts[i]);
                    }
                    materialName = materialBuilder.toString().toUpperCase();
                } catch (NumberFormatException e) {
                    // If parsing fails, use original name
                    materialName = itemName.replace("_", "").toUpperCase();
                }
            }
            
            try {
                material = Material.valueOf(materialName);
            } catch (IllegalArgumentException e) {
                // Fallback materials
                switch (materialName.toLowerCase()) {
                    case "bread": material = Material.BREAD; break;
                    case "wheat": material = Material.WHEAT; break;
                    case "carrot": material = Material.CARROT; break;
                    case "potato": material = Material.POTATO; break;
                    case "coal": material = Material.COAL; break;
                    case "ironingot": material = Material.IRON_INGOT; break;
                    case "goldingot": material = Material.GOLD_INGOT; break;
                    case "stone": material = Material.STONE; break;
                    case "oaklog": material = Material.OAK_LOG; break;
                    case "cod": material = Material.COD; break;
                    case "salmon": material = Material.SALMON; break;
                    case "kelp": material = Material.KELP; break;
                    case "prismarine": material = Material.PRISMARINE; break;
                    case "ironpickaxe": material = Material.IRON_PICKAXE; break;
                    case "ironsword": material = Material.IRON_SWORD; break;
                    case "ironaxe": material = Material.IRON_AXE; break;
                    case "enchantedbook": material = Material.ENCHANTED_BOOK; break;
                    default:
                        plugin.getLogger().warning("Unknown material: " + materialName);
                        return null;
                }
            }
        } else {
            try {
                material = Material.valueOf(itemName.toUpperCase());
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Unknown material: " + itemName);
                return null;
            }
        }
        
        // Create ItemStack
        ItemStack item = new ItemStack(material, stackSize * quantity);
        
        // Add custom lore to show trade origin
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Traded from " + order.getFromCity());
            lore.add(ChatColor.GRAY + "Delivery: " + order.getDeliveryType().name());
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    /**
     * Create TradeOrder from ResultSet
     */
    private TradeOrder createOrderFromResultSet(ResultSet rs) throws SQLException {
        TradeOrder order = new TradeOrder(
            UUID.fromString(rs.getString("player_uuid")),
            rs.getString("from_city"),
            rs.getString("to_city"),
            rs.getString("item_name"),
            rs.getInt("quantity"),
            rs.getInt("total_cost"),
            DeliveryType.valueOf(rs.getString("delivery_type"))
        );
        
        order.setId(rs.getInt("id"));
        order.setStatus(rs.getString("status"));
        order.setCollected(rs.getBoolean("collected"));
        
        return order;
    }
    
    /**
     * Start the delivery processor (runs every minute)
     */
    private void startDeliveryProcessor() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            processDeliveries();
        }, 1200L, 1200L); // Run every minute (1200 ticks)
    }
    
    /**
     * Process pending deliveries with improved error handling
     */
    private void processDeliveries() {
        try (Connection conn = plugin.getNewConnection()) {
            conn.setAutoCommit(false); // Use transaction for consistency
            
            // Find orders ready for delivery
            String selectSql = "SELECT * FROM trade_orders WHERE status = 'pending' AND delivery_time <= ?";
            List<TradeOrder> readyOrders = new ArrayList<>();
            
            try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                selectStmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                ResultSet rs = selectStmt.executeQuery();
                
                while (rs.next()) {
                    TradeOrder order = createOrderFromResultSet(rs);
                    readyOrders.add(order);
                }
            }
            
            // Update orders to delivered status
            if (!readyOrders.isEmpty()) {
                String updateSql = "UPDATE trade_orders SET status = 'delivered' WHERE id = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    int successCount = 0;
                    
                    for (TradeOrder order : readyOrders) {
                        try {
                            updateStmt.setInt(1, order.getId());
                            int rowsUpdated = updateStmt.executeUpdate();
                            
                            if (rowsUpdated > 0) {
                                successCount++;
                                
                                // Notify player if online
                                Player player = Bukkit.getPlayer(order.getPlayerUuid());
                                if (player != null && player.isOnline()) {
                                    Bukkit.getScheduler().runTask(plugin, () -> {
                                        player.sendMessage(ChatColor.GREEN + "🚚 Trade delivery arrived!");
                                        player.sendMessage(ChatColor.YELLOW + "Item: " + ChatColor.WHITE + order.getItemName() + " x" + order.getQuantity());
                                        player.sendMessage(ChatColor.YELLOW + "Use /citytrade collect " + order.getId() + " to collect!");
                                    });
                                }
                            } else {
                                plugin.getLogger().warning("Failed to update order " + order.getId() + " to delivered status");
                            }
                        } catch (SQLException orderEx) {
                            plugin.getLogger().severe("Error processing individual order " + order.getId() + ": " + orderEx.getMessage());
                        }
                    }
                    
                    conn.commit(); // Commit successful updates
                    
                    if (successCount > 0) {
                        plugin.getLogger().info("Successfully processed " + successCount + "/" + readyOrders.size() + " trade deliveries");
                    }
                }
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error processing deliveries: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Collect a specific order by item name
     */
    public CompletableFuture<Boolean> collectOrder(UUID playerUuid, String itemName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Find ready order for this player and item
                String selectSql = "SELECT * FROM trade_orders WHERE player_uuid = ? AND item_name = ? AND status = 'delivered' AND collected = FALSE LIMIT 1";
                
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    selectStmt.setString(1, playerUuid.toString());
                    selectStmt.setString(2, itemName);
                    ResultSet rs = selectStmt.executeQuery();
                    
                    if (rs.next()) {
                        TradeOrder order = createOrderFromResultSet(rs);
                        
                        // Mark as collected
                        String updateSql = "UPDATE trade_orders SET collected = TRUE WHERE id = ?";
                        try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                            updateStmt.setInt(1, order.getId());
                            updateStmt.executeUpdate();
                        }
                        
                        // Give items to player
                        Player player = plugin.getServer().getPlayer(playerUuid);
                        if (player != null) {
                            ItemStack item = createItemFromOrder(order);
                            if (item != null) {
                                if (player.getInventory().firstEmpty() != -1) {
                                    player.getInventory().addItem(item);
                                } else {
                                    player.getWorld().dropItem(player.getLocation(), item);
                                    player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Items dropped at your feet.");
                                }
                            }
                        }
                        
                        return true;
                    }
                }
                
                return false;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error collecting order: " + e.getMessage());
                return false;
            }
        });
    }
    
    /**
     * Collect a specific order by order ID
     */
    public CompletableFuture<Boolean> collectOrderById(UUID playerUuid, int orderId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Find order by ID for this player
                String selectSql = "SELECT * FROM trade_orders WHERE id = ? AND player_uuid = ? AND status = 'delivered' AND collected = FALSE";
                
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    selectStmt.setInt(1, orderId);
                    selectStmt.setString(2, playerUuid.toString());
                    ResultSet rs = selectStmt.executeQuery();
                    
                    if (rs.next()) {
                        TradeOrder order = createOrderFromResultSet(rs);
                        
                        // Mark as collected
                        String updateSql = "UPDATE trade_orders SET collected = TRUE WHERE id = ?";
                        try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                            updateStmt.setInt(1, orderId);
                            updateStmt.executeUpdate();
                        }
                        
                        // Give items to player
                        Player player = plugin.getServer().getPlayer(playerUuid);
                        if (player != null) {
                            ItemStack item = createItemFromOrder(order);
                            if (item != null) {
                                if (player.getInventory().firstEmpty() != -1) {
                                    player.getInventory().addItem(item);
                                } else {
                                    player.getWorld().dropItem(player.getLocation(), item);
                                    player.sendMessage(ChatColor.YELLOW + "⚠️ Inventory full! Items dropped at your feet.");
                                }
                            }
                        }
                        
                        return true;
                    }
                }
                
                return false;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error collecting order by ID: " + e.getMessage());
                return false;
            }
        });
    }
}
