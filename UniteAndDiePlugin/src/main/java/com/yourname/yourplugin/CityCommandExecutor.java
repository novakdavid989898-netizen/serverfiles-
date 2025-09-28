package com.yourname.yourplugin;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;

public class CityCommandExecutor implements CommandExecutor {
    private final UniteAndDie plugin;
    private final CityManager cityManager;
    private final TradeCommissionerManager tradeCommissionerManager;
    private final DineroManager dineroManager;
    
    public CityCommandExecutor(UniteAndDie plugin, CityManager cityManager, 
                              TradeCommissionerManager tradeCommissionerManager, DineroManager dineroManager) {
        this.plugin = plugin;
        this.cityManager = cityManager;
        this.tradeCommissionerManager = tradeCommissionerManager;
        this.dineroManager = dineroManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelpMessage(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "create":
                return handleCreateCommand(sender, args);
            case "setwarehouse":
                return handleSetWarehouseCommand(sender, args);
            case "addexport":
                return handleAddExportCommand(sender, args);
            case "addimport":
                return handleAddImportCommand(sender, args);
            case "info":
                return handleInfoCommand(sender, args);
            case "list":
                return handleListCommand(sender);
            case "join":
                return handleJoinCommand(sender, args);
            case "leave":
                return handleLeaveCommand(sender);
            case "removeexport":
                return handleRemoveExportCommand(sender, args);
            case "removeimport":
                return handleRemoveImportCommand(sender, args);
            case "setstock":
                return handleSetStockCommand(sender, args);
            case "restock":
                return handleRestockCommand(sender, args);
            case "delete":
                return handleDeleteCityCommand(sender, args);
            default:
                sendHelpMessage(sender);
                return true;
        }
    }
    
    private void sendHelpMessage(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "═══ City Commands ═══");
        
