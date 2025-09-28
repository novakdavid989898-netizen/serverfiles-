package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class DineroCommandExecutor implements CommandExecutor {

    private final UniteAndDie plugin;
    private final DineroManager dineroManager;

    public DineroCommandExecutor(UniteAndDie plugin, DineroManager dineroManager) {
        this.plugin = plugin;
        this.dineroManager = dineroManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;
        UUID playerUuid = player.getUniqueId(); // Define playerUuid here

        if (args.length == 0) {
            sendHelpMessage(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "balance":
                handleBalanceCommand(player, args);
                break;
            case "pay":
                handlePayCommand(player, args);
                break;
            case "withdraw":
                handleWithdrawCommand(player, args);
                break;
            case "admin":
                handleAdminCommand(player, args);
                break;
            case "convert":
                handleConvertCommand(player);
                break;
            default:
                sendHelpMessage(player);
                break;
        }

        return true;
    }

    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.YELLOW + "--- Dinero Commands ---");
        player.sendMessage(ChatColor.YELLOW + "/dinero balance [player]" + ChatColor.GRAY + " - Check your virtual balance.");
        player.sendMessage(ChatColor.YELLOW + "/dinero pay <player> <amount>" + ChatColor.GRAY + " - Pay another player from your balance.");
        player.sendMessage(ChatColor.YELLOW + "/dinero convert" + ChatColor.GRAY + " - Deposit all physical Dinero into your virtual balance.");
        player.sendMessage(ChatColor.YELLOW + "/dinero withdraw <amount>" + ChatColor.GRAY + " - Withdraw Dinero from your balance to physical items.");
        if (player.hasPermission("dinero.admin")) {
            player.sendMessage(ChatColor.YELLOW + "/dinero admin <add|remove|set> <player> <amount>" + ChatColor.GRAY + " - Admin controls.");
        }
    }

    private void handleBalanceCommand(Player player, String[] args) {
        // Removed local playerUuid declaration here, as it's passed into onCommand
        String targetName = player.getName();

        if (args.length == 2) {
            // Check other player's balance
            String otherPlayerName = args[1];
            dineroManager.getUUIDFromName(otherPlayerName).thenAccept(uuid -> {
                if (uuid != null) {
                    dineroManager.getBalance(uuid).thenAccept(balance -> {
                        player.sendMessage(ChatColor.YELLOW + otherPlayerName + ChatColor.GRAY + " has " + ChatColor.GOLD + balance + " Dinero in their account.");
                    });
                } else {
                    player.sendMessage(ChatColor.RED + "Player '" + otherPlayerName + "' not found.");
                }
            });
        } else if (args.length == 1) {
            // Check own balance
            dineroManager.getBalance(player.getUniqueId()).thenAccept(balance -> {
                player.sendMessage(ChatColor.YELLOW + "You have " + ChatColor.GOLD + balance + " Dinero in your account.");
            });
        } else {
            player.sendMessage(ChatColor.RED + "Usage: /dinero balance [player]");
        }
    }

    private void handlePayCommand(Player player, String[] args) {
        if (args.length != 3) {
            player.sendMessage(ChatColor.RED + "Usage: /dinero pay <player> <amount>");
            return;
        }

        String targetName = args[1];
        int amount;
        try {
            amount = Integer.parseInt(args[2]);
            if (amount <= 0) {
                player.sendMessage(ChatColor.RED + "Amount must be a positive number.");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Invalid amount.");
            return;
        }

        dineroManager.getUUIDFromName(targetName).thenAccept(targetUuid -> {
            if (targetUuid == null) {
                player.sendMessage(ChatColor.RED + "Player '" + targetName + "' not found.");
                return;
            }

            dineroManager.removeBalance(player.getUniqueId(), amount).thenAccept(success -> {
                if (success) {
                    dineroManager.addBalance(targetUuid, amount).thenAccept(targetSuccess -> {
                        if (targetSuccess) {
                            player.sendMessage(ChatColor.GREEN + "You paid " + ChatColor.GOLD + amount + " Dinero to " + ChatColor.YELLOW + targetName + ".");
                            Player targetPlayer = plugin.getServer().getPlayer(targetUuid);
                            if (targetPlayer != null && targetPlayer.isOnline()) {
                                targetPlayer.sendMessage(ChatColor.GREEN + player.getName() + " paid you " + ChatColor.GOLD + amount + " Dinero.");
                            }
                        } else {
                            // This should theoretically not happen if removeBalance succeeded
                            player.sendMessage(ChatColor.RED + "An error occurred while crediting " + targetName + ".");
                            // Consider refunding player's balance here if this path is possible
                        }
                    });
                } else {
                    player.sendMessage(ChatColor.RED + "You do not have enough Dinero to make this payment.");
                }
            });
        });
    }

    private void handleWithdrawCommand(Player player, String[] args) {
        if (args.length != 2) {
            player.sendMessage(ChatColor.RED + "Usage: /dinero withdraw <amount>");
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
            if (amount <= 0) {
                player.sendMessage(ChatColor.RED + "Amount must be a positive number.");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Invalid amount.");
            return;
        }

        dineroManager.removeBalance(player.getUniqueId(), amount).thenAccept(success -> {
            if (success) {
                // Give Dinero items to player
                ItemStack dineroItem = UniteAndDie.createDineroItem(amount);
                player.getInventory().addItem(dineroItem);
                player.sendMessage(ChatColor.GREEN + "Withdrew " + ChatColor.GOLD + amount + " Dinero " + ChatColor.GREEN + "from your balance.");
                player.updateInventory();
            } else {
                player.sendMessage(ChatColor.RED + "You do not have enough Dinero in your balance to withdraw that amount.");
            }
        });
    }

    private void handleAdminCommand(Player player, String[] args) {
        if (!player.hasPermission("dinero.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use admin commands.");
            return;
        }

        if (args.length != 4) {
            player.sendMessage(ChatColor.RED + "Usage: /dinero admin <add|remove|set> <player> <amount>");
            return;
        }

        String subCommand = args[1].toLowerCase();
        String targetName = args[2];
        int amount;
        try {
            amount = Integer.parseInt(args[3]);
            if (amount < 0 && !subCommand.equals("set")) {
                player.sendMessage(ChatColor.RED + "Amount must be a non-negative number for add/remove.");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Invalid amount.");
            return;
        }

        dineroManager.getUUIDFromName(targetName).thenAccept(targetUuid -> {
            if (targetUuid == null) {
                player.sendMessage(ChatColor.RED + "Player '" + targetName + "' not found.");
                return;
            }

            switch (subCommand) {
                case "add":
                    dineroManager.addBalance(targetUuid, amount).thenAccept(success -> {
                        if (success) player.sendMessage(ChatColor.GREEN + "Added " + ChatColor.GOLD + amount + " Dinero to " + ChatColor.YELLOW + targetName + "'s balance.");
                        else player.sendMessage(ChatColor.RED + "Failed to add Dinero.");
                    });
                    break;
                case "remove":
                    dineroManager.removeBalance(targetUuid, amount).thenAccept(success -> {
                        if (success) player.sendMessage(ChatColor.GREEN + "Removed " + ChatColor.GOLD + amount + " Dinero from " + ChatColor.YELLOW + targetName + "'s balance.");
                        else player.sendMessage(ChatColor.RED + "Failed to remove Dinero or insufficient funds.");
                    });
                    break;
                case "set":
                    dineroManager.setBalance(targetUuid, amount).thenAccept(success -> {
                        if (success) player.sendMessage(ChatColor.GREEN + "Set " + ChatColor.YELLOW + targetName + "'s balance to " + ChatColor.GOLD + amount + " Dinero.");
                        else player.sendMessage(ChatColor.RED + "Failed to set Dinero balance.");
                    });
                    break;
                default:
                    player.sendMessage(ChatColor.RED + "Usage: /dinero admin <add|remove|set> <player> <amount>");
                    break;
            }
        });
    }
    
    private void handleConvertCommand(Player player) {
        player.sendMessage(ChatColor.YELLOW + "Converting physical Dinero to virtual balance...");
        
        int totalPhysicalDinero = 0;
        
        // Count all physical Dinero in inventory
        for (ItemStack item : player.getInventory().getContents()) {
            if (UniteAndDie.isDineroItem(item)) {
                totalPhysicalDinero += item.getAmount();
            }
        }
        
        if (totalPhysicalDinero == 0) {
            player.sendMessage(ChatColor.RED + "You don't have any physical Dinero items to convert.");
            return;
        }
        
        // Remove all physical Dinero from inventory
        int remainingToRemove = totalPhysicalDinero;
        for (ItemStack item : player.getInventory().getContents()) {
            if (remainingToRemove <= 0) break;
            
            if (UniteAndDie.isDineroItem(item)) {
                int currentStackAmount = item.getAmount();
                
                if (currentStackAmount <= remainingToRemove) {
                    item.setAmount(0); // Remove entire stack
                    remainingToRemove -= currentStackAmount;
                } else {
                    item.setAmount(currentStackAmount - remainingToRemove); // Remove partial stack
                    remainingToRemove = 0;
                }
            }
        }
        
        player.updateInventory();
        
        // Make final for lambda
        final int finalPhysicalDinero = totalPhysicalDinero;
        
        // Add to virtual balance
        dineroManager.addBalance(player.getUniqueId(), finalPhysicalDinero).thenAccept(success -> {
            if (success) {
                player.sendMessage(ChatColor.GREEN + "Successfully converted " + ChatColor.GOLD + finalPhysicalDinero + 
                                 " physical Dinero" + ChatColor.GREEN + " to your virtual balance!");
                player.sendMessage(ChatColor.GRAY + "Use " + ChatColor.YELLOW + "/dinero balance" + ChatColor.GRAY + " to check your new balance.");
            } else {
                player.sendMessage(ChatColor.RED + "Error converting physical Dinero to virtual balance!");
                plugin.getLogger().warning("Failed to convert " + finalPhysicalDinero + " physical Dinero for " + player.getName());
            }
        });
    }
}
