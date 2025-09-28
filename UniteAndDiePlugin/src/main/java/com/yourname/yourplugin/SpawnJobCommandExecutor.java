package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpawnJobCommandExecutor implements CommandExecutor {
    
    private final UniteAndDie plugin;
    private final JobManager jobManager;
    
    public SpawnJobCommandExecutor(UniteAndDie plugin, JobManager jobManager) {
        this.plugin = plugin;
        this.jobManager = jobManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can spawn job masters.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (args.length != 1) {
            player.sendMessage(ChatColor.RED + "Usage: /spawnjob <jobtype>");
            player.sendMessage(ChatColor.GRAY + "Available job types:");
            player.sendMessage(ChatColor.YELLOW + "• fisherman" + ChatColor.WHITE + " - Spawn Master Fisherman");
            player.sendMessage(ChatColor.YELLOW + "• miner" + ChatColor.WHITE + " - Spawn Mine Foreman");
            player.sendMessage(ChatColor.YELLOW + "• farmer" + ChatColor.WHITE + " - Spawn Farm Supervisor");
            player.sendMessage(ChatColor.YELLOW + "• hunter" + ChatColor.WHITE + " - Spawn Hunt Master");
            player.sendMessage(ChatColor.YELLOW + "• builder" + ChatColor.WHITE + " - Spawn Construction Chief");
            return true;
        }
        
        String jobType = args[0].toLowerCase();
        String[] validJobs = {"fisherman", "miner", "farmer", "hunter", "builder"};
        
        boolean validJob = false;
        for (String valid : validJobs) {
            if (valid.equals(jobType)) {
                validJob = true;
                break;
            }
        }
        
        if (!validJob) {
            player.sendMessage(ChatColor.RED + "Invalid job type: " + jobType);
            player.sendMessage(ChatColor.GRAY + "Valid types: fisherman, miner, farmer, hunter, builder");
            return true;
        }
        
        player.sendMessage(ChatColor.YELLOW + "Spawning " + jobType + " job master...");
        
        jobManager.spawnJobMaster(jobType, player.getLocation(), player).thenAccept(success -> {
            if (success) {
                player.sendMessage(ChatColor.GREEN + "Successfully spawned " + jobType + " job master!");
                player.sendMessage(ChatColor.GRAY + "Players can now use /job take " + jobType + " to work for this master.");
            } else {
                player.sendMessage(ChatColor.RED + "Failed to spawn job master. Check console for errors.");
            }
        });
        
        return true;
    }
}