        if (sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "Admin Commands:");
            sender.sendMessage(ChatColor.WHITE + "/city create <name> <specialization> " + ChatColor.GRAY + "- Create new city");
            sender.sendMessage(ChatColor.WHITE + "/city setwarehouse <cityname> " + ChatColor.GRAY + "- Set warehouse location");
            sender.sendMessage(ChatColor.WHITE + "/city addexport <cityname> <item> <price> " + ChatColor.GRAY + "- Add export item");
            sender.sendMessage(ChatColor.WHITE + "/city addimport <cityname> <item> <price> " + ChatColor.GRAY + "- Add import item");
            sender.sendMessage(ChatColor.WHITE + "/city removeexport <cityname> <item> " + ChatColor.GRAY + "- Remove export item");
            sender.sendMessage(ChatColor.WHITE + "/city removeimport <cityname> <item> " + ChatColor.GRAY + "- Remove import item");
            sender.sendMessage(ChatColor.WHITE + "/city setstock <cityname> <item> <amount> " + ChatColor.GRAY + "- Set item stock");
            sender.sendMessage(ChatColor.WHITE + "/city restock <cityname> " + ChatColor.GRAY + "- Replenish all items");
            sender.sendMessage(ChatColor.WHITE + "/city delete <cityname> " + ChatColor.GRAY + "- Delete city");
        }
        
        sender.sendMessage(ChatColor.YELLOW + "Player Commands:");
        sender.sendMessage(ChatColor.WHITE + "/city list " + ChatColor.GRAY + "- List all cities");
        sender.sendMessage(ChatColor.WHITE + "/city info <cityname> " + ChatColor.GRAY + "- View city details");
        sender.sendMessage(ChatColor.WHITE + "/city join <cityname> " + ChatColor.GRAY + "- Become a citizen");
        sender.sendMessage(ChatColor.WHITE + "/city leave " + ChatColor.GRAY + "- Leave your current city");
    }
    
    private boolean handleCreateCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to create cities!");
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can create cities!");
            return true;
        }
        
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city create <name> <specialization>");
            sender.sendMessage(ChatColor.YELLOW + "Specializations: agricultural, mining, fishing, industrial");
            return true;
        }
        
        Player player = (Player) sender;
        String cityName = args[1];
        String specialization = args[2].toLowerCase();
        
        // Validate specialization
        if (!isValidSpecialization(specialization)) {
            sender.sendMessage(ChatColor.RED + "❌ Invalid specialization! Use: agricultural, mining, fishing, industrial");
            return true;
        }
        
        Location location = player.getLocation();
        
        cityManager.createCity(cityName, specialization, location).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "✅ City '" + cityName + "' created successfully!");
                    player.sendMessage(ChatColor.YELLOW + "Specialization: " + ChatColor.WHITE + specialization);
                    player.sendMessage(ChatColor.YELLOW + "Warehouse location set to your current position");
                    player.sendMessage(ChatColor.GRAY + "💡 Use /spawntrader " + cityName + " to add a Trade Commissioner");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to create city! City may already exist.");
                }
            });
        });
        
        return true;
    }
    
    private boolean handleSetWarehouseCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to modify cities!");
            return true;
        }
        
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can set warehouse locations!");
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city setwarehouse <cityname>");
            return true;
        }
        
        Player player = (Player) sender;
        String cityName = args[1];
        Location location = player.getLocation();
        
        cityManager.setWarehouseLocation(cityName, location).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    player.sendMessage(ChatColor.GREEN + "✅ Warehouse location set for " + cityName + "!");
                    player.sendMessage(ChatColor.YELLOW + "Location: " + ChatColor.WHITE + 
                        location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ());
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to set warehouse location! City may not exist.");
                }
            });
        });
        
        return true;
    }
    
    private boolean handleAddExportCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to modify cities!");
            return true;
        }
        
        if (args.length < 4) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city addexport <cityname> <item> <price>");
            return true;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        double price;
        
        try {
            price = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "❌ Invalid price! Must be a number.");
            return true;
        }
        
        // Check if item is already an import - prevent economic exploit
        CityManager.City city = cityManager.getCity(cityName);
        if (city != null && city.getImports().containsKey(itemName)) {
            sender.sendMessage(ChatColor.YELLOW + "⚠️ Warning: " + itemName + " is already an import item. Removing from imports...");
            cityManager.removeImportItem(cityName, itemName);
        }
        
        cityManager.addCityItem(cityName, itemName, "export", price, 1000).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ChatColor.GREEN + "✅ Added export item to " + cityName + "!");
                    sender.sendMessage(ChatColor.YELLOW + "Item: " + ChatColor.WHITE + itemName);
                    sender.sendMessage(ChatColor.YELLOW + "Price: " + ChatColor.WHITE + price + " Dinero");
                } else {
                    sender.sendMessage(ChatColor.RED + "❌ Failed to add export item!");
                }
            });
        });
        
        return true;
    }
    
    private boolean handleAddImportCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to modify cities!");
            return true;
        }
        
        if (args.length < 4) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city addimport <cityname> <item> <price>");
            return true;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        double price;
        
        try {
            price = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "❌ Invalid price! Must be a number.");
            return true;
        }
        
        // Check if item is already an export - prevent economic exploit
        CityManager.City city = cityManager.getCity(cityName);
        if (city != null && city.getExports().containsKey(itemName)) {
            sender.sendMessage(ChatColor.YELLOW + "⚠️ Warning: " + itemName + " is already an export item. Removing from exports...");
            cityManager.removeExportItem(cityName, itemName);
        }
        
        cityManager.addCityItem(cityName, itemName, "import", price, 0).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ChatColor.GREEN + "✅ Added import item to " + cityName + "!");
                    sender.sendMessage(ChatColor.YELLOW + "Item: " + ChatColor.WHITE + itemName);
                    sender.sendMessage(ChatColor.YELLOW + "Price: " + ChatColor.WHITE + price + " Dinero");
                } else {
                    sender.sendMessage(ChatColor.RED + "❌ Failed to add import item!");
                }
            });
        });
        
        return true;
    }
    
    private boolean handleInfoCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city info <cityname>");
            return true;
        }
        
        String cityName = args[1];
        CityManager.City city = cityManager.getCity(cityName);
        
        if (city == null) {
            sender.sendMessage(ChatColor.RED + "❌ City not found: " + cityName);
            return true;
        }
        
        sender.sendMessage(ChatColor.GOLD + "═══ " + city.getName() + " ═══");
        sender.sendMessage(ChatColor.YELLOW + "Specialization: " + ChatColor.WHITE + city.getSpecialization());
        sender.sendMessage(ChatColor.YELLOW + "Citizens: " + ChatColor.WHITE + city.getCitizens().size());
        
        if (city.getWarehouseLocation() != null) {
            Location loc = city.getWarehouseLocation();
            sender.sendMessage(ChatColor.YELLOW + "Warehouse: " + ChatColor.WHITE + 
                loc.getWorld().getName() + " (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
        } else {
            sender.sendMessage(ChatColor.RED + "Warehouse: Not set");
        }
        
        sender.sendMessage(ChatColor.YELLOW + "Exports: " + ChatColor.WHITE + city.getExports().size() + " items");
        sender.sendMessage(ChatColor.YELLOW + "Imports: " + ChatColor.WHITE + city.getImports().size() + " items");
        
        // Show citizenship status if player
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (city.isCitizen(player.getUniqueId())) {
                sender.sendMessage(ChatColor.GREEN + "👑 You are a citizen of this city!");
            } else {
                sender.sendMessage(ChatColor.GRAY + "💡 Use /city join " + cityName + " to become a citizen");
            }
        }
        
        return true;
    }
    
    private boolean handleListCommand(CommandSender sender) {
        Collection<CityManager.City> cities = cityManager.getAllCities();
        
        if (cities.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "No cities have been created yet.");
            return true;
        }
        
        sender.sendMessage(ChatColor.GOLD + "═══ Cities (" + cities.size() + ") ═══");
        
        for (CityManager.City city : cities) {
            String citizenInfo = "";
            if (sender instanceof Player) {
                Player player = (Player) sender;
                if (city.isCitizen(player.getUniqueId())) {
                    citizenInfo = ChatColor.GREEN + " 👑";
                }
            }
            
            sender.sendMessage(ChatColor.YELLOW + "• " + ChatColor.WHITE + city.getName() + 
                             ChatColor.GRAY + " (" + city.getSpecialization() + ")" + citizenInfo);
        }
        
        sender.sendMessage(ChatColor.GRAY + "💡 Use /city info <name> for details");
        return true;
    }
    
    private boolean handleJoinCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can join cities!");
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "❌ Usage: /city join <cityname>");
            return true;
        }
        
        Player player = (Player) sender;
        String cityName = args[1];
        
        // Check if city exists
        CityManager.City city = cityManager.getCity(cityName);
        if (city == null) {
            player.sendMessage(ChatColor.RED + "❌ City not found: " + cityName);
            return true;
        }
        
        // Check if already a citizen
        if (city.isCitizen(player.getUniqueId())) {
            player.sendMessage(ChatColor.YELLOW + "You are already a citizen of " + cityName + "!");
            return true;
        }
        
        // Check if citizen of another city
        String currentCity = cityManager.getPlayerCity(player.getUniqueId());
        if (currentCity != null) {
            player.sendMessage(ChatColor.RED + "❌ You are already a citizen of " + currentCity + "!");
            player.sendMessage(ChatColor.YELLOW + "Use /city leave first to leave your current city.");
            return true;
        }
        
        // Check balance for citizenship fee
        int citizenshipFee = 100;
        int playerBalance = dineroManager.getBalance(player.getUniqueId()).join();
        
        if (playerBalance < citizenshipFee) {
            player.sendMessage(ChatColor.RED + "❌ Insufficient funds! Citizenship costs " + citizenshipFee + " Dinero.");
            player.sendMessage(ChatColor.YELLOW + "Your balance: " + playerBalance + " Dinero");
            return true;
        }
        
        // Process citizenship
        cityManager.addCitizen(player.getUniqueId(), cityName, citizenshipFee).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    // Deduct fee
                    dineroManager.removeBalance(player.getUniqueId(), citizenshipFee).join();
                    
                    player.sendMessage(ChatColor.GREEN + "🎉 Welcome to " + cityName + "!");
                    player.sendMessage(ChatColor.YELLOW + "Citizenship fee: " + ChatColor.WHITE + citizenshipFee + " Dinero");
                    player.sendMessage(ChatColor.GREEN + "Benefits:");
                    player.sendMessage(ChatColor.WHITE + "• 10% discount on city exports");
                    player.sendMessage(ChatColor.WHITE + "• Access to city chat (future feature)");
                    player.sendMessage(ChatColor.WHITE + "• Voting rights (future feature)");
                } else {
                    player.sendMessage(ChatColor.RED + "❌ Failed to join city! You may already be a citizen elsewhere.");
                }
            });
        });
        
        return true;
    }
    
    private boolean handleLeaveCommand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "❌ Only players can leave cities!");
            return true;
        }
        
        Player player = (Player) sender;
        String currentCity = cityManager.getPlayerCity(player.getUniqueId());
        
        if (currentCity == null) {
            player.sendMessage(ChatColor.YELLOW + "You are not a citizen of any city.");
            return true;
        }
        
        player.sendMessage(ChatColor.YELLOW + "🚧 City leaving feature coming soon!");
        player.sendMessage(ChatColor.GRAY + "Currently a citizen of: " + currentCity);
        
        return true;
    }
    
    private boolean isValidSpecialization(String specialization) {
        return specialization.equals("agricultural") || 
               specialization.equals("mining") || 
               specialization.equals("fishing") || 
               specialization.equals("industrial");
    }
    
    /**
     * Handle remove export command
     */
    private boolean handleRemoveExportCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /city removeexport <cityname> <item>");
            return true;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        
        cityManager.removeExportItem(cityName, itemName).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ChatColor.GREEN + "✅ Removed export item '" + itemName + "' from " + cityName);
                } else {
                    sender.sendMessage(ChatColor.RED + "❌ Failed to remove export item! City or item not found.");
                }
            });
        });
        
        return true;
    }
    
    /**
     * Handle remove import command
     */
    private boolean handleRemoveImportCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /city removeimport <cityname> <item>");
            return true;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        
        cityManager.removeImportItem(cityName, itemName).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ChatColor.GREEN + "✅ Removed import item '" + itemName + "' from " + cityName);
                } else {
                    sender.sendMessage(ChatColor.RED + "❌ Failed to remove import item! City or item not found.");
                }
            });
        });
        
        return true;
    }
    
    /**
     * Handle set stock command
     */
    private boolean handleSetStockCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 4) {
            sender.sendMessage(ChatColor.RED + "Usage: /city setstock <cityname> <item> <amount>");
            return true;
        }
        
        String cityName = args[1];
        String itemName = args[2];
        
        try {
            int amount = Integer.parseInt(args[3]);
            if (amount < 0) {
                sender.sendMessage(ChatColor.RED + "❌ Stock amount must be positive!");
                return true;
            }
            
            cityManager.setStock(cityName, itemName, amount).thenAccept(success -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (success) {
                        sender.sendMessage(ChatColor.GREEN + "✅ Set stock of '" + itemName + "' in " + cityName + " to " + amount);
                    } else {
                        sender.sendMessage(ChatColor.RED + "❌ Failed to set stock! City or item not found.");
                    }
                });
            });
            
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "❌ Invalid amount! Must be a number.");
        }
        
        return true;
    }
    
    /**
     * Handle restock command
     */
    private boolean handleRestockCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /city restock <cityname>");
            return true;
        }
        
        String cityName = args[1];
        
        cityManager.restockCity(cityName).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (success) {
                    sender.sendMessage(ChatColor.GREEN + "✅ Restocked all items in " + cityName + " to default levels!");
                } else {
                    sender.sendMessage(ChatColor.RED + "❌ Failed to restock city! City not found.");
                }
            });
        });
        
        return true;
    }
    
    /**
     * Handle delete city command
     */
    private boolean handleDeleteCityCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("uniteanddie.city.admin")) {
            sender.sendMessage(ChatColor.RED + "❌ You don't have permission to use this command!");
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /city delete <cityname>");
            return true;
        }
        
        String cityName = args[1];
        
        // Confirmation required for deletion
        sender.sendMessage(ChatColor.YELLOW + "⚠️ Are you sure you want to delete city '" + cityName + "'?");
        sender.sendMessage(ChatColor.YELLOW + "This will remove all citizens, items, and data!");
        sender.sendMessage(ChatColor.RED + "Type '/city delete " + cityName + " CONFIRM' to proceed.");
        
        if (args.length >= 3 && "CONFIRM".equals(args[2])) {
            cityManager.deleteCity(cityName).thenAccept(success -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (success) {
                        sender.sendMessage(ChatColor.GREEN + "✅ Deleted city '" + cityName + "' and all associated data!");
                    } else {
                        sender.sendMessage(ChatColor.RED + "❌ Failed to delete city! City not found.");
                    }
                });
            });
        }
        
        return true;
    }
}
