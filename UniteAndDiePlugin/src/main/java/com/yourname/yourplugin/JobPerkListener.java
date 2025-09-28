package com.yourname.yourplugin;

import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Item;

import java.util.Random;

public class JobPerkListener implements Listener {

    private final JobManager jobManager;
    private final Random random = new Random();

    public JobPerkListener(JobManager jobManager) {
        this.jobManager = jobManager;
    }

    /**
     * Perk for Fisherman: 15% chance to catch a second fish.
     */
    @EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH && event.getCaught() instanceof Item) {
            Player player = event.getPlayer();
            jobManager.hasActiveJobSpecialization(player.getUniqueId(), "fisherman").thenAccept(isSpecialist -> {
                if (isSpecialist && random.nextDouble() < 0.15) { // 15% chance
                    ItemStack caughtItem = ((Item) event.getCaught()).getItemStack();
                    player.getWorld().dropItemNaturally(player.getLocation(), new ItemStack(caughtItem.getType(), 1));
                }
            });
        }
    }

    /**
     * Perk for Miner: 10% chance for extra coal.
     * Perk for Farmer: 20% chance for extra carrots on mature crops.
     */
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Material blockType = event.getBlock().getType();

        // Miner Perk
        if (blockType == Material.COAL_ORE || blockType == Material.DEEPSLATE_COAL_ORE) {
            jobManager.hasActiveJobSpecialization(player.getUniqueId(), "miner").thenAccept(isSpecialist -> {
                if (isSpecialist && random.nextDouble() < 0.10) { // 10% chance
                    player.getWorld().dropItemNaturally(event.getBlock().getLocation(), new ItemStack(Material.COAL, 1));
                }
            });
        }

        // Farmer Perk (only for fully grown carrots)
        if (blockType == Material.CARROTS && event.getBlock().getBlockData() instanceof Ageable) {
            Ageable ageable = (Ageable) event.getBlock().getBlockData();
            if (ageable.getAge() == ageable.getMaximumAge()) { // Check if it's fully grown
                jobManager.hasActiveJobSpecialization(player.getUniqueId(), "farmer").thenAccept(isSpecialist -> {
                    if (isSpecialist && random.nextDouble() < 0.20) { // 20% chance
                        player.getWorld().dropItemNaturally(event.getBlock().getLocation(), new ItemStack(Material.CARROT, 1));
                    }
                });
            }
        }
    }

    /**
     * Perk for Hunter: 5% chance for a monster to drop a Small Pouch of Dinero.
     */
    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Monster && event.getEntity().getKiller() != null) {
            Player player = event.getEntity().getKiller();
            jobManager.hasActiveJobSpecialization(player.getUniqueId(), "hunter").thenAccept(isSpecialist -> {
                if (isSpecialist && random.nextDouble() < 0.05) { // 5% chance
                    int amount = random.nextInt(5) + 1; // 1 to 5 Dinero
                    player.getWorld().dropItemNaturally(event.getEntity().getLocation(), UniteAndDie.createDineroItem(amount));
                }
            });
        }
    }

    /**
     * Perk for Builder: 10% chance to get an extra item when crafting basic building materials.
     */
    @EventHandler
    public void onCraftItem(CraftItemEvent event) {
        if (event.getWhoClicked() instanceof Player) {
            Player player = (Player) event.getWhoClicked();
            ItemStack craftedItem = event.getRecipe().getResult();
            Material craftedType = craftedItem.getType();

            // Check if it's a basic building material
            if (isBuildingMaterial(craftedType)) {
                jobManager.hasActiveJobSpecialization(player.getUniqueId(), "builder").thenAccept(isSpecialist -> {
                    if (isSpecialist && random.nextDouble() < 0.10) { // 10% chance
                        // Use a delayed task to add the item after the crafting is complete
                        player.getServer().getScheduler().runTask(jobManager.getPlugin(), () -> {
                            player.getInventory().addItem(new ItemStack(craftedType, 1));
                        });
                    }
                });
            }
        }
    }

    private boolean isBuildingMaterial(Material material) {
        String name = material.name();
        return name.endsWith("_PLANKS") || name.endsWith("_SLAB") || name.endsWith("_STAIRS") || name.endsWith("_FENCE") || name.endsWith("_FENCE_GATE");
    }
}
