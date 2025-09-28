package com.yourname.yourplugin;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.ChatColor;

public class MerchantManager {

    private final UniteAndDie plugin;
    private final MarketEconomyManager marketManager;

    public MerchantManager(UniteAndDie plugin, MarketEconomyManager marketManager) {
        this.plugin = plugin;
        this.marketManager = marketManager;
    }

    public void spawnLowLevelMerchant(Location location) {
        Villager merchant = (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
        merchant.setCustomName(ChatColor.YELLOW + "Low-Level Dinero Merchant");
        merchant.setCustomNameVisible(true);
        merchant.setAI(false); // Prevent the villager from wandering too much
        merchant.setPersistent(true); // Keep it from despawning
        merchant.setInvulnerable(true); // Make it invincible
        merchant.setProfession(Villager.Profession.LIBRARIAN); // Example profession
        merchant.setVillagerLevel(1); // Set level to prevent default trade generation
        merchant.setVillagerExperience(0); // Set experience to prevent leveling up
        merchant.setVillagerType(Villager.Type.PLAINS); // Example type

        // Create trades synchronously to ensure they're set immediately
        try {
            List<MerchantRecipe> trades = createLowLevelDynamicTrades().join(); // Block until trades are created
            merchant.setRecipes(trades);
            plugin.getLogger().info("Spawned Low-Level Merchant with " + trades.size() + " trades at " + location.toString());

            // Database saving will be handled by the main plugin
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create trades for Low-Level Merchant: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void spawnMidLevelMerchant(Location location) {
        Villager merchant = (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
        merchant.setCustomName(ChatColor.AQUA + "Mid-Level Dinero Merchant");
        merchant.setCustomNameVisible(true);
        merchant.setAI(false);
        merchant.setPersistent(true);
        merchant.setInvulnerable(true);
        merchant.setProfession(Villager.Profession.MASON);
        merchant.setVillagerLevel(1); // Set level to prevent default trade generation
        merchant.setVillagerExperience(0); // Set experience to prevent leveling up
        merchant.setVillagerType(Villager.Type.TAIGA);

        try {
            List<MerchantRecipe> trades = createMidLevelDynamicTrades().join();
            merchant.setRecipes(trades);
            plugin.getLogger().info("Spawned Mid-Level Merchant with " + trades.size() + " trades at " + location.toString());
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create trades for Mid-Level Merchant: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void spawnHighLevelMerchant(Location location) {
        Villager merchant = (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
        merchant.setCustomName(ChatColor.LIGHT_PURPLE + "High-Level Dinero Merchant");
        merchant.setCustomNameVisible(true);
        merchant.setAI(false);
        merchant.setPersistent(true);
        merchant.setInvulnerable(true);
        merchant.setProfession(Villager.Profession.LIBRARIAN); // Use LIBRARIAN like Low-Level (working one)
        merchant.setVillagerLevel(1); // Set level to prevent default trade generation
        merchant.setVillagerExperience(0); // Set experience to prevent leveling up
        merchant.setVillagerType(Villager.Type.PLAINS); // Use same as Low-Level
        
        // Additional protection against trade resets
        merchant.setRecipes(new java.util.ArrayList<>()); // Clear any existing recipes first

        try {
            List<MerchantRecipe> trades = createHighLevelDynamicTrades().join();
            merchant.setRecipes(trades);
            plugin.getLogger().info("Spawned High-Level Merchant with " + trades.size() + " trades at " + location.toString());
            
            // Force-set the profession again after setting trades as extra protection
            merchant.setProfession(Villager.Profession.LIBRARIAN);
            
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create trades for High-Level Merchant: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void spawnPremiumMerchant(Location location) {
        Villager merchant = (Villager) location.getWorld().spawnEntity(location, EntityType.VILLAGER);
        merchant.setCustomName(ChatColor.GOLD + "Premium Dinero Merchant");
        merchant.setCustomNameVisible(true);
        merchant.setAI(false);
        merchant.setPersistent(true);
        merchant.setInvulnerable(true);
        merchant.setProfession(Villager.Profession.LIBRARIAN);
        merchant.setVillagerLevel(1); // Set level to prevent default trade generation
        merchant.setVillagerExperience(0); // Set experience to prevent leveling up
        merchant.setVillagerType(Villager.Type.PLAINS);

        try {
            List<MerchantRecipe> trades = createPremiumDynamicTrades().join();
            merchant.setRecipes(trades);
            plugin.getLogger().info("Spawned Premium Merchant with " + trades.size() + " trades at " + location.toString());
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create trades for Premium Merchant: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Checks if a given entity is any of our custom Dinero merchants.
     * @param entity The entity to check.
     * @return True if the entity is a Dinero Merchant, false otherwise.
     */
    public boolean isDineroMerchant(Entity entity) {
        if (!(entity instanceof Villager) || entity.getCustomName() == null) {
            return false;
        }
        String name = ChatColor.stripColor(entity.getCustomName());
        return name.equalsIgnoreCase("Low-Level Dinero Merchant") ||
               name.equalsIgnoreCase("Mid-Level Dinero Merchant") ||
               name.equalsIgnoreCase("High-Level Dinero Merchant") ||
               name.equalsIgnoreCase("Premium Dinero Merchant");
    }
    
    /**
     * Checks if entity is a High-Level Dinero Merchant
     */
    public boolean isHighLevelMerchant(Entity entity) {
        if (!(entity instanceof Villager) || entity.getCustomName() == null) {
            return false;
        }
        String name = ChatColor.stripColor(entity.getCustomName());
        return name.equalsIgnoreCase("High-Level Dinero Merchant");
    }
    
    /**
     * Checks if entity is a Premium Dinero Merchant
     */
    public boolean isPremiumMerchant(Entity entity) {
        if (!(entity instanceof Villager) || entity.getCustomName() == null) {
            return false;
        }
        String name = ChatColor.stripColor(entity.getCustomName());
        return name.equalsIgnoreCase("Premium Dinero Merchant");
    }
    
    /**
     * Checks if entity is a command-based merchant (High-Level or Premium)
     */
    public boolean isCommandBasedMerchant(Entity entity) {
        return isHighLevelMerchant(entity) || isPremiumMerchant(entity);
    }
    
    /**
     * Get merchant type from entity
     */
    public String getMerchantType(Entity entity) {
        if (!(entity instanceof Villager) || entity.getCustomName() == null) {
            return null;
        }
        String name = ChatColor.stripColor(entity.getCustomName());
        if (name.equalsIgnoreCase("Low-Level Dinero Merchant")) return "low";
        if (name.equalsIgnoreCase("Mid-Level Dinero Merchant")) return "mid";
        if (name.equalsIgnoreCase("High-Level Dinero Merchant")) return "high";
        if (name.equalsIgnoreCase("Premium Dinero Merchant")) return "premium";
        return null;
    }

    private List<MerchantRecipe> createLowLevelTrades() {
        List<MerchantRecipe> trades = new ArrayList<>();

        // --- Player Buys from Merchant ---
        // Stone Pickaxe (5 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.STONE_PICKAXE),
                0, // uses
                Integer.MAX_VALUE, // maxUses (effectively infinite)
                true, // experienceReward
                0, // villagerExperience
                0.05F // priceMultiplier
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(5));

        // Stone Axe (5 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.STONE_AXE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(5));

        // Stone Shovel (3 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.STONE_SHOVEL),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(3));

        // Leather Helmet (10 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.LEATHER_HELMET),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(10));

        // Leather Chestplate (15 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.LEATHER_CHESTPLATE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(15));

        // Leather Leggings (12 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.LEATHER_LEGGINGS),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(12));

        // Leather Boots (8 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.LEATHER_BOOTS),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(8));

        // Bread (3 Dinero per item) - for 1 bread
        trades.add(new MerchantRecipe(
                new ItemStack(Material.BREAD, 1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(3));

        // Cooked Chicken (5 Dinero per item) - for 1 cooked chicken
        trades.add(new MerchantRecipe(
                new ItemStack(Material.COOKED_CHICKEN, 1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(5));

        // Oak Planks (1 Dinero per 8 blocks)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.OAK_PLANKS, 8),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(1));

        // Cobblestone (1 Dinero per 16 blocks)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.COBBLESTONE, 16),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(1));

        // Torch (1 Dinero per 4 items)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.TORCH, 4),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(1));

        // Oak Sapling (1 Dinero)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.OAK_SAPLING, 1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(1));

        // --- Player Sells to Merchant ---
        // Rotten Flesh (1 Dinero per 8 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.ROTTEN_FLESH, 8));

        // Bones (1 Dinero per 4 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.BONE, 4));

        // String (1 Dinero per 4 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.STRING, 4));

        // Wheat (1 Dinero per 16 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.WHEAT, 16));

        // Carrots (1 Dinero per 8 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.CARROT, 8));

        // Potatoes (1 Dinero per 8 items)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.POTATO, 8));

        // Raw Iron (3 Dinero per item) - for 1 raw iron
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(3),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.RAW_IRON, 1));

        // Raw Copper (2 Dinero per item) - for 1 raw copper
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(2),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.RAW_COPPER, 1));

        // Coal (1 Dinero per item) - for 1 coal
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.COAL, 1));

        // Dirt (1 Dinero per 32 blocks)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.DIRT, 32));

        // Gravel (1 Dinero per 16 blocks)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.GRAVEL, 16));

        // Sand (1 Dinero per 16 blocks)
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(1),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.SAND, 16));

        return trades;
    }
    
    /**
     * Create trades with dynamic pricing from our economic system
     */
    private CompletableFuture<List<MerchantRecipe>> createLowLevelDynamicTrades() {
        return CompletableFuture.supplyAsync(() -> {
            List<MerchantRecipe> trades = new ArrayList<>();
            
            try {
                // SELLS - Tools & Utility
                trades.add(createDynamicSellTrade("stone_pickaxe", Material.STONE_PICKAXE, 1));
                trades.add(createDynamicSellTrade("stone_axe", Material.STONE_AXE, 1));
                trades.add(createDynamicSellTrade("stone_shovel", Material.STONE_SHOVEL, 1));
                trades.add(createDynamicSellTrade("fishing_rod", Material.FISHING_ROD, 1));
                trades.add(createDynamicSellTrade("bucket", Material.BUCKET, 1));
                trades.add(createDynamicSellTrade("flint_and_steel", Material.FLINT_AND_STEEL, 1));

                // SELLS - Armor
                trades.add(createDynamicSellTrade("leather_helmet", Material.LEATHER_HELMET, 1));
                trades.add(createDynamicSellTrade("leather_chestplate", Material.LEATHER_CHESTPLATE, 1));
                trades.add(createDynamicSellTrade("leather_leggings", Material.LEATHER_LEGGINGS, 1));
                trades.add(createDynamicSellTrade("leather_boots", Material.LEATHER_BOOTS, 1));
                
                // SELLS - Food & Building
                trades.add(createDynamicSellTrade("bread", Material.BREAD, 1));
                trades.add(createDynamicSellTrade("cooked_chicken", Material.COOKED_CHICKEN, 1));
                trades.add(createDynamicSellTrade("oak_planks_8x", Material.OAK_PLANKS, 8));
                trades.add(createDynamicSellTrade("cobblestone_16x", Material.COBBLESTONE, 16));
                trades.add(createDynamicSellTrade("torches_4x", Material.TORCH, 4));
                trades.add(createDynamicSellTrade("oak_sapling", Material.OAK_SAPLING, 1));
                
                // BUYS - Common Materials
                trades.add(createDynamicBuyTrade("rotten_flesh_8x", Material.ROTTEN_FLESH, 8));
                trades.add(createDynamicBuyTrade("bones_4x", Material.BONE, 4));
                trades.add(createDynamicBuyTrade("string_4x", Material.STRING, 4));
                trades.add(createDynamicBuyTrade("wheat_16x", Material.WHEAT, 16));
                trades.add(createDynamicBuyTrade("carrots_8x", Material.CARROT, 8));
                trades.add(createDynamicBuyTrade("potatoes_8x", Material.POTATO, 8));
                trades.add(createDynamicBuyTrade("sugar_cane_16x", Material.SUGAR_CANE, 16));
                trades.add(createDynamicBuyTrade("kelp_16x", Material.KELP, 16));
                trades.add(createDynamicBuyTrade("pumpkin_4x", Material.PUMPKIN, 4));
                trades.add(createDynamicBuyTrade("melon_slice_16x", Material.MELON_SLICE, 16));
                trades.add(createDynamicBuyTrade("raw_iron", Material.RAW_IRON, 1));
                trades.add(createDynamicBuyTrade("raw_copper", Material.RAW_COPPER, 1));
                trades.add(createDynamicBuyTrade("coal", Material.COAL, 1));
                trades.add(createDynamicBuyTrade("dirt_32x", Material.DIRT, 32));
                trades.add(createDynamicBuyTrade("gravel_16x", Material.GRAVEL, 16));
                trades.add(createDynamicBuyTrade("sand_16x", Material.SAND, 16));
                
            } catch (Exception e) {
                plugin.getLogger().severe("Error creating dynamic trades for Low-Level Merchant: " + e.getMessage());
                return createLowLevelTrades();
            }
            return trades;
        });
    }

    private CompletableFuture<List<MerchantRecipe>> createMidLevelDynamicTrades() {
        return CompletableFuture.supplyAsync(() -> {
            List<MerchantRecipe> trades = new ArrayList<>();
            try {
                // SELLS - Tools & Weapons
                trades.add(createDynamicSellTrade("iron_pickaxe", Material.IRON_PICKAXE, 1));
                trades.add(createDynamicSellTrade("iron_axe", Material.IRON_AXE, 1));
                trades.add(createDynamicSellTrade("iron_sword", Material.IRON_SWORD, 1));
                trades.add(createDynamicSellTrade("shield", Material.SHIELD, 1));
                trades.add(createDynamicSellTrade("bow", Material.BOW, 1));
                trades.add(createDynamicSellTrade("arrows_16x", Material.ARROW, 16));
                trades.add(createDynamicSellTrade("saddle", Material.SADDLE, 1));

                // SELLS - Armor
                trades.add(createDynamicSellTrade("chainmail_helmet", Material.CHAINMAIL_HELMET, 1));
                trades.add(createDynamicSellTrade("chainmail_chestplate", Material.CHAINMAIL_CHESTPLATE, 1));
                trades.add(createDynamicSellTrade("chainmail_leggings", Material.CHAINMAIL_LEGGINGS, 1));
                trades.add(createDynamicSellTrade("chainmail_boots", Material.CHAINMAIL_BOOTS, 1));

                // BUYS - Mid-tier Materials
                trades.add(createDynamicBuyTrade("lapis_lazuli_4x", Material.LAPIS_LAZULI, 4));
                trades.add(createDynamicBuyTrade("redstone_8x", Material.REDSTONE, 8));
                trades.add(createDynamicBuyTrade("nether_quartz_4x", Material.QUARTZ, 4));
                trades.add(createDynamicBuyTrade("gold_ingot", Material.GOLD_INGOT, 1));
            } catch (Exception e) {
                plugin.getLogger().severe("Error creating dynamic trades for Mid-Level Merchant: " + e.getMessage());
            }
            return trades;
        });
    }

    private CompletableFuture<List<MerchantRecipe>> createHighLevelDynamicTrades() {
        return CompletableFuture.supplyAsync(() -> {
            List<MerchantRecipe> trades = new ArrayList<>();
            try {
                // SELLS - High-Tier Gear & Items
                trades.add(createDynamicSellTrade("diamond_pickaxe", Material.DIAMOND_PICKAXE, 1));
                trades.add(createDynamicSellTrade("diamond_sword", Material.DIAMOND_SWORD, 1));
                trades.add(createDynamicSellTrade("diamond_chestplate", Material.DIAMOND_CHESTPLATE, 1));
                trades.add(createDynamicSellTrade("diamond_leggings", Material.DIAMOND_LEGGINGS, 1));
                trades.add(createDynamicSellTrade("ender_pearl_4x", Material.ENDER_PEARL, 4));
                trades.add(createDynamicSellTrade("golden_apple", Material.GOLDEN_APPLE, 1));
                trades.add(createDynamicSellTrade("name_tag", Material.NAME_TAG, 1));

                // BUYS - Rare Materials
                trades.add(createDynamicBuyTrade("diamond", Material.DIAMOND, 1));
                trades.add(createDynamicBuyTrade("emerald", Material.EMERALD, 1));
                trades.add(createDynamicBuyTrade("ghast_tear", Material.GHAST_TEAR, 1));
                trades.add(createDynamicBuyTrade("blaze_rod", Material.BLAZE_ROD, 1));
            } catch (Exception e) {
                plugin.getLogger().severe("Error creating dynamic trades for High-Level Merchant: " + e.getMessage());
                plugin.getLogger().info("Falling back to static trades for High-Level Merchant");
                return createHighLevelTrades(); // Fallback to static trades
            }
            return trades;
        });
    }

    private List<MerchantRecipe> createHighLevelTrades() {
        List<MerchantRecipe> trades = new ArrayList<>();

        // SELLS - High-Tier Gear & Items (static fallback)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_PICKAXE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(50));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_SWORD),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(45));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_CHESTPLATE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(80));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_LEGGINGS),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(70));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.ENDER_PEARL, 4),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(25));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.GOLDEN_APPLE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(30));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.NAME_TAG),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(15));

        // BUYS - Rare Materials
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(40),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.DIAMOND));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(25),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.EMERALD));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(20),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.GHAST_TEAR));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(15),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.BLAZE_ROD));

        return trades;
    }

    private CompletableFuture<List<MerchantRecipe>> createPremiumDynamicTrades() {
        return CompletableFuture.supplyAsync(() -> {
            List<MerchantRecipe> trades = new ArrayList<>();
            try {
                // SELLS - Premium Gear & Items (same as High-Level but working)
                trades.add(createDynamicSellTrade("diamond_pickaxe", Material.DIAMOND_PICKAXE, 1));
                trades.add(createDynamicSellTrade("diamond_sword", Material.DIAMOND_SWORD, 1));
                trades.add(createDynamicSellTrade("diamond_chestplate", Material.DIAMOND_CHESTPLATE, 1));
                trades.add(createDynamicSellTrade("diamond_leggings", Material.DIAMOND_LEGGINGS, 1));
                trades.add(createDynamicSellTrade("ender_pearl_4x", Material.ENDER_PEARL, 4));
                trades.add(createDynamicSellTrade("golden_apple", Material.GOLDEN_APPLE, 1));
                trades.add(createDynamicSellTrade("name_tag", Material.NAME_TAG, 1));

                // BUYS - Rare Materials
                trades.add(createDynamicBuyTrade("diamond", Material.DIAMOND, 1));
                trades.add(createDynamicBuyTrade("emerald", Material.EMERALD, 1));
                trades.add(createDynamicBuyTrade("ghast_tear", Material.GHAST_TEAR, 1));
                trades.add(createDynamicBuyTrade("blaze_rod", Material.BLAZE_ROD, 1));
                trades.add(createDynamicBuyTrade("ender_pearl", Material.ENDER_PEARL, 1));
            } catch (Exception e) {
                plugin.getLogger().severe("Error creating dynamic trades for Premium Merchant: " + e.getMessage());
                plugin.getLogger().info("Falling back to static trades for Premium Merchant");
                return createPremiumTrades(); // Fallback to static trades
            }
            return trades; // Return the trades list
        });
    }

    private List<MerchantRecipe> createPremiumTrades() {
        List<MerchantRecipe> trades = new ArrayList<>();

        // SELLS - Premium Gear & Items (static fallback)
        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_PICKAXE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(50));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_SWORD),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(45));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_CHESTPLATE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(80));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.DIAMOND_LEGGINGS),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(70));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.ENDER_PEARL, 4),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(25));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.GOLDEN_APPLE),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(30));

        trades.add(new MerchantRecipe(
                new ItemStack(Material.NAME_TAG),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(UniteAndDie.createDineroItem(15));

        // BUYS - Rare Materials
        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(40),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.DIAMOND));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(25),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.EMERALD));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(20),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.GHAST_TEAR));

        trades.add(new MerchantRecipe(
                UniteAndDie.createDineroItem(15),
                0, Integer.MAX_VALUE, true, 0, 0.05F
        ));
        trades.get(trades.size() - 1).addIngredient(new ItemStack(Material.BLAZE_ROD));

        return trades;
    }

    /**
     * Create a trade where merchant SELLS item to player (player pays Dinero)
     */
    private MerchantRecipe createDynamicSellTrade(String itemName, Material material, int quantity) {
        plugin.getLogger().info("DEBUG: Creating sell trade for item: " + itemName + " (Material: " + material + ")");
        
        try {
            // Get current price from market system
            double currentPrice = marketManager.getCurrentPrice(itemName).join(); // Blocking call for trade creation
            plugin.getLogger().info("DEBUG: Got price for " + itemName + ": " + currentPrice);
            
            int dineroPrice = Math.min(99, (int) Math.ceil(currentPrice)); // Round up to whole Dinero, cap at 99
            plugin.getLogger().info("DEBUG: Dinero price for " + itemName + ": " + dineroPrice + (currentPrice > 99 ? " (capped from " + currentPrice + ")" : ""));
            
            // Create the trade
            MerchantRecipe recipe = new MerchantRecipe(
                new ItemStack(material, quantity),
                0, Integer.MAX_VALUE, true, 0, 0.05F
            );
            recipe.addIngredient(UniteAndDie.createDineroItem(dineroPrice));
            
            plugin.getLogger().info("DEBUG: Successfully created sell trade for " + itemName);
            return recipe;
            
        } catch (Exception e) {
            plugin.getLogger().severe("ERROR: Failed to create sell trade for " + itemName + ": " + e.getMessage());
            e.printStackTrace();
            
            // Fallback: Create a simple trade with a reasonable default price
            plugin.getLogger().info("DEBUG: Using fallback pricing for " + itemName);
            int fallbackPrice = getFallbackPrice(itemName, material);
            
            MerchantRecipe recipe = new MerchantRecipe(
                new ItemStack(material, quantity),
                0, Integer.MAX_VALUE, true, 0, 0.05F
            );
            recipe.addIngredient(UniteAndDie.createDineroItem(fallbackPrice));
            
            return recipe;
        }
    }
    
    /**
     * Create a trade where merchant BUYS item from player (merchant pays Dinero)
     */
    private MerchantRecipe createDynamicBuyTrade(String itemName, Material material, int quantity) {
        plugin.getLogger().info("DEBUG: Creating buy trade for item: " + itemName + " (Material: " + material + ")");
        
        try {
            // Get current price from market system
            double currentPrice = marketManager.getCurrentPrice(itemName).join(); // Blocking call for trade creation
            plugin.getLogger().info("DEBUG: Got price for " + itemName + ": " + currentPrice);
            
            int dineroPayment = (int) Math.floor(currentPrice); // Round down for what merchant pays
            
            // Ensure minimum payment of 1 Dinero and maximum of 99
            dineroPayment = Math.max(1, Math.min(99, dineroPayment));
            
            plugin.getLogger().info("DEBUG: Dinero payment for " + itemName + ": " + dineroPayment + (currentPrice > 99 ? " (capped from " + currentPrice + ")" : ""));
            
            // Create the trade
            MerchantRecipe recipe = new MerchantRecipe(
                UniteAndDie.createDineroItem(dineroPayment),
                0, Integer.MAX_VALUE, true, 0, 0.05F
            );
            recipe.addIngredient(new ItemStack(material, quantity));
            
            plugin.getLogger().info("DEBUG: Successfully created buy trade for " + itemName);
            return recipe;
            
        } catch (Exception e) {
            plugin.getLogger().severe("ERROR: Failed to create buy trade for " + itemName + ": " + e.getMessage());
            e.printStackTrace();
            
            // Fallback: Create a simple trade with a reasonable default price
            plugin.getLogger().info("DEBUG: Using fallback pricing for " + itemName);
            int fallbackPrice = Math.max(1, getFallbackPrice(itemName, material) / 2); // Buy at half price
            
            MerchantRecipe recipe = new MerchantRecipe(
                UniteAndDie.createDineroItem(fallbackPrice),
                0, Integer.MAX_VALUE, true, 0, 0.05F
            );
            recipe.addIngredient(new ItemStack(material, quantity));
            
            return recipe;
        }
    }
    
    /**
     * Fallback pricing for items when dynamic pricing fails
     */
    private int getFallbackPrice(String itemName, Material material) {
        // Simple fallback logic based on material type (all capped at 99)
        if (itemName.contains("diamond")) return 99;  // was 200
        if (itemName.contains("iron")) return 30;
        if (itemName.contains("chainmail")) return 50;
        if (itemName.contains("golden_apple")) return 99;  // was 150
        if (itemName.contains("ender_pearl")) return 20;
        if (itemName.contains("name_tag")) return 99;  // was 120
        if (itemName.contains("saddle")) return 99;  // was 100
        if (itemName.contains("bow") || itemName.contains("arrow")) return 20;
        if (itemName.contains("shield")) return 20;
        if (itemName.contains("emerald")) return 50;
        if (itemName.contains("ghast_tear")) return 99;  // was 100
        if (itemName.contains("blaze_rod")) return 80;
        if (itemName.contains("redstone")) return 5;
        if (itemName.contains("lapis")) return 5;
        if (itemName.contains("quartz")) return 8;
        if (itemName.contains("gold_ingot")) return 10;
        if (itemName.contains("leather")) return 10;
        if (itemName.contains("stone")) return 5;
        if (itemName.contains("fishing_rod")) return 15;
        if (itemName.contains("bucket")) return 20;
        if (itemName.contains("flint_and_steel")) return 10;
        
        // Default fallback
        return 5;
    }
}
