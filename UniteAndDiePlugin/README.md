# UniteAndDie Spigot Plugin - Complete Documentation

## 1. Introduction

Welcome to the UniteAndDie project! This is a comprehensive, custom-built Spigot plugin for Minecraft that introduces a sophisticated, dynamic economy and job system designed to create an engaging and realistic survival experience. The entire system is built from the ground up and features several interconnected modules that respond to player actions.

The core philosophy of this plugin is to create a living economy where player activities—such as trading, fighting mobs, and completing jobs—have a direct and observable impact on the server's market prices and opportunities.

## 2. Core Features

### 2.1. Dinero Currency System
- **Unified Currency:** A custom currency named "Dinero."
- **Physical & Virtual Balance:** Dinero exists as both a physical item (a custom Gold Nugget) and a virtual balance stored in a database.
- **Automatic Synchronization:** The system automatically tracks physical Dinero. When a player picks up a Dinero item, it is instantly converted and added to their physical wallet balance. When they drop it, it's removed from their from their physical. This prevents duplication exploits and provides a seamless player experience.
- **Banking System:** Players can deposit/withdraw physical Dinero to/from their bank balance using `/bank` commands near Banker NPCs.

### 2.2. Dynamic Economy & Smart Merchants
- **Supply & Demand:** Merchant prices are not static. They change hourly based on server-wide buying (demand) and selling (supply) activity.
- **Realistic Pricing Formula:** Prices are calculated using a balanced economic formula (`New Price = Base Price × (1 + (Demand - Supply) / Balance Factor)`), which was tested and calibrated via Python simulations.
- **Category-Based Volatility:** Different types of items have different price stability. Essential items like food are stable, while valuable resources like ores are more volatile.
- **Market Commands:** Players can use `/market` to view current prices and trends.
- **Tiered Merchants:**
  - **Low-Level Merchant:** Basic items, GUI-based trading
  - **Mid-Level Merchant:** Intermediate items, GUI-based trading  
  - **High-Level/Premium Merchants:** Advanced items, **command-based trading** to bypass 99 Dinero villager trade limit

### 2.3. Job System
- **Five Unique Jobs:** Players can choose from five different jobs to earn a steady income: **Fisherman, Miner, Farmer, Hunter, and Builder.**
- **Task-Based Work:** Each job requires the player to deliver a specific quantity of items to a Job Master NPC every **two in-game days**.
- **Balanced Payments:** Job payments were calculated based on economic simulations to provide a fair wage without causing inflation.
- **Streak Bonuses:** Players receive a +10% payment bonus for each consecutive, on-time delivery.
- **Job Cooldowns:** Players can only quit their job once every **seven in-game days**, encouraging commitment.
- **Job Specializations:** Players with 5+ delivery streaks gain passive bonuses (extra fish for Fisherman, extra coal for Miner, etc.)

### 2.4. Inter-City Trading System
- **City Specializations:** Cities can be Agricultural, Mining, Fishing, or Trading focused
- **Import/Export System:** Cities buy specific items (imports) and sell others (exports)
- **Stock Management:** Cities have finite inventory that affects availability
- **Dynamic Pricing:** Prices fluctuate based on weekly purchase/sale volumes
- **Delivery System:** Three tiers - Instant (+50% cost), Standard (normal), Bulk (-20% cost)
- **Citizenship Benefits:** Citizens get 10% discounts on purchases, 10% bonuses on sales
- **Command-Based Trading:** Complete replacement of GUI system with `/citytrade` commands
- **Trade Commissioners:** NPCs that facilitate inter-city trading

### 2.5. Player ID System
- **9-Character IDs:** Each player gets a unique alphanumeric ID for web dashboard access
- **React Dashboard:** Full-stack web application with Node.js backend and React frontend
- **Real-time Data:** View player stats, market data, and job information via web interface

### 2.6. Percentage-Based Mob Drops
- Killing mobs has a specific, percentage-based chance to drop physical Dinero.
- Drop rates and amounts are balanced by mob type (e.g., common mobs have a low chance, while boss mobs have guaranteed, high-value drops).

### 2.7. Complete Command Suite
- The plugin includes a full set of commands for players and admins to interact with all systems.

---

