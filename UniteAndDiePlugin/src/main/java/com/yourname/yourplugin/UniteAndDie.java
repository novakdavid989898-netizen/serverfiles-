package com.yourname.yourplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class UniteAndDie extends JavaPlugin {

    private String databaseUrl; // Changed from Connection to String
    private DineroManager dineroManager;
    private MarketEconomyManager marketManager;
    private MerchantManager merchantManager;
    private JobManager jobManager;
    private BankerManager bankerManager;
    private PlayerIDManager playerIDManager;
    
    // New Inter-City Trading System managers
    private CityManager cityManager;
    private TradeCommissionerManager tradeCommissionerManager;
    private TradeOrderManager tradeOrderManager;
    // CityGUI removed - now using command-based system
    
    // List of tips for the broadcast cycle
    private List<String> englishTips;
    private List<String> czechTips;
    private int tipIndex = 0;
    
    // Set to track players currently in a trading GUI to prevent exploits
    public final Set<UUID> tradingPlayers = new HashSet<>();

    @Override
    public void onEnable() {
        getLogger().info("UniteAndDie plugin has been enabled!");

        // Initialize tips
        initializeTips();

        // Initialize database
        initializeDatabase();

        // Initialize managers in correct order
        this.dineroManager = new DineroManager(this, this);
        this.marketManager = new MarketEconomyManager(this);
        this.merchantManager = new MerchantManager(this, this.marketManager);
        this.jobManager = new JobManager(this, this.dineroManager);
        this.bankerManager = new BankerManager(this);
        this.playerIDManager = new PlayerIDManager(this);
        
        // Initialize Inter-City Trading System managers
        this.cityManager = new CityManager(this);
        this.tradeCommissionerManager = new TradeCommissionerManager(this);
        this.tradeOrderManager = new TradeOrderManager(this, this.dineroManager, this.cityManager);
        // CityGUI removed - now using command-based system

        // Register Dinero command
        this.getCommand("dinero").setExecutor(new DineroCommandExecutor(this, this.dineroManager));

        // Register Bank command and Banker spawner
        this.getCommand("bank").setExecutor(new BankCommandExecutor(this.dineroManager, this.bankerManager));
        this.getCommand("spawnbanker").setExecutor(new SpawnBankerCommandExecutor(this.bankerManager));

        // Register MobDropListener
        getServer().getPluginManager().registerEvents(new MobDropListener(this), this);
        
        // Register DineroTrackingListener for physical Dinero auto-tracking
        getServer().getPluginManager().registerEvents(new DineroTrackingListener(this, this.dineroManager), this);

        // Register Merchant commands
        this.getCommand("spawnmerchant").setExecutor(new MerchantCommandExecutor(this, this.merchantManager));
        this.getCommand("removemerchants").setExecutor(new RemoveMerchantsCommandExecutor(this.merchantManager));
        
        // Register Market command
        this.getCommand("market").setExecutor(new MarketCommandExecutor(this, this.marketManager));

        // Register Job commands and listeners
        this.getCommand("job").setExecutor(new JobCommandExecutor(this, this.jobManager));
        this.getCommand("spawnjob").setExecutor(new SpawnJobCommandExecutor(this, this.jobManager));
        this.getCommand("jobreset").setExecutor(new JobResetCommandExecutor(this, this.jobManager));
        
        // Register Player ID command
        this.getCommand("playerid").setExecutor(new PlayerIDCommandExecutor(this, this.playerIDManager));
        
        // Register Inter-City Trading System commands
        this.getCommand("city").setExecutor(new CityCommandExecutor(this, this.cityManager, this.tradeCommissionerManager, this.dineroManager));
        this.getCommand("trade").setExecutor(new TradeCommandExecutor(this, this.tradeOrderManager, this.cityManager));
        this.getCommand("spawntrader").setExecutor(new SpawnTraderCommandExecutor(this, this.cityManager, this.tradeCommissionerManager));
        this.getCommand("citytrade").setExecutor(new CityTradeCommandExecutor(this, this.cityManager, this.tradeOrderManager, this.dineroManager, this.tradeCommissionerManager));
        
        // Register command-based merchant trading commands
        MerchantTradeCommandExecutor merchantTradeExecutor = new MerchantTradeCommandExecutor(this, this.merchantManager, this.dineroManager, this.marketManager);
        this.getCommand("buy").setExecutor(merchantTradeExecutor);
        this.getCommand("sell").setExecutor(merchantTradeExecutor);
        this.getCommand("confirm").setExecutor(merchantTradeExecutor);
        this.getCommand("merchant").setExecutor(merchantTradeExecutor);
        
        // Schedule weekly price reset (every 7 days = 168 hours = 168 * 3600 * 20 ticks)
        long weeklyTicks = 168L * 3600L * 20L; // 7 days in ticks
        getServer().getScheduler().runTaskTimer(this, () -> {
            cityManager.resetWeeklyCounters().thenRun(() -> {
                getLogger().info("Weekly market counters reset for dynamic pricing");
            });
        }, weeklyTicks, weeklyTicks);
        
        getServer().getPluginManager().registerEvents(new JobInteractionListener(this, this.jobManager, this.merchantManager), this);
        
        // Register Inter-City Trading System listeners
        getServer().getPluginManager().registerEvents(new InterCityTradeListener(this, this.cityManager, this.tradeCommissionerManager, this.tradeOrderManager, null), this);
        // CityGUI listener removed - now using command-based system

        // Register JobPerkListener for specialist bonuses
        getServer().getPluginManager().registerEvents(new JobPerkListener(this.jobManager), this);

        // Register Merchant Interaction Listener to prevent exploits
        getServer().getPluginManager().registerEvents(new MerchantInteractionListener(this, this.marketManager), this);

        // Register Banker Interaction Listener
        getServer().getPluginManager().registerEvents(new BankerInteractionListener(this.dineroManager), this);

        // Disabled automatic merchant recreation to preserve existing working merchants
        // getServer().getScheduler().runTaskLater(this, (Runnable) this::recreateMerchantsFromDatabase, 20L);

        // Schedule a repeating task to broadcast helpful tips
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            // Get the current tip in both languages
            String englishTip = englishTips.get(tipIndex);
            String czechTip = czechTips.get(tipIndex);
            
            // Broadcast the tips
            Bukkit.broadcastMessage(ChatColor.GOLD + "[TIP] " + ChatColor.YELLOW + englishTip);
            Bukkit.broadcastMessage(ChatColor.GOLD + "[TIP] " + ChatColor.YELLOW + czechTip);
            
            // Move to the next tip, cycling back to the start if needed
            tipIndex = (tipIndex + 1) % englishTips.size();
            
        }, 2 * 60 * 20L, 2 * 60 * 20L); // Every 2 minutes
    }

    @Override
    public void onDisable() {
        getLogger().info("UniteAndDie plugin has been disabled!");
        // No longer need to close a persistent connection
    }

    private void initializeTips() {
        englishTips = Arrays.asList(
            "The fastest way to earn your first Dinero is by getting a job! Use /job list to see what's available.",
            "Before selling resources, check /market prices to see what's valuable. Prices change based on what players buy and sell!",
            "Don't be late with your job deliveries! Every on-time delivery increases your payment with a streak bonus.",
            "Mobs have a chance to drop Dinero. The tougher the mob, the bigger the potential reward.",
            "If the market price for an item is low, consider holding onto it. The price might go up later when demand increases.",
            "Use /dinero withdraw <amount> if you need physical currency, but remember, /dinero pay is safer for player-to-player trades.",
            "You can only quit a job once every 7 in-game days. Pick one that matches your playstyle.",
            "The Builder job is great if you enjoy mining and construction, as it often requires common materials like stone and wood.",
            "The Hunter job is perfect for fighters. Earn a steady income by delivering mob drops.",
            "A peaceful life can be profitable. The Farmer job rewards you for cultivating crops.",
            "Love the sea? The Fisherman job pays you for your daily catch.",
            "Explore the depths and get paid for it. The Miner job is perfect for those who love digging for ores.",
            "Unsure when your next delivery is due? Use /job status to see the deadline and your current streak.",
            "Use /market trends to see which items are rising or falling in price. Invest wisely!",
            "Coordinate with friends! One person can focus on farming while another mines, making job deliveries easier for everyone.",
            "Picked up Dinero? Use /dinero convert to deposit the physical nuggets into your secure virtual account!",
            "Need to pay a friend? Use /dinero pay <player> <amount>. It's instant and secure.",
            "Job deadlines are based on in-game time (two days). Don't wait until the last minute!",
            "The Low-Level Merchant sells essential starting tools and supplies. Find them to get equipped early on.",
            "Your Dinero balance is stored securely. Use /dinero balance to check it anytime.",
            "If you have an issue with your balance, an admin can use /dinero admin to assist.",
            "Remember, your actions matter! Buying and selling directly influences the server's economy.",
            "Save up your Dinero from jobs and mob drops for big purchases from merchants.",
            "The best way to find resources for jobs or for selling is to explore the world.",
            "The economy is here to make survival more interesting. Enjoy the challenge!"
        );

        czechTips = Arrays.asList(
            "Nejrychlejší způsob, jak vydělat své první Dinero, je získat práci! Použijte /job list a podívejte se, co je k dispozici.",
            "Než začnete prodávat suroviny, zkontrolujte /market prices, abyste zjistili, co je cenné. Ceny se mění podle toho, co hráči kupují a prodávají!",
            "Neopozďujte se s pracovními dodávkami! Každá včasná dodávka zvyšuje vaši platbu bonusem za sérii.",
            "Moby mají šanci, že z nich vypadne Dinero. Čím tužší mob, tím větší potenciální odměna.",
            "Pokud je tržní cena za předmět nízká, zvažte, že si ho ponecháte. Cena může později stoupnout, když se zvýší poptávka.",
            "Použijte /dinero withdraw <částka>, pokud potřebujete fyzickou měnu, ale pamatujte, že /dinero pay je bezpečnější pro obchody mezi hráči.",
            "Práci můžete opustit pouze jednou za 7 herních dní. Vyberte si takovou, která odpovídá vašemu hernímu stylu.",
            "Práce stavitele je skvělá, pokud vás baví těžit a stavět, protože často vyžaduje běžné materiály jako kámen a dřevo.",
            "Práce lovce je ideální pro bojovníky. Získejte stálý příjem dodáváním předmětů z mobů.",
            "Klidný život může být ziskový. Práce farmáře vás odmění za pěstování plodin.",
            "Milujete moře? Práce rybáře vás platí za váš denní úlovek.",
            "Prozkoumejte hlubiny a nechte si za to zaplatit. Práce horníka je ideální pro ty, kdo milují kopání rud.",
            "Nejste si jisti, kdy je vaše další dodávka splatná? Použijte /job status, abyste viděli termín a svou aktuální sérii.",
            "Použijte /market trends, abyste zjistili, které položky stoupají nebo klesají v ceně. Investujte moudře!",
            "Koordinujte se s přáteli! Jeden se může soustředit na farmaření, zatímco druhý těží, což usnadní pracovní dodávky pro všechny.",
            "Sebrali jste Dinero? Použijte /dinero convert k uložení fyzických nugetů na váš bezpečný virtuální účet!",
            "Potřebujete zaplatit příteli? Použijte /dinero pay <hráč> <částka>. Je to okamžité a bezpečné.",
            "Termíny pro práci jsou založeny na herním čase (dva dny). Nečekejte na poslední chvíli!",
            "Obchodník pro nováčky prodává základní nástroje a zásoby. Najděte ho, abyste se brzy vybavili.",
            "Váš zůstatek Dinero je bezpečně uložen. Kdykoliv ho můžete zkontrolovat pomocí /dinero balance.",
            "Pokud máte problém se svým zůstatkem, admin vám může pomoci pomocí /dinero admin.",
            "Pamatujte, že na vašich činech záleží! Nákup a prodej přímo ovlivňuje ekonomiku serveru.",
            "Šetřete si Dinero z práce a z mobů na velké nákupy od obchodníků.",
            "Nejlepší způsob, jak najít suroviny pro práci nebo na prodej, je prozkoumávat svět.",
            "Ekonomika je tu, aby udělala přežití zajímavějším. Užijte si výzvu!"
        );
    }
    
    private void initializeDatabase() {
        File dataFolder = getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.databaseUrl = "jdbc:sqlite:" + dataFolder.getAbsolutePath() + File.separator + "dinero.db";

        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            getLogger().severe("SQLite JDBC driver not found! The plugin will not work.");
            // Disable the plugin if the driver is missing
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        // Use a temporary, short-lived connection to set up tables
        try (Connection conn = getNewConnection(); Statement statement = conn.createStatement()) {
            getLogger().info("SQLite database connected for initialization.");
            
            // Create player_balances table (this now represents the bank balance)
            String sql1 = "CREATE TABLE IF NOT EXISTS player_balances (" +
                          "uuid TEXT PRIMARY KEY," +
                          "balance INTEGER DEFAULT 0," +
                          "player_id TEXT UNIQUE)";
            statement.execute(sql1);
            
            // Add player_id column if it doesn't exist (for existing databases)
            try {
                String addColumnSQL = "ALTER TABLE player_balances ADD COLUMN player_id TEXT UNIQUE";
                statement.execute(addColumnSQL);
                getLogger().info("Added player_id column to player_balances table.");
            } catch (SQLException e) {
                // Column already exists, this is fine
            }
            
            getLogger().info("player_balances table checked/created.");
            
            // Create market_data table for dynamic pricing
            String sql2 = "CREATE TABLE IF NOT EXISTS market_data (" +
                          "item_name TEXT PRIMARY KEY," +
                          "base_price REAL NOT NULL," +
                          "current_price REAL NOT NULL," +
                          "total_bought INTEGER DEFAULT 0," +
                          "total_sold INTEGER DEFAULT 0," +
                          "weekly_bought INTEGER DEFAULT 0," +
                          "weekly_sold INTEGER DEFAULT 0," +
                          "balance_factor INTEGER NOT NULL," +
                          "item_category TEXT NOT NULL," +
                          "last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
            statement.execute(sql2);
            getLogger().info("market_data table checked/created.");
            
            // Initialize base prices for all items
            initializeMarketData(conn); // Pass the connection
            
            // Perform database migration for any missing items
            performDatabaseMigration(conn);
            
            // Create job system tables
            initializeJobTables(statement);

            // Create merchant storage table
            initializeMerchantTable(statement);
            
            // Create Inter-City Trading System tables
            initializeCityTables(statement);
            
        } catch (SQLException e) {
            getLogger().severe("FATAL: Could not initialize SQLite database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }
    
    public Connection getNewConnection() throws SQLException {
        return DriverManager.getConnection(this.databaseUrl);
    }
    
    private void initializeMarketData(Connection connection) throws SQLException {
        // Initialize market data with base prices and balance factors from our economic analysis
        String[][] marketItems = {
            // {item_name, base_price, balance_factor, category}
            
            // --- LOW LEVEL MERCHANT ---
            // SELLS - Tools & Utility
            {"stone_pickaxe", "5.0", "150", "tool"},
            {"stone_axe", "5.0", "150", "tool"},
            {"stone_shovel", "3.0", "150", "tool"},
            {"fishing_rod", "15.0", "150", "tool"},
            {"bucket", "20.0", "150", "tool"},
            {"flint_and_steel", "10.0", "150", "tool"},
            
            // SELLS - Armor
            {"leather_helmet", "10.0", "150", "armor"},
            {"leather_chestplate", "15.0", "150", "armor"},
            {"leather_leggings", "12.0", "150", "armor"},
            {"leather_boots", "8.0", "150", "armor"},
            
            // SELLS - Food & Building
            {"bread", "3.0", "200", "food"},
            {"cooked_chicken", "5.0", "200", "food"},
            {"oak_planks_8x", "1.0", "100", "building"},
            {"cobblestone_16x", "1.0", "100", "building"},
            {"torches_4x", "1.0", "100", "building"},
            {"oak_sapling", "1.0", "100", "building"},
            
            // BUYS - Common Drops & Farmables
            {"rotten_flesh_8x", "1.0", "150", "junk"},
            {"bones_4x", "1.0", "125", "material"},
            {"string_4x", "1.0", "125", "material"},
            {"wheat_16x", "1.0", "100", "farm"},
            {"carrots_8x", "1.0", "100", "farm"},
            {"potatoes_8x", "1.0", "100", "farm"},
            {"sugar_cane_16x", "1.0", "100", "farm"},
            {"kelp_16x", "1.0", "100", "farm"},
            {"pumpkin_4x", "1.0", "100", "farm"},
            {"melon_slice_16x", "1.0", "100", "farm"},
            {"raw_iron", "3.0", "75", "ore"},
            {"raw_copper", "2.0", "75", "ore"},
            {"coal", "1.0", "75", "ore"},
            {"dirt_32x", "1.0", "150", "junk"},
            {"gravel_16x", "1.0", "125", "material"},
            {"sand_16x", "1.0", "125", "material"},

            // --- MID LEVEL MERCHANT ---
            // SELLS - Tools & Weapons
            {"iron_pickaxe", "35.0", "100", "tool"},
            {"iron_axe", "35.0", "100", "tool"},
            {"iron_sword", "25.0", "100", "weapon"},
            {"shield", "20.0", "100", "tool"},
            {"bow", "30.0", "100", "weapon"},
            {"arrows_16x", "10.0", "150", "weapon"},
            {"saddle", "100.0", "200", "tool"},

            // SELLS - Armor
            {"chainmail_helmet", "40.0", "120", "armor"},
            {"chainmail_chestplate", "70.0", "120", "armor"},
            {"chainmail_leggings", "60.0", "120", "armor"},
            {"chainmail_boots", "35.0", "120", "armor"},

            // BUYS - Mid-tier Materials
            {"lapis_lazuli_4x", "5.0", "80", "ore"},
            {"redstone_8x", "5.0", "80", "ore"},
            {"nether_quartz_4x", "8.0", "80", "ore"},
            {"gold_ingot", "10.0", "70", "ore"},

            // --- HIGH LEVEL MERCHANT ---
            // SELLS - High-Tier Gear & Items
            {"diamond_pickaxe", "250.0", "80", "tool"},
            {"diamond_sword", "200.0", "80", "weapon"},
            {"diamond_chestplate", "400.0", "70", "armor"},
            {"diamond_leggings", "350.0", "70", "armor"},
            {"ender_pearl_4x", "80.0", "100", "material"},
            {"golden_apple", "150.0", "150", "food"},
            {"name_tag", "120.0", "200", "tool"},

            // BUYS - Rare Materials
            {"diamond", "60.0", "50", "ore"},
            {"emerald", "50.0", "50", "ore"},
            {"ghast_tear", "100.0", "60", "material"},
            {"blaze_rod", "80.0", "60", "material"}
        };
        
        String insertSQL = "INSERT OR IGNORE INTO market_data (item_name, base_price, current_price, balance_factor, item_category) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(insertSQL)) {
            for (String[] item : marketItems) {
                pstmt.setString(1, item[0]); // item_name
                pstmt.setDouble(2, Double.parseDouble(item[1])); // base_price
                pstmt.setDouble(3, Double.parseDouble(item[1])); // current_price (starts at base)
                pstmt.setInt(4, Integer.parseInt(item[2])); // balance_factor
                pstmt.setString(5, item[3]); // item_category
                pstmt.executeUpdate();
            }
            getLogger().info("Market data initialized with " + marketItems.length + " items.");
        }
    }
    
    private void performDatabaseMigration(Connection connection) throws SQLException {
        getLogger().info("Performing database migration to ensure all merchant items exist...");
        
        // Check which items are missing from the database
        String checkSQL = "SELECT COUNT(*) FROM market_data WHERE item_name = ?";
        String insertSQL = "INSERT INTO market_data (item_name, base_price, current_price, balance_factor, item_category) VALUES (?, ?, ?, ?, ?)";
        
        String[][] allItems = {
            // All the items that should exist in our database
            {"stone_pickaxe", "5.0", "150", "tool"},
            {"stone_axe", "5.0", "150", "tool"},
            {"stone_shovel", "3.0", "150", "tool"},
            {"fishing_rod", "15.0", "150", "tool"},
            {"bucket", "20.0", "150", "tool"},
            {"flint_and_steel", "10.0", "150", "tool"},
            
            {"leather_helmet", "10.0", "150", "armor"},
            {"leather_chestplate", "15.0", "150", "armor"},
            {"leather_leggings", "12.0", "150", "armor"},
            {"leather_boots", "8.0", "150", "armor"},
            
            {"bread", "3.0", "200", "food"},
            {"cooked_chicken", "5.0", "200", "food"},
            {"oak_planks_8x", "1.0", "100", "building"},
            {"cobblestone_16x", "1.0", "100", "building"},
            {"torches_4x", "1.0", "100", "building"},
            {"oak_sapling", "1.0", "100", "building"},
            
            {"rotten_flesh_8x", "1.0", "150", "junk"},
            {"bones_4x", "1.0", "125", "material"},
            {"string_4x", "1.0", "125", "material"},
            {"wheat_16x", "1.0", "100", "farm"},
            {"carrots_8x", "1.0", "100", "farm"},
            {"potatoes_8x", "1.0", "100", "farm"},
            {"sugar_cane_16x", "1.0", "100", "farm"},
            {"kelp_16x", "1.0", "100", "farm"},
            {"pumpkin_4x", "1.0", "100", "farm"},
            {"melon_slice_16x", "1.0", "100", "farm"},
            {"raw_iron", "3.0", "75", "ore"},
            {"raw_copper", "2.0", "75", "ore"},
            {"coal", "1.0", "75", "ore"},
            {"dirt_32x", "1.0", "150", "junk"},
            {"gravel_16x", "1.0", "125", "material"},
            {"sand_16x", "1.0", "125", "material"},

            // Mid-level merchant items
            {"iron_pickaxe", "35.0", "100", "tool"},
            {"iron_axe", "35.0", "100", "tool"},
            {"iron_sword", "25.0", "100", "weapon"},
            {"shield", "20.0", "100", "tool"},
            {"bow", "30.0", "100", "weapon"},
            {"arrows_16x", "10.0", "150", "weapon"},
            {"saddle", "100.0", "200", "tool"},
            {"chainmail_helmet", "40.0", "120", "armor"},
            {"chainmail_chestplate", "70.0", "120", "armor"},
            {"chainmail_leggings", "60.0", "120", "armor"},
            {"chainmail_boots", "35.0", "120", "armor"},
            {"lapis_lazuli_4x", "5.0", "80", "ore"},
            {"redstone_8x", "5.0", "80", "ore"},
            {"nether_quartz_4x", "8.0", "80", "ore"},
            {"gold_ingot", "10.0", "70", "ore"},

            // High-level merchant items
            {"diamond_pickaxe", "250.0", "80", "tool"},
            {"diamond_sword", "200.0", "80", "weapon"},
            {"diamond_chestplate", "400.0", "70", "armor"},
            {"diamond_leggings", "350.0", "70", "armor"},
            {"ender_pearl_4x", "80.0", "100", "material"},
            {"golden_apple", "150.0", "150", "food"},
            {"name_tag", "120.0", "200", "tool"},
            {"diamond", "60.0", "50", "ore"},
            {"emerald", "50.0", "50", "ore"},
            {"ghast_tear", "100.0", "60", "material"},
            {"blaze_rod", "80.0", "60", "material"}
        };
        
        int addedCount = 0;
        
        try (PreparedStatement checkStmt = connection.prepareStatement(checkSQL);
             PreparedStatement insertStmt = connection.prepareStatement(insertSQL)) {
            
            for (String[] item : allItems) {
                // Check if item exists
                checkStmt.setString(1, item[0]);
                ResultSet rs = checkStmt.executeQuery();
                rs.next();
                int count = rs.getInt(1);
                
                if (count == 0) {
                    // Item doesn't exist, add it
                    insertStmt.setString(1, item[0]); // item_name
                    insertStmt.setDouble(2, Double.parseDouble(item[1])); // base_price
                    insertStmt.setDouble(3, Double.parseDouble(item[1])); // current_price
                    insertStmt.setInt(4, Integer.parseInt(item[2])); // balance_factor
                    insertStmt.setString(5, item[3]); // category
                    insertStmt.executeUpdate();
                    addedCount++;
                    getLogger().info("Added missing item to database: " + item[0]);
                }
            }
        }
        
        getLogger().info("Database migration complete. Added " + addedCount + " missing items.");
    }

    private void initializeMerchantTable(Statement statement) throws SQLException {
        // Merchant storage table - stores merchant data to recreate them after server restart
        String merchantTableSQL = "CREATE TABLE IF NOT EXISTS stored_merchants (" +
                                  "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                                  "merchant_type TEXT NOT NULL," +
                                  "world_name TEXT NOT NULL," +
                                  "x DOUBLE NOT NULL," +
                                  "y DOUBLE NOT NULL," +
                                  "z DOUBLE NOT NULL," +
                                  "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        statement.execute(merchantTableSQL);
        getLogger().info("stored_merchants table checked/created.");
    }
    
    private void initializeJobTables(Statement statement) throws SQLException {
        // Player jobs table - tracks current job, delivery times (real time), streaks, quit cooldown (game ticks)
        String playerJobsSQL = "CREATE TABLE IF NOT EXISTS player_jobs (" +
                              "player_uuid TEXT PRIMARY KEY," +
                              "job_type TEXT," +
                              "last_delivery_timestamp TIMESTAMP," +
                              "next_delivery_due_timestamp TIMESTAMP," +
                              "streak_count INTEGER DEFAULT 0," +
                              "total_deliveries INTEGER DEFAULT 0," +
                              "last_job_quit_tick LONG," +
                              "job_started_timestamp TIMESTAMP)";
        statement.execute(playerJobsSQL);
        
        // Migrate old tick-based columns to timestamp-based columns
        try {
            statement.execute("ALTER TABLE player_jobs ADD COLUMN last_delivery_timestamp TIMESTAMP");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        try {
            statement.execute("ALTER TABLE player_jobs ADD COLUMN next_delivery_due_timestamp TIMESTAMP");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        try {
            statement.execute("ALTER TABLE player_jobs ADD COLUMN job_started_timestamp TIMESTAMP");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        
        getLogger().info("player_jobs table checked/created and migrated.");
        
        // Job NPCs table - tracks spawned job master locations
        String jobNPCsSQL = "CREATE TABLE IF NOT EXISTS job_npcs (" +
                           "npc_uuid TEXT PRIMARY KEY," +
                           "job_type TEXT NOT NULL," +
                           "npc_name TEXT NOT NULL," +
                           "location_world TEXT NOT NULL," +
                           "location_x DOUBLE NOT NULL," +
                           "location_y DOUBLE NOT NULL," +
                           "location_z DOUBLE NOT NULL," +
                           "spawn_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        statement.execute(jobNPCsSQL);
        getLogger().info("job_npcs table checked/created.");
        
        // Job definitions table - stores job requirements and payments
        String jobDefsSQL = "CREATE TABLE IF NOT EXISTS job_definitions (" +
                           "job_type TEXT PRIMARY KEY," +
                           "display_name TEXT NOT NULL," +
                           "required_item TEXT NOT NULL," +
                           "required_amount INTEGER NOT NULL," +
                           "base_payment INTEGER NOT NULL," +
                           "description TEXT NOT NULL)";
        statement.execute(jobDefsSQL);
        
        // Initialize job definitions with our simulation results
        initializeJobDefinitions(statement.getConnection()); // Pass the connection
        
        getLogger().info("Job system tables initialized.");
    }
    
    private void initializeJobDefinitions(Connection connection) throws SQLException {
        String[][] jobDefinitions = {
            // {job_type, display_name, required_item, required_amount, base_payment, description}
            {"fisherman", "Fisherman", "RAW_COD", "10", "27", "Bring 10 raw fish every 2 days"},
            {"miner", "Miner", "COAL", "16", "29", "Bring 16 coal every 2 days"},
            {"farmer", "Farmer", "CARROT", "24", "24", "Bring 24 carrots every 2 days"},
            {"hunter", "Hunter", "ROTTEN_FLESH", "20", "24", "Bring 20 rotten flesh every 2 days"},
            {"builder", "Builder", "OAK_PLANKS", "32", "24", "Bring 32 oak planks every 2 days"},
        };
        
        String insertSQL = "INSERT OR IGNORE INTO job_definitions (job_type, display_name, required_item, required_amount, base_payment, description) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(insertSQL)) {
            for (String[] job : jobDefinitions) {
                pstmt.setString(1, job[0]); // job_type
                pstmt.setString(2, job[1]); // display_name
                pstmt.setString(3, job[2]); // required_item
                pstmt.setInt(4, Integer.parseInt(job[3])); // required_amount
                pstmt.setInt(5, Integer.parseInt(job[4])); // base_payment
                pstmt.setString(6, job[5]); // description
                pstmt.executeUpdate();
            }
            getLogger().info("Job definitions initialized with " + jobDefinitions.length + " job types.");
        }
    }

    public static ItemStack createDineroItem(int amount) {
        ItemStack dinero = new ItemStack(Material.GOLD_NUGGET, amount);
        ItemMeta meta = dinero.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "Dinero");
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "A basic unit of currency.");
            meta.setLore(lore);
            dinero.setItemMeta(meta);
        }
        return dinero;
    }

    public static boolean isDineroItem(ItemStack item) {
        if (item == null || !item.hasItemMeta() || item.getType() != Material.GOLD_NUGGET) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && ChatColor.stripColor(meta.getDisplayName()).equalsIgnoreCase("Dinero");
    }
    
    // --- Trading Exploit Prevention Methods ---
    
    public boolean isPlayerTrading(UUID playerUuid) {
        return tradingPlayers.contains(playerUuid);
    }
    
    public void setPlayerTrading(UUID playerUuid, boolean isTrading) {
        if (isTrading) {
            tradingPlayers.add(playerUuid);
        } else {
            tradingPlayers.remove(playerUuid);
        }
    }
    
    /**
     * Automatically fix problematic High-Level merchants on server startup.
     * Finds all existing High-Level merchants and replaces them with new ones at the same locations.
     */
    private void fixExistingHighLevelMerchants() {
        getLogger().info("🔍 Scanning for ALL merchants to fix...");

        int replacedCount = 0;
        
        for (org.bukkit.World world : getServer().getWorlds()) {
            for (org.bukkit.entity.Entity entity : world.getEntities()) {
                if (entity instanceof org.bukkit.entity.Villager) {
                    org.bukkit.entity.Villager villager = (org.bukkit.entity.Villager) entity;
                    
                    // Check if this is a High-Level Dinero Merchant
                    if (villager.getCustomName() != null) {
                        String name = org.bukkit.ChatColor.stripColor(villager.getCustomName());
                        if (name.equalsIgnoreCase("High-Level Dinero Merchant")) {
                            getLogger().info("🔍 Found High-Level merchant at " + villager.getLocation() + " - checking status...");
                            getLogger().info("High-Level merchant profession: " + villager.getProfession());

                            java.util.List<org.bukkit.inventory.MerchantRecipe> trades = villager.getRecipes();
                            getLogger().info("High-Level merchant has " + trades.size() + " trades");

                            // More aggressive detection - replace if ANY of these conditions are true:
                            boolean wrongProfession = villager.getProfession() != org.bukkit.entity.Villager.Profession.LIBRARIAN;
                            boolean tooFewTrades = trades.size() < 8; // Our High-Level should have more than 8 trades
                            boolean hasEmeraldTrades = false;

                            for (org.bukkit.inventory.MerchantRecipe recipe : trades) {
                                if (recipe.getResult().getType() == org.bukkit.Material.EMERALD ||
                                    recipe.getIngredients().stream().anyMatch(ingredient ->
                                        ingredient.getType() == org.bukkit.Material.EMERALD)) {
                                    hasEmeraldTrades = true;
                                    break;
                                }
                            }

                            if (wrongProfession || tooFewTrades || hasEmeraldTrades) {
                                getLogger().info("❌ High-Level merchant needs fixing! Wrong profession: " + wrongProfession + ", too few trades: " + tooFewTrades + ", has emerald trades: " + hasEmeraldTrades);

                                // Store location before removing
                                org.bukkit.Location location = villager.getLocation();

                                // Remove the old merchant
                                villager.remove();

                                // Spawn a new fixed merchant at the same location
                                merchantManager.spawnHighLevelMerchant(location);

                                replacedCount++;
                                getLogger().info("✅ Replaced High-Level merchant at " + location);
                            } else {
                                getLogger().info("✅ High-Level merchant is good - correct profession, enough trades, no emerald trades");
                            }
                        } else if (name.equalsIgnoreCase("Premium Dinero Merchant")) {
                            getLogger().info("🔍 Checking Premium merchant at " + villager.getLocation());
                            getLogger().info("Premium merchant profession: " + villager.getProfession());

                            // Check if Premium merchant has vanilla trades (emerald trades = problem)
                            java.util.List<org.bukkit.inventory.MerchantRecipe> currentTrades = villager.getRecipes();
                            getLogger().info("Premium merchant has " + currentTrades.size() + " trades");

                            boolean hasVanillaTrades = false;

                            for (org.bukkit.inventory.MerchantRecipe recipe : currentTrades) {
                                // Check if any trade involves emeralds (vanilla trade indicator)
                                if (recipe.getResult().getType() == org.bukkit.Material.EMERALD ||
                                    recipe.getIngredients().stream().anyMatch(ingredient ->
                                        ingredient.getType() == org.bukkit.Material.EMERALD)) {
                                    hasVanillaTrades = true;
                                    getLogger().info("Found emerald trade in Premium merchant!");
                                    break;
                                }
                            }

                            // More aggressive detection - replace if ANY of these conditions are true:
                            boolean wrongProfession = villager.getProfession() != org.bukkit.entity.Villager.Profession.LIBRARIAN;
                            boolean tooFewTrades = currentTrades.size() < 8; // Our Premium merchant should have more than 8 trades

                            if (hasVanillaTrades || tooFewTrades || wrongProfession) {
                                getLogger().info("❌ Premium merchant needs fixing! Wrong profession: " + wrongProfession + ", too few trades: " + tooFewTrades + ", has emerald trades: " + hasVanillaTrades);

                                // Store location before removing
                                org.bukkit.Location location = villager.getLocation();

                                // Remove the old merchant
                                villager.remove();

                                // Spawn a new fixed merchant at the same location
                                merchantManager.spawnPremiumMerchant(location);

                                replacedCount++;
                                getLogger().info("✅ Replaced Premium merchant at " + location);
                            } else {
                                getLogger().info("✅ Premium merchant is good - correct profession, enough trades, no emerald trades");
                            }
                        }
                    }
                }
            }
        }
        
        if (replacedCount > 0) {
            getLogger().info("Successfully replaced " + replacedCount + " problematic High-Level merchant(s)");
        } else {
            getLogger().info("No problematic High-Level merchants found - all good!");
        }
    }

    /**
     * New approach: Delete all existing merchants and recreate them from database
     */
    private void recreateMerchantsFromDatabase() {
        getLogger().info("🗑️ Starting database-driven merchant recreation...");

        try (Connection conn = getNewConnection()) {
            // First, delete all existing Dinero merchants from all worlds
            deleteAllExistingMerchants();

            // Then, recreate them from database
            recreateMerchantsFromDatabase(conn);

        } catch (SQLException e) {
            getLogger().severe("Error during database-driven merchant recreation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void deleteAllExistingMerchants() {
        getLogger().info("🗑️ Deleting all existing Dinero merchants...");

        int deletedCount = 0;
        for (org.bukkit.World world : getServer().getWorlds()) {
            for (org.bukkit.entity.Entity entity : world.getEntities()) {
                if (entity instanceof org.bukkit.entity.Villager) {
                    org.bukkit.entity.Villager villager = (org.bukkit.entity.Villager) entity;

                    if (villager.getCustomName() != null) {
                        String name = org.bukkit.ChatColor.stripColor(villager.getCustomName());
                        if (name.contains("Dinero Merchant")) {
                            villager.remove();
                            deletedCount++;
                        }
                    }
                }
            }
        }
        getLogger().info("🗑️ Deleted " + deletedCount + " existing Dinero merchants");
    }

    private void recreateMerchantsFromDatabase(Connection conn) throws SQLException {
        getLogger().info("🔄 Recreating merchants from database...");

        String sql = "SELECT merchant_type, world_name, x, y, z FROM stored_merchants ORDER BY created_at";
        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            int recreatedCount = 0;
            while (rs.next()) {
                String merchantType = rs.getString("merchant_type");
                String worldName = rs.getString("world_name");
                double x = rs.getDouble("x");
                double y = rs.getDouble("y");
                double z = rs.getDouble("z");

                org.bukkit.World world = getServer().getWorld(worldName);
                if (world != null) {
                    org.bukkit.Location location = new org.bukkit.Location(world, x, y, z);

                    // Spawn the merchant based on type
                    switch (merchantType.toLowerCase()) {
                        case "low":
                            merchantManager.spawnLowLevelMerchant(location);
                            break;
                        case "mid":
                            merchantManager.spawnMidLevelMerchant(location);
                            break;
                        case "high":
                            merchantManager.spawnHighLevelMerchant(location);
                            break;
                        case "premium":
                            merchantManager.spawnPremiumMerchant(location);
                            break;
                    }
                    recreatedCount++;
                }
            }
        getLogger().info("✅ Recreated " + recreatedCount + " merchants from database");
        } catch (SQLException e) {
            getLogger().severe("Error recreating merchants from database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Save a merchant to database for persistence
     */
    public void saveMerchantToDatabase(String merchantType, Location location) {
        try (Connection conn = getNewConnection()) {
            String sql = "INSERT INTO stored_merchants (merchant_type, world_name, x, y, z) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, merchantType);
                pstmt.setString(2, location.getWorld().getName());
                pstmt.setDouble(3, location.getX());
                pstmt.setDouble(4, location.getY());
                pstmt.setDouble(5, location.getZ());
                pstmt.executeUpdate();
                getLogger().info("💾 Saved " + merchantType + " merchant to database at " + location);
            }
        } catch (SQLException e) {
            getLogger().severe("Failed to save merchant to database: " + e.getMessage());
        }
    }
    
    /**
     * Get the MerchantManager instance
     */
    public MerchantManager getMerchantManager() {
        return this.merchantManager;
    }
    
    /**
     * Initialize Inter-City Trading System database tables
     */
    private void initializeCityTables(Statement statement) throws SQLException {
        // Cities table
        String citiesTable = "CREATE TABLE IF NOT EXISTS cities (" +
                           "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                           "name TEXT UNIQUE NOT NULL," +
                           "specialization TEXT NOT NULL," +
                           "warehouse_world TEXT," +
                           "warehouse_x DOUBLE," +
                           "warehouse_y DOUBLE," +
                           "warehouse_z DOUBLE," +
                           "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
        statement.execute(citiesTable);
        getLogger().info("cities table checked/created.");
        
        // City items table (exports and imports)
        String cityItemsTable = "CREATE TABLE IF NOT EXISTS city_items (" +
                              "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                              "city_name TEXT NOT NULL," +
                              "item_name TEXT NOT NULL," +
                              "item_type TEXT NOT NULL," + // 'export' or 'import'
                              "price DOUBLE NOT NULL," +
                              "base_price DOUBLE DEFAULT 0," +
                              "stock_quantity INTEGER DEFAULT 0," +
                              "weekly_sold INTEGER DEFAULT 0," +
                              "weekly_bought INTEGER DEFAULT 0," +
                              "last_price_update TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                              "FOREIGN KEY (city_name) REFERENCES cities(name))";
        statement.execute(cityItemsTable);
        getLogger().info("city_items table checked/created.");
        
        // Add missing columns for existing tables (migration)
        try {
            statement.execute("ALTER TABLE city_items ADD COLUMN base_price DOUBLE DEFAULT 0");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        try {
            statement.execute("ALTER TABLE city_items ADD COLUMN weekly_sold INTEGER DEFAULT 0");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        try {
            statement.execute("ALTER TABLE city_items ADD COLUMN weekly_bought INTEGER DEFAULT 0");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        try {
            statement.execute("ALTER TABLE city_items ADD COLUMN last_price_update TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
        } catch (SQLException e) {
            // Column already exists, ignore
        }
        
        // Trade orders table
        String tradeOrdersTable = "CREATE TABLE IF NOT EXISTS trade_orders (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                                "player_uuid TEXT NOT NULL," +
                                "from_city TEXT NOT NULL," +
                                "to_city TEXT NOT NULL," +
                                "item_name TEXT NOT NULL," +
                                "quantity INTEGER NOT NULL," +
                                "total_cost INTEGER NOT NULL," +
                                "delivery_type TEXT NOT NULL," +
                                "order_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                                "delivery_time TIMESTAMP," +
                                "status TEXT DEFAULT 'pending'," +
                                "collected BOOLEAN DEFAULT FALSE)";
        statement.execute(tradeOrdersTable);
        getLogger().info("trade_orders table checked/created.");
        
        // City citizens table
        String citizensTable = "CREATE TABLE IF NOT EXISTS city_citizens (" +
                             "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                             "player_uuid TEXT NOT NULL," +
                             "city_name TEXT NOT NULL," +
                             "joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                             "citizenship_fee INTEGER DEFAULT 100," +
                             "FOREIGN KEY (city_name) REFERENCES cities(name))";
        statement.execute(citizensTable);
        getLogger().info("city_citizens table checked/created.");
        
        // Trade commissioners table
        String commissionersTable = "CREATE TABLE IF NOT EXISTS trade_commissioners (" +
                                  "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                                  "npc_uuid TEXT UNIQUE NOT NULL," +
                                  "city_name TEXT NOT NULL," +
                                  "world_name TEXT NOT NULL," +
                                  "x DOUBLE NOT NULL," +
                                  "y DOUBLE NOT NULL," +
                                  "z DOUBLE NOT NULL," +
                                  "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                                  "FOREIGN KEY (city_name) REFERENCES cities(name))";
        statement.execute(commissionersTable);
        getLogger().info("trade_commissioners table checked/created.");
        
        getLogger().info("All Inter-City Trading System tables initialized successfully!");
    }
}
