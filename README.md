# Minecraft Server Files

This repository contains the complete Minecraft server setup with the UniteAndDie economy plugin.

## 🎮 Server Components

### Core Files
- `server.jar` - Minecraft server executable
- `server.properties` - Server configuration
- `eula.txt` - End User License Agreement

### 🏛️ UniteAndDie Economy Plugin
Custom Spigot plugin with comprehensive economy features:

#### Features
- **Dinero Currency System** - Physical and virtual currency
- **Inter-City Trading** - Trade between specialized cities
- **Job System** - 5 different jobs with delivery mechanics
- **Dynamic Market** - Supply/demand based pricing
- **Banking System** - Virtual account management
- **Player ID System** - Web dashboard integration

#### Cities
- **EastWaters** - Fishing specialization
- **AzureMountainsValley** - Mining specialization

### 📁 Directory Structure
```
├── plugins/
│   └── UniteAndDiePlugin/
├── world/
├── server.properties
├── server.jar
└── README.md
```

## 🚀 Setup Instructions

1. **Java Requirements**: Java 17 or higher
2. **Install Dependencies**: Place plugin JAR in `plugins/` folder
3. **Database**: SQLite database auto-created on first run
4. **Configuration**: Edit `server.properties` as needed

## 🔧 Plugin Commands

### Currency Commands
- `/dinero balance` - Check virtual balance
- `/dinero convert` - Convert physical to virtual
- `/dinero pay <player> <amount>` - Send money

### Trading Commands
- `/citytrade browse <city>` - View city items
- `/citytrade order <city> <item> [qty] [delivery]` - Place order
- `/citytrade collect <id>` - Collect delivered items

### Job Commands
- `/job list` - View available jobs
- `/job take <job>` - Take a job
- `/job status` - Check job progress

## 📊 Database Schema
- `player_balances` - Virtual currency balances
- `cities` - City definitions and specializations
- `city_items` - Export/import items with pricing
- `trade_orders` - Inter-city delivery orders
- `job_definitions` - Available jobs and requirements

## 🛠️ Development
Built with:
- Java 17
- Spigot API 1.20.4
- SQLite JDBC
- Maven build system

## 📝 License
Custom Minecraft server setup for private use.
