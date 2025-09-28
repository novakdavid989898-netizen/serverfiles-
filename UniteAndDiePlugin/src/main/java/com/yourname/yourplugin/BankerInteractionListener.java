package com.yourname.yourplugin;

import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

public class BankerInteractionListener implements Listener {

    private final DineroManager dineroManager;

    public BankerInteractionListener(DineroManager dineroManager) {
        this.dineroManager = dineroManager;
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Entity clickedEntity = event.getRightClicked();
        if (!(clickedEntity instanceof Villager)) {
            return;
        }

        if (clickedEntity.getCustomName() != null && ChatColor.stripColor(clickedEntity.getCustomName()).equalsIgnoreCase("Banker")) {
            event.setCancelled(true); // Prevent the default Villager trade GUI
            
            Player player = event.getPlayer();
            openBankMenu(player);
        }
    }

    private void openBankMenu(Player player) {
        player.sendMessage(ChatColor.GOLD + "--- Bank of UniteAndDie ---");
        
        dineroManager.getBalance(player.getUniqueId()).thenAccept(balance -> {
            player.sendMessage(ChatColor.YELLOW + "Your current bank balance: " + ChatColor.GOLD + balance + " Dinero");
        });

        // Clickable Deposit Text
        TextComponent depositMessage = new TextComponent("  [DEPOSIT ALL]");
        depositMessage.setColor(net.md_5.bungee.api.ChatColor.GREEN);
        depositMessage.setBold(true);
        depositMessage.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/bank deposit all"));
        
        TextComponent depositHover = new TextComponent("Click to deposit all physical Dinero from your inventory.");
        //depositMessage.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(depositHover).create()));

        // Clickable Withdraw Text
        TextComponent withdrawMessage = new TextComponent("  [WITHDRAW]");
        withdrawMessage.setColor(net.md_5.bungee.api.ChatColor.RED);
        withdrawMessage.setBold(true);
        withdrawMessage.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/bank withdraw "));

        TextComponent withdrawHover = new TextComponent("Click to start withdrawing Dinero.");
        //withdrawMessage.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(withdrawHover).create()));

        player.spigot().sendMessage(depositMessage, new TextComponent(" "), withdrawMessage);
        player.sendMessage(ChatColor.GRAY + "Or use the /bank command for more options.");
    }
}
