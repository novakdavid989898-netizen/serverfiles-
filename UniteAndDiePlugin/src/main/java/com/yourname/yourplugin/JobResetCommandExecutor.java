package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JobResetCommandExecutor implements CommandExecutor {

    private final UniteAndDie plugin;
    private final JobManager jobManager;

    public JobResetCommandExecutor(UniteAndDie plugin, JobManager jobManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        plugin.getLogger().info("DEBUG: /jobreset command called by " + sender.getName());
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        // Temporarily removed permission check for testing
        /*
        if (!player.hasPermission("dinero.admin.jobreset")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to reset job cooldowns.");
            return true;
        }
        */

        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage:");
            player.sendMessage(ChatColor.YELLOW + "/jobreset all " + ChatColor.GRAY + "- Reset all players' job delivery timers");
            player.sendMessage(ChatColor.YELLOW + "/jobreset <player> " + ChatColor.GRAY + "- Reset specific player's job delivery timer");
            player.sendMessage(ChatColor.YELLOW + "/jobreset quit <player> " + ChatColor.GRAY + "- Reset specific player's quit cooldown");
            player.sendMessage(ChatColor.YELLOW + "/jobreset quit all " + ChatColor.GRAY + "- Reset all players' quit cooldowns");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "all":
                handleResetAll(player);
                break;
            case "quit":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /jobreset quit <player|all>");
                    return true;
                }
                if (args[1].equalsIgnoreCase("all")) {
                    handleResetQuitAll(player);
                } else {
                    handleResetQuitPlayer(player, args[1]);
                }
                break;
            default:
                // Assume it's a player name
                handleResetPlayer(player, args[0]);
                break;
        }

        return true;
    }

    private void handleResetAll(Player admin) {
        plugin.getLogger().info("DEBUG: handleResetAll called by " + admin.getName());
        admin.sendMessage(ChatColor.YELLOW + "Resetting job delivery timers for all players...");

        try (Connection conn = plugin.getNewConnection()) {
            String sql = "UPDATE player_jobs SET next_delivery_due_timestamp = datetime('now', '-1 minute')";
            plugin.getLogger().info("DEBUG: Executing SQL: " + sql);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                int affectedRows = pstmt.executeUpdate();
                plugin.getLogger().info("DEBUG: Affected rows: " + affectedRows);
                admin.sendMessage(ChatColor.GREEN + "Successfully reset job delivery timers for " + 
                                ChatColor.GOLD + affectedRows + ChatColor.GREEN + " players.");
                admin.sendMessage(ChatColor.GRAY + "All players with jobs can now deliver immediately!");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error resetting all job timers: " + e.getMessage());
            e.printStackTrace();
            admin.sendMessage(ChatColor.RED + "Database error occurred. Check console.");
        }
    }

    private void handleResetPlayer(Player admin, String targetPlayerName) {
        plugin.getLogger().info("DEBUG: handleResetPlayer called by " + admin.getName() + " for target " + targetPlayerName);
        Player targetPlayer = Bukkit.getPlayerExact(targetPlayerName);
        if (targetPlayer == null) {
            admin.sendMessage(ChatColor.RED + "Player '" + targetPlayerName + "' not found or not online.");
            return;
        }

        admin.sendMessage(ChatColor.YELLOW + "Resetting job delivery timer for " + targetPlayer.getName() + "...");

        try (Connection conn = plugin.getNewConnection()) {
            String sql = "UPDATE player_jobs SET next_delivery_due_timestamp = datetime('now', '-1 minute') WHERE player_uuid = ?";
            plugin.getLogger().info("DEBUG: Executing SQL: " + sql + " with UUID: " + targetPlayer.getUniqueId().toString());
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, targetPlayer.getUniqueId().toString());
                int affectedRows = pstmt.executeUpdate();
                plugin.getLogger().info("DEBUG: Affected rows: " + affectedRows);
                
                if (affectedRows > 0) {
                    admin.sendMessage(ChatColor.GREEN + "Successfully reset job delivery timer for " + 
                                    ChatColor.GOLD + targetPlayer.getName() + ChatColor.GREEN + ".");
                    targetPlayer.sendMessage(ChatColor.GREEN + "Your job delivery timer has been reset by an admin. You can deliver now!");
                } else {
                    admin.sendMessage(ChatColor.YELLOW + targetPlayer.getName() + " doesn't have an active job.");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error resetting job timer for " + targetPlayerName + ": " + e.getMessage());
            e.printStackTrace();
            admin.sendMessage(ChatColor.RED + "Database error occurred. Check console.");
        }
    }

    private void handleResetQuitAll(Player admin) {
        admin.sendMessage(ChatColor.YELLOW + "Resetting job quit cooldowns for all players...");

        try (Connection conn = plugin.getNewConnection()) {
            String sql = "UPDATE player_jobs SET last_job_quit_tick = 0";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                int affectedRows = pstmt.executeUpdate();
                admin.sendMessage(ChatColor.GREEN + "Successfully reset job quit cooldowns for " + 
                                ChatColor.GOLD + affectedRows + ChatColor.GREEN + " players.");
                admin.sendMessage(ChatColor.GRAY + "All players can now quit and take new jobs immediately!");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error resetting all quit cooldowns: " + e.getMessage());
            admin.sendMessage(ChatColor.RED + "Database error occurred. Check console.");
        }
    }

    private void handleResetQuitPlayer(Player admin, String targetPlayerName) {
        Player targetPlayer = Bukkit.getPlayerExact(targetPlayerName);
        if (targetPlayer == null) {
            admin.sendMessage(ChatColor.RED + "Player '" + targetPlayerName + "' not found or not online.");
            return;
        }

        admin.sendMessage(ChatColor.YELLOW + "Resetting job quit cooldown for " + targetPlayer.getName() + "...");

        try (Connection conn = plugin.getNewConnection()) {
            String sql = "UPDATE player_jobs SET last_job_quit_tick = 0 WHERE player_uuid = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, targetPlayer.getUniqueId().toString());
                int affectedRows = pstmt.executeUpdate();
                
                if (affectedRows > 0) {
                    admin.sendMessage(ChatColor.GREEN + "Successfully reset job quit cooldown for " + 
                                    ChatColor.GOLD + targetPlayer.getName() + ChatColor.GREEN + ".");
                    targetPlayer.sendMessage(ChatColor.GREEN + "Your job quit cooldown has been reset by an admin. You can quit and take a new job now!");
                } else {
                    admin.sendMessage(ChatColor.YELLOW + targetPlayer.getName() + " doesn't have an active job.");
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Error resetting quit cooldown for " + targetPlayerName + ": " + e.getMessage());
            admin.sendMessage(ChatColor.RED + "Database error occurred. Check console.");
        }
    }
}