## 3. Technical Architecture

### 3.1. Core Technologies
- **Language:** Java 8+
- **Platform:** Spigot API (developed for 1.20+)
- **Build Tool:** Maven (using the `mvnd` wrapper for speed)
- **Database:** SQLite (`dinero.db`) for all data persistence. This makes the plugin self-contained and easy to set up.
- **Web Stack:** Node.js/Express.js backend, React/Vite/TypeScript/Tailwind CSS frontend

### 3.2. Database Schema
The `dinero.db` file contains the following tables:
- `player_balances`: Stores players' virtual Dinero balances.
- `market_data`: Tracks supply, demand, and dynamic prices for all traded items.
- `job_definitions`: Stores the static data for each job (requirements, payment, etc.).
- `player_jobs`: Tracks each player's current job, cooldowns, and delivery streaks.
- `job_npcs`: Stores the location and data for spawned Job Master NPCs.
- `banker_npcs`: Stores Banker NPC locations and data.
- `stored_merchants`: Database-driven merchant persistence system.
- `player_ids`: 9-character alphanumeric IDs for web dashboard access.
- `cities`: City data including name, specialization, warehouse location.
- `city_items`: Import/export items for each city with stock and pricing data.
- `city_citizens`: Player citizenship records.
- `trade_commissioners`: Trade Commissioner NPC locations and associated cities.
- `trade_orders`: Inter-city trade orders with delivery tracking.

### 3.3. Project Structure & Core Classes
- `UniteAndDie.java`: The main plugin class. Handles initialization, database setup, and registration of all managers, listeners, and commands.
- `DineroManager.java`: Manages all interactions with the `player_balances` table and physical Dinero handling.
- `MarketEconomyManager.java`: Handles the dynamic pricing logic, market data updates, and the `/market` command display.
- `JobManager.java`: Contains all logic for the job system, including taking/quitting jobs, handling deliveries, and calculating payments.
- `MerchantManager.java`: Manages all merchant types including database-driven trade creation.
- `BankerManager.java`: Handles Banker NPC spawning and proximity detection.
- `PlayerIDManager.java`: Manages 9-character player ID generation and lookups.
- `CityManager.java`: Core city system management including stock, pricing, and citizenship.
- `TradeCommissionerManager.java`: Trade Commissioner NPC management.
- `TradeOrderManager.java`: Inter-city trade order processing and tracking.
- `CityTradeCommandExecutor.java`: **NEW** Command-based inter-city trading system.

### 3.4. Important Design Patterns
- **Asynchronous Database Operations:** All database calls are wrapped in `CompletableFuture.supplyAsync()` or `runAsync()` to prevent server lag.
- **Synchronous World Modifications:** All actions that modify the game world (like spawning entities) are executed on the main server thread via `Bukkit.getScheduler().runTask()` to comply with the Spigot API and prevent errors.
- **In-Game Time Cooldowns:** All job cooldowns are based on Minecraft's in-game ticks (e.g., 48,000 ticks for 2 days), not real-world time, for a more immersive experience.
- **Command-Based Trading:** High-tier merchants and inter-city trading use commands instead of GUIs for better reliability and to bypass Minecraft's 99 Dinero trade limit.

---

## 4. Commands Reference

### 4.1. Core Currency Commands
- `/dinero balance` - View your Dinero balance
- `/dinero pay <player> <amount>` - Pay another player
- `/dinero convert` - Convert physical Dinero to virtual balance
- `/dinero admin <subcommand>` - Admin currency management

### 4.2. Banking Commands  
- `/bank balance` - View bank balance (works anywhere)
- `/bank deposit <amount>` - Deposit physical Dinero (requires Banker proximity)
- `/bank withdraw <amount>` - Withdraw to physical Dinero (requires Banker proximity)

### 4.3. Job System Commands
- `/job list` - List available jobs
- `/job take <jobtype>` - Take a specific job
- `/job quit` - Quit current job (7-day cooldown)
- `/job status` - Check delivery status and streak
- `/spawnjob <jobtype>` - Spawn Job Master NPC (admin)
- `/jobreset [player|all]` - Reset job cooldowns (admin)

