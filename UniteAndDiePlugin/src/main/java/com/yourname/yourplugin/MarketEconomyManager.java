package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class MarketEconomyManager {
    
    private final UniteAndDie plugin;
    private final Map<String, Double> cachedPrices;
    
    public MarketEconomyManager(UniteAndDie plugin) {
        this.plugin = plugin;
        this.cachedPrices = new HashMap<>();
        
        // Start hourly price update task
        startPriceUpdateTask();
    }
    
    /**
     * Get current price for an item (with caching)
     */
    public CompletableFuture<Double> getCurrentPrice(String itemName) {
        return CompletableFuture.supplyAsync(() -> {
            // Check cache first
            if (cachedPrices.containsKey(itemName)) {
                return cachedPrices.get(itemName);
            }
            
            // Query database
            String sql = "SELECT current_price FROM market_data WHERE item_name = ?";
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setString(1, itemName);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    double price = rs.getDouble("current_price");
                    cachedPrices.put(itemName, price); // Cache it
                    return price;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error getting current price for " + itemName + ": " + e.getMessage());
            }
            
            return 1.0; // Default price if not found
        });
    }
    
    /**
     * Record a trade (player buying from merchant)
     */
    public void recordPurchase(String itemName, int quantity) {
        CompletableFuture.runAsync(() -> {
            String sql = "UPDATE market_data SET total_bought = total_bought + ?, weekly_bought = weekly_bought + ? WHERE item_name = ?";
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, quantity);
                pstmt.setInt(2, quantity);
                pstmt.setString(3, itemName);
                pstmt.executeUpdate();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error recording purchase for " + itemName + ": " + e.getMessage());
            }
        });
    }
    
    /**
     * Record a sale (player selling to merchant)
     */
    public void recordSale(String itemName, int quantity) {
        CompletableFuture.runAsync(() -> {
            String sql = "UPDATE market_data SET total_sold = total_sold + ?, weekly_sold = weekly_sold + ? WHERE item_name = ?";
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                pstmt.setInt(1, quantity);
                pstmt.setInt(2, quantity);
                pstmt.setString(3, itemName);
                pstmt.executeUpdate();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error recording sale for " + itemName + ": " + e.getMessage());
            }
        });
    }
    
    /**
     * Update all prices based on supply/demand using our proven formula
     */
    public void updateAllPrices() {
        CompletableFuture.runAsync(() -> {
            String selectSQL = "SELECT item_name, base_price, weekly_bought, weekly_sold, balance_factor FROM market_data";
            String updateSQL = "UPDATE market_data SET current_price = ?, last_updated = CURRENT_TIMESTAMP WHERE item_name = ?";
            
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement selectStmt = conn.prepareStatement(selectSQL);
                 PreparedStatement updateStmt = conn.prepareStatement(updateSQL)) {
                
                ResultSet rs = selectStmt.executeQuery();
                int updatedCount = 0;
                
                while (rs.next()) {
                    String itemName = rs.getString("item_name");
                    double basePrice = rs.getDouble("base_price");
                    int demand = rs.getInt("weekly_bought");
                    int supply = rs.getInt("weekly_sold");
                    int balanceFactor = rs.getInt("balance_factor");
                    
                    // Apply our proven economic formula
                    double newPrice = calculateNewPrice(basePrice, demand, supply, balanceFactor);
                    
                    // Update database
                    updateStmt.setDouble(1, newPrice);
                    updateStmt.setString(2, itemName);
                    updateStmt.executeUpdate();
                    
                    // Update cache
                    cachedPrices.put(itemName, newPrice);
                    updatedCount++;
                }
                
                plugin.getLogger().info("Market prices updated for " + updatedCount + " items.");
                
                // Reset weekly counters
                resetWeeklyCounters();
                
                // Notify players of significant price changes
                notifyPriceChanges();
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error updating market prices: " + e.getMessage());
            }
        });
    }
    
    /**
     * Our proven economic formula from Python analysis
     */
    private double calculateNewPrice(double basePrice, int demand, int supply, int balanceFactor) {
        // Formula: New Price = Base Price × (1 + (Demand - Supply) / Balance Factor)
        double marketPressure = demand - supply;
        double priceModifier = marketPressure / balanceFactor;
        double newPrice = basePrice * (1 + priceModifier);
        
        // Price bounds: 30% - 300% of base price (from our analysis)
        double minPrice = basePrice * 0.3;
        double maxPrice = basePrice * 3.0;
        
        return Math.max(minPrice, Math.min(maxPrice, newPrice));
    }
    
    /**
     * Reset weekly demand/supply counters
     */
    private void resetWeeklyCounters() {
        try (Connection conn = plugin.getNewConnection();
             PreparedStatement pstmt = conn.prepareStatement("UPDATE market_data SET weekly_bought = 0, weekly_sold = 0")) {
            
            pstmt.executeUpdate();
            plugin.getLogger().info("Weekly market counters reset.");
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error resetting weekly counters: " + e.getMessage());
        }
    }
    
    /**
     * Notify players of significant price changes
     */
    private void notifyPriceChanges() {
        // Notify all online players about market updates
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(ChatColor.GOLD + "[Market] " + ChatColor.YELLOW + "Weekly prices have been updated! Use " + ChatColor.GREEN + "/market" + ChatColor.YELLOW + " to see current prices.");
        }
    }
    
    /**
     * Start hourly price update task
     */
    private void startPriceUpdateTask() {
        // Update prices every hour (72000 ticks = 1 hour)
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            updateAllPrices();
        }, 72000L, 72000L);
        
        plugin.getLogger().info("Market price update task started (updates every hour).");
    }
    
    /**
     * Get market summary for /market command
     */
    public CompletableFuture<String> getMarketSummary() {
        return CompletableFuture.supplyAsync(() -> {
            StringBuilder summary = new StringBuilder();
            summary.append(ChatColor.GOLD).append("=== DINERO MARKET PRICES ===\n");
            
            String sql = "SELECT item_name, base_price, current_price, item_category FROM market_data ORDER BY item_category, item_name";
            
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                
                ResultSet rs = pstmt.executeQuery();
                String currentCategory = "";
                
                while (rs.next()) {
                    String itemName = rs.getString("item_name");
                    double basePrice = rs.getDouble("base_price");
                    double currentPrice = rs.getDouble("current_price");
                    String category = rs.getString("item_category");
                    
                    // Add category header
                    if (!category.equals(currentCategory)) {
                        currentCategory = category;
                        summary.append(ChatColor.YELLOW).append("\n--- ").append(category.toUpperCase()).append(" ---\n");
                    }
                    
                    // Price change indicator
                    double changePercent = ((currentPrice / basePrice) - 1) * 100;
                    ChatColor priceColor;
                    String indicator;
                    
                    if (changePercent > 10) {
                        priceColor = ChatColor.RED;
                        indicator = "↗";
                    } else if (changePercent < -10) {
                        priceColor = ChatColor.GREEN;
                        indicator = "↘";
                    } else {
                        priceColor = ChatColor.WHITE;
                        indicator = "→";
                    }
                    
                    summary.append(ChatColor.GRAY)
                           .append(itemName.replace("_", " "))
                           .append(": ")
                           .append(priceColor)
                           .append(String.format("%.2f", currentPrice))
                           .append(" Dinero ")
                           .append(indicator)
                           .append("\n");
                }
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error generating market summary: " + e.getMessage());
                return ChatColor.RED + "Error loading market data.";
            }
            
            return summary.toString();
        });
    }
}
