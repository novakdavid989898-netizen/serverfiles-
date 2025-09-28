package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

public class BankerManager {

    private final UniteAndDie plugin;

    public BankerManager(UniteAndDie plugin) {
        this.plugin = plugin;
    }

    public void spawnBanker(Location location) {
        World world = location.getWorld();
        if (world == null) {
            plugin.getLogger().severe("Cannot spawn Banker in a null world!");
            return;
        }

        // Spawn the Villager on the main server thread
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Villager banker = (Villager) world.spawnEntity(location, EntityType.VILLAGER);
            
            // --- Configure Banker NPC ---
            banker.setProfession(Villager.Profession.LIBRARIAN); // A distinct look
            banker.setVillagerType(Villager.Type.PLAINS);
            banker.setCustomName(ChatColor.GOLD + "" + ChatColor.BOLD + "Banker");
            banker.setCustomNameVisible(true);
            banker.setAI(false); // Make the NPC stationary
            banker.setSilent(true);
            banker.setInvulnerable(true); // Prevent it from being killed
            
            plugin.getLogger().info("Banker NPC spawned at: " + location.toString());
        });
    }

    /**
     * Finds a Banker NPC within a specified radius of a player.
     * @param player The player to search around.
     * @param radius The search radius.
     * @return The Villager entity if a Banker is found, otherwise null.
     */
    public Villager getNearbyBanker(Player player, double radius) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (entity instanceof Villager) {
                if (entity.getCustomName() != null && ChatColor.stripColor(entity.getCustomName()).equalsIgnoreCase("Banker")) {
                    return (Villager) entity;
                }
            }
        }
        return null; // No banker found nearby
    }
}