### 4.4. Market & Trading Commands
- `/market prices` - View current item prices
- `/market trends` - View price trends
- `/market update` - Force price recalculation (admin)
- `/spawnmerchant <type>` - Spawn merchant NPC (admin)
- `/removemerchants` - Remove all merchants (admin)

### 4.5. Command-Based Merchant Trading
- `/buy <item>` - Purchase from Premium/High-Level merchants
- `/sell <item> [quantity]` - Sell to Premium/High-Level merchants  
- `/confirm` - Confirm pending transaction
- `/merchant help` - View merchant inventory and prices

### 4.6. Inter-City Trading Commands (NEW)
- `/citytrade help` - Show all inter-city trading commands
- `/citytrade cities` - List all available cities
- `/citytrade browse <city>` - View city's exports and imports
- `/citytrade buy <city> <item> [qty]` - Buy from local city warehouse
- `/citytrade sell <city> <item> [qty]` - Sell to local city warehouse
- `/citytrade order <city> <item> [qty] [delivery]` - Place inter-city delivery order
- `/citytrade orders` - View your pending/completed orders
- `/citytrade collect <order_id>` - Collect delivered order
- `/citytrade confirm` - Confirm pending order

### 4.7. City Management Commands
- `/city create <name> <specialization>` - Create new city (admin)
- `/city setwarehouse <cityname>` - Set warehouse location (admin)
- `/city addexport <city> <item> <price>` - Add export item (admin)
- `/city addimport <city> <item> <price>` - Add import item (admin)
- `/city join <cityname>` - Become citizen of city
- `/city info <cityname>` - View city information
- `/spawntrader <cityname>` - Spawn Trade Commissioner (admin)

### 4.8. Player ID & Dashboard
- `/playerid show` - Display your player ID
- `/playerid generate` - Generate new player ID
- `/playerid lookup <id>` - Look up player by ID (admin)

---

## 5. Setup and Installation

### 5.1. Prerequisites
- Java JDK 8 or higher
- Maven (the project is configured to use `mvnd`, a faster Maven wrapper)
- A Spigot (or Paper/Purpur) Minecraft server, version 1.20 or higher
- Node.js 18+ (for web dashboard)

### 5.2. Building the Plugin
1. Navigate to the project's root directory (`C:\Users\basement\Desktop\New folder\UniteAndDiePlugin\`)
2. Run the Maven build command:
   ```bash
   # If using mvnd (recommended)
   & "C:\Users\basement\Desktop\maven-mvnd-1.0.3-windows-amd64\bin\mvnd.cmd" clean package

   # If using standard Maven  
   mvn clean package
   ```
3. The compiled JAR file will be located in the `target/` directory (`unite-and-die-1.0-SNAPSHOT.jar`)

### 5.3. Installing on the Server
1. Stop your Spigot server
2. Copy the compiled JAR file into your server's `plugins/` directory
3. **IMPORTANT:** If updating from an old version, delete the old database file to allow schema migration: `plugins/UniteAndDie/dinero.db`
4. Start your server - the plugin will create its configuration folder and database

### 5.4. Web Dashboard Setup (Optional)
1. Navigate to the dashboard directory
2. Install dependencies:
   ```bash
   npm install        # Backend dependencies
   cd client && npm install  # Frontend dependencies
   ```
3. Start the services:
   ```bash
   npm run dev        # Starts both backend and frontend
   ```
4. Access dashboard at `http://your-server-ip:3000`

### 5.5. Initial In-Game Setup
- As an admin/OP, use spawn commands to place NPCs:
  - `/spawnmerchant lowlevel` - Basic merchant
  - `/spawnmerchant midlevel` - Intermediate merchant  
  - `/spawnmerchant highlevel` - Advanced command-based merchant
  - `/spawnjob <fisherman|miner|farmer|hunter|builder>` - Job Masters
  - `/spawnbanker` - Banking NPC
  - `/city create <name> <agricultural|mining|fishing|trading>` - Create cities
  - `/spawntrader <cityname>` - Trade Commissioners

---

## 6. Critical Bug Fixes & Exploits Resolved

### 6.1. Dinero Duplication Prevention
- **Physical Dinero Auto-Tracking:** Bulletproof system prevents duplication during pickup/drop
- **Merchant Trading Session:** Prevents balance manipulation during trades
- **Bank Deposit Fix:** Resolved critical bug where deposit only removed 1 Dinero regardless of amount

