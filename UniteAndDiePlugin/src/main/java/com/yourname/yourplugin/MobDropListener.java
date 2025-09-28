package com.yourname.yourplugin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

public class MobDropListener implements Listener {

    private final UniteAndDie plugin;
    private final Random random;

    public MobDropListener(UniteAndDie plugin) {
        this.plugin = plugin;
        this.random = new Random();
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) {
            return; // Only drop dinero if a player killed the entity
        }

        // Define mob-specific Dinero drop rates and amounts
        double dropChance = 0.0;
        int minAmount = 1;
        int maxAmount = 1;
        
        switch (entity.getType()) {
            // Common Hostile Mobs - Low chance, small amounts
            case ZOMBIE:
                dropChance = 0.20; // 20% chance
                minAmount = 1; maxAmount = 2; // 1-2 Dinero
                break;
            case SKELETON:
                dropChance = 0.25; // 25% chance
                minAmount = 1; maxAmount = 3; // 1-3 Dinero
                break;
            case SPIDER:
            case CAVE_SPIDER:
                dropChance = 0.15; // 15% chance
                minAmount = 1; maxAmount = 2; // 1-2 Dinero
                break;
            case CREEPER:
                dropChance = 0.30; // 30% chance (dangerous mob)
                minAmount = 2; maxAmount = 4; // 2-4 Dinero
                break;
            case ENDERMAN:
                dropChance = 0.40; // 40% chance (rare mob)
                minAmount = 3; maxAmount = 6; // 3-6 Dinero
                break;
                
            // Nether Mobs - Higher rewards
            case BLAZE:
                dropChance = 0.50; // 50% chance
                minAmount = 4; maxAmount = 8; // 4-8 Dinero
                break;
            case WITHER_SKELETON:
                dropChance = 0.60; // 60% chance
                minAmount = 5; maxAmount = 10; // 5-10 Dinero
                break;
            case GHAST:
                dropChance = 0.80; // 80% chance (hard to kill)
                minAmount = 10; maxAmount = 20; // 10-20 Dinero
                break;
                
            // Animals - Very low chance, small amounts
            case COW:
            case PIG:
            case SHEEP:
            case CHICKEN:
                dropChance = 0.05; // 5% chance
                minAmount = 1; maxAmount = 1; // 1 Dinero
                break;
                
            // Boss Mobs - Guaranteed high rewards
            case WITHER:
                dropChance = 1.0; // 100% chance
                minAmount = 50; maxAmount = 100; // 50-100 Dinero
                break;
            case ENDER_DRAGON:
                dropChance = 1.0; // 100% chance
                minAmount = 100; maxAmount = 200; // 100-200 Dinero
                break;
                
            default:
                return; // No Dinero drop for other mobs
        }
        
        // Roll for drop
        if (random.nextDouble() < dropChance) {
            int amount = minAmount + random.nextInt(maxAmount - minAmount + 1);
            ItemStack dinero = UniteAndDie.createDineroItem(amount);
            entity.getWorld().dropItemNaturally(entity.getLocation(), dinero);
            
            // Optional: Notify player
            killer.sendMessage("§6+" + amount + " Dinero dropped!");
        }
    }
}
