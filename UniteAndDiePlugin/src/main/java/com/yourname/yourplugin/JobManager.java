package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class JobManager {
    
    private final UniteAndDie plugin;
    private final DineroManager dineroManager;
    
    // Job type configurations
    private final Map<String, JobConfig> jobConfigs;
    
    // Constants for cooldowns
    private static final long DELIVERY_COOLDOWN_MINUTES = 20L; // 20 real minutes
    private static final long JOB_QUIT_COOLDOWN_TICKS = 168000L; // 7 Minecraft Days
    
    public JobManager(UniteAndDie plugin, DineroManager dineroManager) {
        this.plugin = plugin;
        this.dineroManager = dineroManager;
        this.jobConfigs = new HashMap<>();
        
        // Initialize job configurations
        initializeJobConfigs();
    }
    
    private void initializeJobConfigs() {
        jobConfigs.put("fisherman", new JobConfig("Fisherman", Material.COD, 10, 27, 
            ChatColor.AQUA + "Master Fisherman", "Bring me fresh fish from the waters!"));
        jobConfigs.put("miner", new JobConfig("Miner", Material.COAL, 16, 29,
            ChatColor.DARK_GRAY + "Mine Foreman", "I need coal for the furnaces!"));
        jobConfigs.put("farmer", new JobConfig("Farmer", Material.CARROT, 24, 24,
            ChatColor.GREEN + "Farm Supervisor", "Fresh carrots keep us healthy!"));
        jobConfigs.put("hunter", new JobConfig("Hunter", Material.ROTTEN_FLESH, 20, 24,
            ChatColor.RED + "Hunt Master", "Clear the monsters and bring proof!"));
        jobConfigs.put("builder", new JobConfig("Builder", Material.OAK_PLANKS, 32, 24,
            ChatColor.GOLD + "Construction Chief", "We need materials for building!"));
    }
    
    /**
     * Spawn a job master NPC
     */
    public CompletableFuture<Boolean> spawnJobMaster(String jobType, Location location, Player spawner) {
        JobConfig config = jobConfigs.get(jobType.toLowerCase());
        if (config == null) {
            return CompletableFuture.completedFuture(false);
        }

        // Use a CompletableFuture to manage the result of our async operations
        CompletableFuture<Boolean> future = new CompletableFuture<>();

        // Part 1: Spawn the entity on the main server thread (synchronously)
        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                Villager jobMaster = (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
                jobMaster.setCustomName(config.npcName);
                jobMaster.setCustomNameVisible(true);
                jobMaster.setAI(false);
                jobMaster.setPersistent(true);
                jobMaster.setInvulnerable(true);
                
                // CRITICAL: Configure villager to prevent trading
                jobMaster.setProfession(Villager.Profession.NITWIT); // Nitwits cannot trade
                jobMaster.setVillagerType(Villager.Type.PLAINS);
                jobMaster.setVillagerLevel(1); // Keep at lowest level
                jobMaster.setVillagerExperience(0); // No experience means no trades
                
                // Clear any existing recipes/trades
                jobMaster.setRecipes(new java.util.ArrayList<>());
                
                plugin.getLogger().info("DEBUG: Configured Job Master " + jobMaster.getUniqueId() + " as NITWIT with no trades");

                plugin.getLogger().info("Successfully spawned " + config.displayName + " entity. Saving to database...");

                // Part 2: Save the entity's data to the database (asynchronously)
                saveJobMasterToDatabase(jobMaster, jobType, config, spawner, future);

            } catch (Exception e) {
                plugin.getLogger().severe("CRITICAL ERROR spawning job master entity: " + e.getMessage());
                spawner.sendMessage(ChatColor.RED + "A critical error occurred while spawning the NPC. Check console.");
                future.complete(false); // Complete the future with a failure
            }
        });

        return future; // Return the future immediately
    }

    public CompletableFuture<Boolean> removeJobMaster(UUID npcUUID) {
        return CompletableFuture.supplyAsync(() -> {
            // First, remove from the database
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement("DELETE FROM job_npcs WHERE npc_uuid = ?")) {
                pstmt.setString(1, npcUUID.toString());
                int affectedRows = pstmt.executeUpdate();
                if (affectedRows == 0) {
                    // No NPC with this UUID was found in the database
                    return false;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error removing job master from database: " + e.getMessage());
                return false;
            }

            // Then, remove the entity from the world on the main thread
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                Entity entity = Bukkit.getEntity(npcUUID);
                if (entity != null) {
                    entity.remove();
                }
            });

            return true;
        });
    }

    public CompletableFuture<Integer> removeAllJobMasters() {
        CompletableFuture<Integer> future = new CompletableFuture<>();

        // Asynchronously get all known UUIDs from the database
        CompletableFuture.supplyAsync(() -> {
            java.util.List<UUID> uuidsFromDb = new java.util.ArrayList<>();
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT npc_uuid FROM job_npcs");
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    uuidsFromDb.add(UUID.fromString(rs.getString("npc_uuid")));
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error fetching job master UUIDs from DB: " + e.getMessage());
            }
            return uuidsFromDb;
        }).thenAccept(uuidsFromDb -> {
            // Now, on the main server thread, remove all known and rogue masters
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                int removedCount = 0;
                java.util.Set<UUID> knownUuids = new java.util.HashSet<>(uuidsFromDb);

                for (org.bukkit.World world : Bukkit.getWorlds()) {
                    for (Villager villager : world.getEntitiesByClass(Villager.class)) {
                        boolean isKnown = knownUuids.contains(villager.getUniqueId());
                        boolean isRogue = false;

                        if (villager.getCustomName() != null) {
                            String name = ChatColor.stripColor(villager.getCustomName());
                            for (JobConfig config : jobConfigs.values()) {
                                if (ChatColor.stripColor(config.npcName).equalsIgnoreCase(name)) {
                                    isRogue = true;
                                    break;
                                }
                            }
                        }

                        if (isKnown || isRogue) {
                            villager.remove();
                            removedCount++;
                        }
                    }
                }

                // Finally, clear the database asynchronously
                CompletableFuture.runAsync(() -> {
                    try (Connection conn = plugin.getNewConnection();
                         PreparedStatement deleteStmt = conn.prepareStatement("DELETE FROM job_npcs")) {
                        deleteStmt.executeUpdate();
                    } catch (SQLException e) {
                        plugin.getLogger().severe("Error clearing job_npcs table: " + e.getMessage());
                    }
                });

                future.complete(removedCount); // Complete the future with the count of removed entities
            });
        });

        return future;
    }

    private void saveJobMasterToDatabase(Villager jobMaster, String jobType, JobConfig config, Player spawner, CompletableFuture<Boolean> future) {
        CompletableFuture.runAsync(() -> {
            String sql = "INSERT OR REPLACE INTO job_npcs (npc_uuid, job_type, npc_name, location_world, location_x, location_y, location_z) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = plugin.getNewConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {

                pstmt.setString(1, jobMaster.getUniqueId().toString());
                pstmt.setString(2, jobType);
                pstmt.setString(3, config.npcName);
                pstmt.setString(4, jobMaster.getWorld().getName());
                pstmt.setDouble(5, jobMaster.getLocation().getX());
                pstmt.setDouble(6, jobMaster.getLocation().getY());
                pstmt.setDouble(7, jobMaster.getLocation().getZ());
                pstmt.executeUpdate();

                plugin.getLogger().info("Spawned " + config.displayName + " job master at " + jobMaster.getLocation() + " by " + spawner.getName());
                future.complete(true); // Signal success
            } catch (SQLException e) {
                plugin.getLogger().severe("Error saving spawned job master to database: " + e.getMessage());
                future.complete(false); // Signal failure
            }
        });
    }

    private Villager.Profession getVillagerProfession(String jobType) {
        switch (jobType.toLowerCase()) {
            case "fisherman": return Villager.Profession.FISHERMAN;
            case "farmer": return Villager.Profession.FARMER;
            case "miner": return Villager.Profession.TOOLSMITH;
            case "hunter": return Villager.Profession.LEATHERWORKER;
            case "builder": return Villager.Profession.MASON;
            default: return Villager.Profession.NITWIT;
        }
    }
    
    /**
     * Player takes a job
     */
    public CompletableFuture<String> takeJob(Player player, String jobType) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                
                // Check if player already has a job
                String currentJob = getCurrentJob(conn, player.getUniqueId());
                if (currentJob != null) {
                    return "You already have a job as " + jobConfigs.get(currentJob).displayName + "! Use /job quit to leave your current job.";
                }
                
                // Check if player is in quit cooldown
                if (isInQuitCooldown(conn, player.getUniqueId())) {
                    long ticksLeft = getQuitTicksLeft(conn, player.getUniqueId());
                    return "You must wait " + ticksLeft + " more in-game days before taking a new job after quitting.";
                }
                
                // Check if job type exists
                JobConfig config = jobConfigs.get(jobType.toLowerCase());
                if (config == null) {
                    return "Unknown job type! Use /job list to see available jobs.";
                }
                
                // Add player to job
                String sql = "INSERT OR REPLACE INTO player_jobs (player_uuid, job_type, next_delivery_due_timestamp, job_started_timestamp) VALUES (?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, player.getUniqueId().toString());
                    pstmt.setString(2, jobType);
                    
                    LocalDateTime now = LocalDateTime.now();
                    LocalDateTime nextDeliveryDue = now.plusMinutes(DELIVERY_COOLDOWN_MINUTES);
                    
                    pstmt.setTimestamp(3, Timestamp.valueOf(nextDeliveryDue));
                    pstmt.setTimestamp(4, Timestamp.valueOf(now));
                    pstmt.executeUpdate();
                    
                    return ChatColor.GREEN + "You are now a " + config.displayName + "! " + 
                           ChatColor.GRAY + config.description + " Your first delivery is due in " + DELIVERY_COOLDOWN_MINUTES + " real minutes.";
                }
                
            } catch (Exception e) {
                plugin.getLogger().severe("Error taking job: " + e.getMessage());
                return ChatColor.RED + "Error taking job. Please try again.";
            }
        });
    }
    
    /**
     * Player quits their job (7-day cooldown)
     */
    public CompletableFuture<String> quitJob(Player player) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                
                String currentJob = getCurrentJob(conn, player.getUniqueId());
                if (currentJob == null) {
                    return "You don't have a job to quit!";
                }
                
                // Update player record with quit timestamp (in ticks)
                String sql = "UPDATE player_jobs SET job_type = NULL, last_job_quit_tick = ? WHERE player_uuid = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setLong(1, getCurrentTick());
                    pstmt.setString(2, player.getUniqueId().toString());
                    pstmt.executeUpdate();
                    
                    JobConfig config = jobConfigs.get(currentJob);
                    return ChatColor.YELLOW + "You quit your job as " + config.displayName + ". " +
                           ChatColor.RED + "You must wait 7 in-game days before taking a new job.";
                }
                
            } catch (Exception e) {
                plugin.getLogger().severe("Error quitting job: " + e.getMessage());
                return ChatColor.RED + "Error quitting job. Please try again.";
            }
        });
    }
    
    /**
     * Handle job delivery when player interacts with job NPC
     */
    public CompletableFuture<String> handleDelivery(Player player, String jobType) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                // Check if player has this job
                String currentJob = getCurrentJob(conn, player.getUniqueId());
                if (currentJob == null || !jobType.equals(currentJob)) {
                    return "You don't work for me! Use /job take " + jobType + " to get this job.";
                }

                // Check delivery cooldown using real time
                if (!isDeliveryReady(conn, player.getUniqueId())) {
                    long minutesLeft = getDeliveryMinutesLeft(conn, player.getUniqueId());
                    String timeLeft = formatMinutesToTime(minutesLeft);
                    return "Your next delivery isn't due for another " + timeLeft + ".";
                }

                JobConfig config = jobConfigs.get(jobType);
                
                // Check if player has required items
                if (!hasRequiredItems(player, config.requiredItem, config.requiredAmount)) {
                    return "You need " + config.requiredAmount + " " + 
                           config.requiredItem.toString().toLowerCase().replace("_", " ") + " to complete your delivery!";
                }
                
                // Take items from player
                removeItems(player, config.requiredItem, config.requiredAmount);
                
                // Calculate payment (with streak bonus)
                int streakCount = getStreakCount(conn, player.getUniqueId());
                int payment = config.basePayment;
                if (streakCount > 0) {
                    payment = (int) (payment * (1.0 + (streakCount * 0.1))); // 10% per streak
                }
                
                // Pay player
                dineroManager.addBalance(player.getUniqueId(), payment);
                
                // Update delivery record
                updateDeliveryRecord(conn, player.getUniqueId(), streakCount + 1);
                
                String message = ChatColor.GREEN + "Delivery completed! " + ChatColor.GOLD + "+" + payment + " Dinero";
                if (streakCount > 0) {
                    message += ChatColor.GRAY + " (Streak bonus: " + (streakCount + 1) + "x)";
                }
                
                return message;
                
            } catch (SQLException e) {
                plugin.getLogger().severe("Error handling delivery: " + e.getMessage());
                return ChatColor.RED + "Error processing delivery. Please try again.";
            }
        });
    }
    
    /**
     * Get player's current job status
     */
    public CompletableFuture<String> getJobStatus(Player player) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String currentJob = getCurrentJob(conn, player.getUniqueId());
                if (currentJob == null) {
                    if (isInQuitCooldown(conn, player.getUniqueId())) {
                        long ticksLeft = getQuitTicksLeft(conn, player.getUniqueId());
                        return ChatColor.RED + "No job (quit cooldown: " + ticksLeft + " in-game days left)";
                    } else {
                        return ChatColor.GRAY + "No job - use /job list to see available jobs";
                    }
                }
                
                JobConfig config = jobConfigs.get(currentJob);
                StringBuilder status = new StringBuilder();
                status.append(ChatColor.GREEN).append("Current Job: ").append(config.displayName).append("\n");
                status.append(ChatColor.GRAY).append("Requirement: ").append(config.requiredAmount)
                      .append(" ").append(config.requiredItem.toString().toLowerCase().replace("_", " ")).append("\n");
                status.append(ChatColor.GOLD).append("Payment: ").append(config.basePayment).append(" Dinero\n");
                
                if (isDeliveryReady(conn, player.getUniqueId())) {
                    status.append(ChatColor.GREEN).append("✅ Ready for delivery!");
                } else {
                    long minutesLeft = getDeliveryMinutesLeft(conn, player.getUniqueId());
                    String timeLeft = formatMinutesToTime(minutesLeft);
                    status.append(ChatColor.YELLOW).append("⏰ Next delivery in ").append(timeLeft);
                }
                
                int streak = getStreakCount(conn, player.getUniqueId());
                if (streak > 0) {
                    status.append(ChatColor.AQUA).append("\n🔥 Streak: ").append(streak).append("x (+").append(streak * 10).append("% bonus)");
                }
                if (streak >= 5) {
                    status.append(ChatColor.DARK_AQUA).append("\n⭐ Specialist Perk ACTIVE!");
                }
                
                return status.toString();
            } catch (SQLException e) {
                plugin.getLogger().severe("Database error in getJobStatus: " + e.getMessage());
                return ChatColor.RED + "Error retrieving job status.";
            }
        });
    }
    
    // Helper methods now accept a Connection to avoid opening/closing repeatedly
    private String getCurrentJob(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT job_type FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("job_type");
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting current job: " + e.getMessage());
        }
        return null;
    }
    
    private boolean isInQuitCooldown(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT last_job_quit_tick FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                long lastQuitTick = rs.getLong("last_job_quit_tick");
                if (lastQuitTick > 0) {
                    return (getCurrentTick() - lastQuitTick) < JOB_QUIT_COOLDOWN_TICKS;
                }
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error checking quit cooldown: " + e.getMessage());
        }
        return false;
    }

    private long getQuitTicksLeft(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT last_job_quit_tick FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                long lastQuitTick = rs.getLong("last_job_quit_tick");
                if (lastQuitTick > 0) {
                    long ticksPassed = getCurrentTick() - lastQuitTick;
                    return Math.max(0, JOB_QUIT_COOLDOWN_TICKS - ticksPassed);
                }
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting quit cooldown: " + e.getMessage());
        }
        return 0;
    }

    private boolean isDeliveryReady(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT next_delivery_due_timestamp FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                Timestamp nextDeliveryTime = rs.getTimestamp("next_delivery_due_timestamp");
                if (nextDeliveryTime == null) return false;
                return LocalDateTime.now().isAfter(nextDeliveryTime.toLocalDateTime());
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error checking delivery readiness: " + e.getMessage());
        }
        return false;
    }

    private long getDeliveryMinutesLeft(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT next_delivery_due_timestamp FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                Timestamp nextDeliveryTime = rs.getTimestamp("next_delivery_due_timestamp");
                if (nextDeliveryTime == null) return 0;
                
                LocalDateTime now = LocalDateTime.now();
                LocalDateTime deliveryTime = nextDeliveryTime.toLocalDateTime();
                
                if (now.isAfter(deliveryTime)) return 0;
                
                return ChronoUnit.MINUTES.between(now, deliveryTime);
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting delivery time left: " + e.getMessage());
        }
        return 0;
    }

    private int getStreakCount(Connection conn, UUID playerUuid) {
        try (PreparedStatement pstmt = conn.prepareStatement("SELECT streak_count FROM player_jobs WHERE player_uuid = ?")) {
            
            pstmt.setString(1, playerUuid.toString());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("streak_count");
            }
            
        } catch (SQLException e) {
            plugin.getLogger().severe("Error getting streak count: " + e.getMessage());
        }
        return 0;
    }
    
    private void updateDeliveryRecord(Connection conn, UUID playerUuid, int newStreak) {
        try (PreparedStatement pstmt = conn.prepareStatement("UPDATE player_jobs SET last_delivery_timestamp = ?, next_delivery_due_timestamp = ?, streak_count = ?, total_deliveries = total_deliveries + 1 WHERE player_uuid = ?")) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime nextDelivery = now.plusMinutes(DELIVERY_COOLDOWN_MINUTES);
            
            pstmt.setTimestamp(1, Timestamp.valueOf(now));
            pstmt.setTimestamp(2, Timestamp.valueOf(nextDelivery));
            pstmt.setInt(3, newStreak);
            pstmt.setString(4, playerUuid.toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Error updating delivery record: " + e.getMessage());
        }
    }
    
    private boolean hasRequiredItems(Player player, Material material, int amount) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
            }
        }
        return count >= amount;
    }
    
    private void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (remaining <= 0) break;
            if (item != null && item.getType() == material) {
                int stackAmount = item.getAmount();
                if (stackAmount <= remaining) {
                    item.setAmount(0);
                    remaining -= stackAmount;
                } else {
                    item.setAmount(stackAmount - remaining);
                    remaining = 0;
                }
            }
        }
        player.updateInventory();
    }
    
    public String getJobListString() {
        StringBuilder list = new StringBuilder();
        list.append(ChatColor.GOLD).append("=== AVAILABLE JOBS ===\n");
        
        for (Map.Entry<String, JobConfig> entry : jobConfigs.entrySet()) {
            JobConfig config = entry.getValue();
            list.append(ChatColor.YELLOW).append(config.displayName).append(": ")
                .append(ChatColor.WHITE).append(config.requiredAmount).append(" ")
                .append(config.requiredItem.toString().toLowerCase().replace("_", " "))
                .append(" → ").append(ChatColor.GREEN).append(config.basePayment).append(" Dinero\n");
        }
        
        list.append(ChatColor.GRAY).append("Use /job take <jobtype> to start working!");
        return list.toString();
    }
    
    private long getCurrentTick() {
        return Bukkit.getWorlds().get(0).getFullTime();
    }

    /**
     * Checks if a player has a specific job with a streak of 5 or more.
     * @param playerUuid The player's UUID.
     * @param requiredJobType The job to check for (e.g., "fisherman").
     * @return A CompletableFuture that will be true if the player has the specialization.
     */
    public CompletableFuture<Boolean> hasActiveJobSpecialization(UUID playerUuid, String requiredJobType) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = plugin.getNewConnection()) {
                String currentJob = getCurrentJob(conn, playerUuid);
                if (currentJob != null && currentJob.equalsIgnoreCase(requiredJobType)) {
                    int streak = getStreakCount(conn, playerUuid);
                    return streak >= 5;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Error checking job specialization: " + e.getMessage());
            }
            return false;
        });
    }

    private String formatTicksToTime(long ticks) {
        if (ticks <= 0) {
            return "Ready!";
        }
        long totalSeconds = ticks / 20;
        long days = totalSeconds / 1200; // 20 minutes * 60 seconds
        long hours = (totalSeconds % 1200) / 300; // 5 minutes chunks as hours approximation
        long minutes = (totalSeconds % 300) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder timeString = new StringBuilder();
        if (days > 0) timeString.append(days).append("d ");
        if (hours > 0) timeString.append(hours).append("h ");
        if (minutes > 0) timeString.append(minutes).append("m ");
        if (seconds > 0 || timeString.length() == 0) timeString.append(seconds).append("s");
        
        return timeString.toString().trim();
    }
    
    private String formatMinutesToTime(long minutes) {
        if (minutes <= 0) {
            return "Ready!";
        }
        
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        
        StringBuilder timeString = new StringBuilder();
        if (hours > 0) timeString.append(hours).append(" hour").append(hours > 1 ? "s" : "");
        if (remainingMinutes > 0) {
            if (timeString.length() > 0) timeString.append(" ");
            timeString.append(remainingMinutes).append(" minute").append(remainingMinutes > 1 ? "s" : "");
        }
        
        // Handle edge case where there are 0 hours and 0 minutes but somehow we got here
        if (timeString.length() == 0) {
            return "Ready!";
        }
        
        return timeString.toString();
    }
    
    public UniteAndDie getPlugin() {
        return this.plugin;
    }
    
    // Job configuration class
    private static class JobConfig {
        final String displayName;
        final Material requiredItem;
        final int requiredAmount;
        final int basePayment;
        final String npcName;
        final String description;
        
        JobConfig(String displayName, Material requiredItem, int requiredAmount, int basePayment, String npcName, String description) {
            this.displayName = displayName;
            this.requiredItem = requiredItem;
            this.requiredAmount = requiredAmount;
            this.basePayment = basePayment;
            this.npcName = npcName;
            this.description = description;
        }
    }
}