### 6.2. Villager Trade Limit Bypass  
- **99 Dinero Limit:** Minecraft villagers cannot trade for more than 99 of any item
- **Solution:** Command-based trading system for high-value items (Premium/High-Level merchants)
- **Price Cap:** All GUI-based trades automatically capped at 99 Dinero

### 6.3. Job System Stability
- **Database Connection Management:** Migrated from single connection to per-operation connections
- **NPC Persistence:** Database-driven NPC recreation system ensures NPCs persist across restarts
- **Time Calculation:** Fixed job cooldowns to use in-game time instead of real-time

### 6.4. Inter-City Trading Overhaul
- **GUI Replacement:** Complete migration from buggy inventory GUIs to reliable command system
- **Economic Exploit Fix:** Prevented cities from buying their own exports at inflated prices
- **Stock Management:** Finite city inventories with proper validation

---

## 7. Architecture Notes & Technical Details

### 7.1. Database Connection Strategy
- **Short-lived Connections:** Each operation opens/closes its own connection to prevent timeouts
- **Connection Method:** `getNewConnection()` in `UniteAndDie.java` provides fresh connections
- **Migration Support:** Automatic schema updates with `ALTER TABLE` statements

### 7.2. Async/Sync Threading Model
- **Database Operations:** Always async using `CompletableFuture.supplyAsync()`
- **World Modifications:** Always on main thread using `Bukkit.getScheduler().runTask()`
- **Player Feedback:** Messages sent on main thread after async operations complete

### 7.3. Command-Based vs GUI Systems
- **Reliability:** Commands are more stable than inventory-based GUIs
- **Performance:** No inventory creation/management overhead
- **Scalability:** Easier to extend and maintain
- **Mobile Compatibility:** Works better on mobile Minecraft clients

### 7.4. Economic Balance Mechanisms
- **Price Formulas:** Extensively tested with Python simulations
- **Market Categories:** Different volatility for different item types
- **Weekly Resets:** Supply/demand counters reset weekly to prevent extreme price swings
- **Citizen Benefits:** Controlled 10% bonuses to encourage city participation

---

## 8. Future Development & TODOs

### 8.1. High Priority
- **Configuration File:** Move hardcoded values to `config.yml` for easier administration
- **Permissions System:** Full integration with permission plugins like LuckPerms
- **Order Cancellation:** Complete the `/citytrade cancel` command implementation

### 8.2. Medium Priority  
- **Mobile GUI:** Alternative mobile-friendly interfaces for command-heavy systems
- **Advanced Analytics:** More detailed economic tracking and reporting
- **City Warfare:** Inter-city conflict and diplomatic systems

### 8.3. Low Priority
- **More Specializations:** Additional city types and job varieties
- **Seasonal Events:** Time-based economic modifiers
- **Advanced Banking:** Loans, interest, investment systems

---

## 9. Known Issues & Workarounds

### 9.1. PowerShell Compilation
- **Issue:** `&&` operator not supported in PowerShell
- **Solution:** Use `& "path\to\mvnd.cmd" clean package` syntax

### 9.2. Villager Profession Resets
- **Issue:** Some villager professions aggressively reset trades on chunk reload
- **Workaround:** All merchants use `NITWIT` or `LIBRARIAN` professions which are stable

### 9.3. ZeroTier Network Configuration
- **Issue:** Server must bind to ZeroTier IP for network accessibility  
- **Solution:** Set `server-ip=` in `server.properties` for all interfaces or specific ZeroTier IP

---

## 10. Support & Maintenance

### 10.1. Debugging Tools
- **Database Inspection:** Use SQLite browser to examine `dinero.db`
- **Console Logging:** Extensive debug output for troubleshooting
- **Python Scripts:** Economic simulation and price migration tools available

### 10.2. Backup Procedures
- **Database:** Regular backup of `dinero.db` file
- **Configuration:** Backup entire plugin folder for complete recovery
- **Source Code:** Version control with detailed commit history

---

This README represents the complete state of the UniteAndDie plugin as of September 2025, including all major features, bug fixes, and architectural decisions made during development.