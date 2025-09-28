package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.util.RayTraceResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JobCommandExecutor implements CommandExecutor {
    
    private final UniteAndDie plugin;
    private final JobManager jobManager;
    
    public JobCommandExecutor(UniteAndDie plugin, JobManager jobManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use job commands.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length == 0) {
            sendJobHelp(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "list":
                showJobList(player);
                break;
                
            case "take":
            case "join":
                if (args.length != 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /job take <jobtype>");
                    player.sendMessage(ChatColor.GRAY + "Available jobs: fisherman, miner, farmer, hunter, builder");
                    return true;
                }
                handleTakeJob(player, args[1]);
                break;
                
            case "quit":
            case "leave":
                handleQuitJob(player);
                break;
                
            case "status":
            case "info":
                showJobStatus(player);
                break;
                
            case "admin":
                handleAdminCommand(player, args);
                break;
                
            case "debug":
                handleDebugCommand(player);
                break;
                
            case "help":
                sendJobHelp(player);
                break;
                
            default:
                player.sendMessage(ChatColor.RED + "Unknown job command. Use " + ChatColor.YELLOW + "/job help" + ChatColor.RED + " for help.");
                break;
        }
        
        return true;
    }
    
    private void sendJobHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== JOB SYSTEM HELP ===");
        player.sendMessage(ChatColor.YELLOW + "/job list" + ChatColor.WHITE + " - Show all available jobs");
        player.sendMessage(ChatColor.YELLOW + "/job take <type>" + ChatColor.WHITE + " - Take a job (fisherman, miner, farmer, hunter, builder)");
        player.sendMessage(ChatColor.YELLOW + "/job quit" + ChatColor.WHITE + " - Quit your current job (7-day cooldown)");
        player.sendMessage(ChatColor.YELLOW + "/job status" + ChatColor.WHITE + " - Check your job status and next delivery");
        player.sendMessage(ChatColor.YELLOW + "/job help" + ChatColor.WHITE + " - Show this help");
        if (player.hasPermission("uniteanddie.admin")) {
            player.sendMessage(ChatColor.GOLD + "--- Admin Commands ---");
            player.sendMessage(ChatColor.YELLOW + "/job admin remove" + ChatColor.WHITE + " - Removes the Job Master you are looking at.");
            player.sendMessage(ChatColor.YELLOW + "/job admin removeall" + ChatColor.WHITE + " - Removes ALL Job Masters on the server.");
        }
        player.sendMessage("");
        player.sendMessage(ChatColor.GRAY + "Jobs pay every 2 days. Find job masters with /spawnjob (admin only)");
        player.sendMessage(ChatColor.GRAY + "Streak bonuses: +10% pay for each consecutive delivery!");
    }
    
    private void showJobList(Player player) {
        player.sendMessage(jobManager.getJobListString());
    }
    
    private void handleTakeJob(Player player, String jobType) {
        player.sendMessage(ChatColor.YELLOW + "Taking job...");
        
        jobManager.takeJob(player, jobType.toLowerCase()).thenAccept(result -> {
            player.sendMessage(result);
        });
    }
    
    private void handleQuitJob(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Processing job resignation...");
        
        jobManager.quitJob(player).thenAccept(result -> {
            player.sendMessage(result);
        });
    }
    
    private void showJobStatus(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Checking job status...");
        
        jobManager.getJobStatus(player).thenAccept(status -> {
            player.sendMessage(ChatColor.GOLD + "=== YOUR JOB STATUS ===");
            player.sendMessage(status);
        });
    }
    
    private void handleAdminCommand(Player player, String[] args) {
        if (!player.hasPermission("uniteanddie.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use admin commands.");
            return;
        }

        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /job admin <remove|removeall>");
            return;
        }

        String subCommand = args[1].toLowerCase();
        if (subCommand.equals("remove")) {
            // Logic to remove the targeted Job Master
            Entity targetEntity = getTarget(player, 5); // 5 block range
            if (targetEntity instanceof Villager) {
                Villager target = (Villager) targetEntity;
                jobManager.removeJobMaster(target.getUniqueId()).thenAccept(success -> {
                    if (success) {
                        player.sendMessage(ChatColor.GREEN + "Successfully removed Job Master: " + target.getCustomName());
                    } else {
                        player.sendMessage(ChatColor.RED + "That villager is not a registered Job Master.");
                    }
                });
            } else {
                player.sendMessage(ChatColor.RED + "You are not looking at a villager.");
            }
        } else if (subCommand.equals("removeall")) {
            // Logic to remove all Job Masters
            player.sendMessage(ChatColor.YELLOW + "Removing all Job Masters...");
            jobManager.removeAllJobMasters().thenAccept(count -> {
                if (count >= 0) {
                    player.sendMessage(ChatColor.GREEN + "Successfully removed " + count + " Job Masters from the server.");
                } else {
                    player.sendMessage(ChatColor.RED + "An error occurred while removing Job Masters. Check the console.");
                }
            });
        } else {
            player.sendMessage(ChatColor.RED + "Unknown admin command. Usage: /job admin <remove|removeall>");
        }
    }

    private Entity getTarget(Player player, int range) {
        for (Entity entity : player.getNearbyEntities(range, range, range)) {
            if (player.hasLineOfSight(entity) && entity instanceof Villager) {
                return entity;
            }
        }
        return null;
    }
    
    private void handleDebugCommand(Player player) {
        if (!player.hasPermission("uniteanddie.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use debug commands.");
            return;
        }
        
        player.sendMessage(ChatColor.GOLD + "=== JOB MASTER DEBUG INFO ===");
        
        try (Connection conn = plugin.getNewConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT npc_uuid, job_type, npc_name FROM job_npcs")) {
            
            ResultSet rs = pstmt.executeQuery();
            int count = 0;
            
            while (rs.next()) {
                count++;
                String uuid = rs.getString("npc_uuid");
                String jobType = rs.getString("job_type");
                String name = rs.getString("npc_name");
                
                player.sendMessage(ChatColor.YELLOW + "" + count + ". " + ChatColor.WHITE + name + " (" + jobType + ")");
                player.sendMessage(ChatColor.GRAY + "   UUID: " + uuid);
            }
            
            if (count == 0) {
                player.sendMessage(ChatColor.RED + "No Job Master NPCs found in database!");
                player.sendMessage(ChatColor.GRAY + "Use /spawnjob <type> to create some.");
            } else {
                player.sendMessage(ChatColor.GREEN + "Found " + count + " Job Master NPCs in database.");
            }
            
        } catch (SQLException e) {
            player.sendMessage(ChatColor.RED + "Database error: " + e.getMessage());
            plugin.getLogger().severe("Debug command database error: " + e.getMessage());
        }
    }
}
