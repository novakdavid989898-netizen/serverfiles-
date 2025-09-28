package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class BankCommandExecutor implements CommandExecutor {

    private final DineroManager dineroManager;
    private final BankerManager bankerManager;

    public BankCommandExecutor(DineroManager dineroManager, BankerManager bankerManager) {
        this.dineroManager = dineroManager;
        this.bankerManager = bankerManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            sendHelpMessage(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "balance":
                handleBalanceCommand(player);
                break;
            case "deposit":
                handleDepositCommand(player, args);
                break;
            case "withdraw":
                handleWithdrawCommand(player, args);
                break;
            default:
                sendHelpMessage(player);
                break;
        }
        return true;
    }

    private void sendHelpMessage(Player player) {
        player.sendMessage(ChatColor.GOLD + "--- Bank Commands ---");
        player.sendMessage(ChatColor.YELLOW + "/bank balance" + ChatColor.GRAY + " - Check your bank balance (can be used anywhere).");
        player.sendMessage(ChatColor.YELLOW + "/bank deposit <amount|all>" + ChatColor.GRAY + " - Deposit physical Dinero (must be near a Banker).");
        player.sendMessage(ChatColor.YELLOW + "/bank withdraw <amount|all>" + ChatColor.GRAY + " - Withdraw Dinero (must be near a Banker).");
    }

    private void handleBalanceCommand(Player player) {
        dineroManager.getBalance(player.getUniqueId()).thenAccept(balance -> {
            player.sendMessage(ChatColor.YELLOW + "You have " + ChatColor.GOLD + balance + " Dinero" + ChatColor.YELLOW + " in your bank account.");
        });
    }

    private void handleDepositCommand(Player player, String[] args) {
        // --- Proximity Check ---
        if (bankerManager.getNearbyBanker(player, 10.0) == null) {
            player.sendMessage(ChatColor.RED + "You must be within 10 blocks of a Banker to deposit Dinero.");
            return;
        }

        if (args.length != 2) {
            player.sendMessage(ChatColor.RED + "Usage: /bank deposit <amount|all>");
            return;
        }

        // --- Logic for depositing all Dinero ---
        if (args[1].equalsIgnoreCase("all")) {
            int totalPhysicalDinero = 0;
            for (ItemStack item : player.getInventory().getContents()) {
                if (UniteAndDie.isDineroItem(item)) {
                    totalPhysicalDinero += item.getAmount();
                }
            }

            if (totalPhysicalDinero == 0) {
                player.sendMessage(ChatColor.RED + "You have no physical Dinero to deposit.");
                return;
            }

            // Make the variable final so it can be used in the lambda expression below
            final int finalTotalPhysicalDinero = totalPhysicalDinero;

            // Remove all physical Dinero and add to balance
            player.getInventory().remove(UniteAndDie.createDineroItem(1).getType());
            dineroManager.addBalance(player.getUniqueId(), finalTotalPhysicalDinero).thenAccept(success -> {
                player.sendMessage(ChatColor.GREEN + "Successfully deposited " + ChatColor.GOLD + finalTotalPhysicalDinero + " Dinero" + ChatColor.GREEN + " into your account.");
            });
            return;
        }

        // --- Logic for depositing a specific amount ---
        int amount;
        try {
            amount = Integer.parseInt(args[1]);
            if (amount <= 0) {
                player.sendMessage(ChatColor.RED + "Deposit amount must be positive.");
                return;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Invalid amount specified.");
            return;
        }

        int physicalDineroCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (UniteAndDie.isDineroItem(item)) {
                physicalDineroCount += item.getAmount();
            }
        }

        if (physicalDineroCount < amount) {
            player.sendMessage(ChatColor.RED + "You only have " + ChatColor.GOLD + physicalDineroCount + " physical Dinero" + ChatColor.RED + ". Not enough to deposit " + amount + ".");
            return;
        }

        // Make the variable final for the lambda expression
        final int finalAmount = amount;

        // Remove the specified amount and add to balance
        // player.getInventory().removeItem(UniteAndDie.createDineroItem(finalAmount)); // This is bugged
        
        // --- Correct, manual removal of items ---
        ItemStack[] contents = player.getInventory().getContents();
        int amountToRemove = finalAmount;
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (UniteAndDie.isDineroItem(item)) {
                int stackAmount = item.getAmount();
                if (amountToRemove >= stackAmount) {
                    // Remove the whole stack and continue
                    amountToRemove -= stackAmount;
                    player.getInventory().setItem(i, null);
                } else {
                    // Remove a partial amount from the stack and stop
                    item.setAmount(stackAmount - amountToRemove);
                    amountToRemove = 0;
                }
            }
            if (amountToRemove == 0) {
                break;
            }
        }
        
        dineroManager.addBalance(player.getUniqueId(), finalAmount).thenAccept(success -> {
            player.sendMessage(ChatColor.GREEN + "Successfully deposited " + ChatColor.GOLD + finalAmount + " Dinero" + ChatColor.GREEN + " into your account.");
        });
    }

    private void handleWithdrawCommand(Player player, String[] args) {
        // --- Proximity Check ---
        if (bankerManager.getNearbyBanker(player, 10.0) == null) {
            player.sendMessage(ChatColor.RED + "You must be within 10 blocks of a Banker to withdraw Dinero.");
            return;
        }

        if (args.length != 2) {
            player.sendMessage(ChatColor.RED + "Usage: /bank withdraw <amount|all>");
            return;
        }

        dineroManager.getBalance(player.getUniqueId()).thenAccept(balance -> {
            int amountToWithdraw;

            if (args[1].equalsIgnoreCase("all")) {
                amountToWithdraw = balance;
            } else {
                try {
                    amountToWithdraw = Integer.parseInt(args[1]);
                    if (amountToWithdraw <= 0) {
                        player.sendMessage(ChatColor.RED + "Withdraw amount must be positive.");
                        return;
                    }
                    if (amountToWithdraw > balance) {
                        player.sendMessage(ChatColor.RED + "You do not have enough Dinero in your bank to withdraw that amount.");
                        return;
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage(ChatColor.RED + "Invalid amount specified.");
                    return;
                }
            }

            if (amountToWithdraw == 0) {
                player.sendMessage(ChatColor.RED + "You have no Dinero to withdraw.");
                return;
            }

            dineroManager.removeBalance(player.getUniqueId(), amountToWithdraw).thenAccept(success -> {
                if (success) {
                    player.getInventory().addItem(UniteAndDie.createDineroItem(amountToWithdraw));
                    player.sendMessage(ChatColor.GREEN + "Successfully withdrew " + ChatColor.GOLD + amountToWithdraw + " Dinero" + ChatColor.GREEN + " from your account.");
                } else {
                    player.sendMessage(ChatColor.RED + "An error occurred during withdrawal."); // Should not happen with checks above
                }
            });
        });
    }
}
