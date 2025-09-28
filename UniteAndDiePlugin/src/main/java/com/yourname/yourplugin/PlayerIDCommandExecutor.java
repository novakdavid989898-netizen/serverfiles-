package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class PlayerIDCommandExecutor implements CommandExecutor {

    private final UniteAndDie plugin;
    private final PlayerIDManager playerIDManager;

    public PlayerIDCommandExecutor(UniteAndDie plugin, PlayerIDManager playerIDManager) {
        this.plugin = plugin;
        this.playerIDManager = playerIDManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            // Show player their own ID
            handleShowMyID(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "show":
            case "me":
                handleShowMyID(player);
                break;
            case "lookup":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /playerid lookup <PlayerID>");
                    return true;
                }
                handleLookupID(player, args[1]);
                break;
            case "generate":
                handleGenerateID(player);
                break;
            case "help":
            default:
                handleHelp(player);
                break;
        }

        return true;
    }

    private void handleShowMyID(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Looking up your Player ID...");
        
        playerIDManager.getOrGeneratePlayerID(player).thenAccept(playerID -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (playerID != null) {
                    player.sendMessage("");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.AQUA + "    🎮 Your Player ID");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.WHITE + "Player ID: " + ChatColor.GREEN + ChatColor.BOLD + playerID);
                    player.sendMessage(ChatColor.GRAY + "Use this ID to log into the");
                    player.sendMessage(ChatColor.GRAY + "web dashboard and view your stats!");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage("");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Error generating Player ID. Please contact an admin.");
                }
            });
        });
    }

    private void handleLookupID(Player player, String playerID) {
        if (playerID.length() != 9) {
            player.sendMessage(ChatColor.RED + "Player IDs must be exactly 9 characters long.");
            return;
        }

        player.sendMessage(ChatColor.YELLOW + "Looking up Player ID: " + playerID.toUpperCase() + "...");
        
        playerIDManager.getPlayerUUIDByID(playerID).thenAccept(uuid -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (uuid != null) {
                    Player targetPlayer = Bukkit.getPlayer(uuid);
                    String playerName = targetPlayer != null ? targetPlayer.getName() : "Unknown (Offline)";
                    
                    player.sendMessage("");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.AQUA + "    🔍 Player ID Lookup");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.WHITE + "Player ID: " + ChatColor.GREEN + playerID.toUpperCase());
                    player.sendMessage(ChatColor.WHITE + "Player Name: " + ChatColor.YELLOW + playerName);
                    player.sendMessage(ChatColor.WHITE + "Status: " + (targetPlayer != null ? ChatColor.GREEN + "Online" : ChatColor.GRAY + "Offline"));
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage("");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ No player found with ID: " + ChatColor.BOLD + playerID.toUpperCase());
                }
            });
        });
    }

    private void handleGenerateID(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Generating your Player ID...");
        
        playerIDManager.getOrGeneratePlayerID(player).thenAccept(playerID -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (playerID != null) {
                    player.sendMessage("");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.AQUA + "    ✨ Player ID Generated!");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage(ChatColor.WHITE + "Your Player ID: " + ChatColor.GREEN + ChatColor.BOLD + playerID);
                    player.sendMessage(ChatColor.GRAY + "This ID is now linked to your account");
                    player.sendMessage(ChatColor.GRAY + "and can be used to access the web dashboard.");
                    player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
                    player.sendMessage("");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Error generating Player ID. Please contact an admin.");
                }
            });
        });
    }

    private void handleHelp(Player player) {
        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.AQUA + "    🎮 Player ID Commands");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage(ChatColor.YELLOW + "/playerid " + ChatColor.GRAY + "- Show your Player ID");
        player.sendMessage(ChatColor.YELLOW + "/playerid show " + ChatColor.GRAY + "- Show your Player ID");
        player.sendMessage(ChatColor.YELLOW + "/playerid lookup <ID> " + ChatColor.GRAY + "- Look up a Player ID");
        player.sendMessage(ChatColor.YELLOW + "/playerid generate " + ChatColor.GRAY + "- Generate/regenerate your ID");
        player.sendMessage("");
        player.sendMessage(ChatColor.AQUA + "💡 Player IDs are 9-character codes used");
        player.sendMessage(ChatColor.AQUA + "   to access the web dashboard!");
        player.sendMessage(ChatColor.GOLD + "═══════════════════════════");
        player.sendMessage("");
    }
}
