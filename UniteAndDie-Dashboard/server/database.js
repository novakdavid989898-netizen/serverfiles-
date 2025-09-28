const sqlite3 = require('sqlite3').verbose();
const path = require('path');

// Path to the Minecraft server's SQLite database
const DB_PATH = path.join(__dirname, '../../plugins/UniteAndDie/dinero.db');

class Database {
  constructor() {
    this.db = null;
  }

  connect() {
    return new Promise((resolve, reject) => {
      this.db = new sqlite3.Database(DB_PATH, sqlite3.OPEN_READONLY, (err) => {
        if (err) {
          console.error('❌ Database connection error:', err.message);
          console.error('📁 Trying to connect to:', DB_PATH);
          reject(err);
        } else {
          console.log('✅ Connected to the SQLite database at:', DB_PATH);
          resolve();
        }
      });
    });
  }

  close() {
    return new Promise((resolve) => {
      if (this.db) {
        this.db.close((err) => {
          if (err) {
            console.error('❌ Error closing database:', err.message);
          } else {
            console.log('✅ Database connection closed');
          }
          resolve();
        });
      } else {
        resolve();
      }
    });
  }

  // Execute a query that returns multiple rows
  all(sql, params = []) {
    return new Promise((resolve, reject) => {
      if (!this.db) {
        reject(new Error('Database not connected'));
        return;
      }

      this.db.all(sql, params, (err, rows) => {
        if (err) {
          console.error('❌ Database query error:', err.message);
          console.error('🔍 SQL:', sql);
          console.error('📝 Params:', params);
          reject(err);
        } else {
          resolve(rows);
        }
      });
    });
  }

  // Execute a query that returns a single row
  get(sql, params = []) {
    return new Promise((resolve, reject) => {
      if (!this.db) {
        reject(new Error('Database not connected'));
        return;
      }

      this.db.get(sql, params, (err, row) => {
        if (err) {
          console.error('❌ Database query error:', err.message);
          console.error('🔍 SQL:', sql);
          console.error('📝 Params:', params);
          reject(err);
        } else {
          resolve(row);
        }
      });
    });
  }

  // Get player data by Player ID (9-character code)
  async getPlayerByID(playerID) {
    const sql = `
      SELECT 
        pb.uuid,
        pb.balance,
        pb.player_id,
        pj.job_type,
        pj.last_delivery_timestamp,
        pj.next_delivery_due_timestamp,
        pj.streak_count,
        pj.total_deliveries,
        pj.last_job_quit_tick,
        pj.job_started_timestamp
      FROM player_balances pb
      LEFT JOIN player_jobs pj ON pb.uuid = pj.player_uuid
      WHERE pb.player_id = ? COLLATE NOCASE
    `;
    
    return await this.get(sql, [playerID.toUpperCase()]);
  }

  // Get market data
  async getMarketData() {
    const sql = `
      SELECT 
        item_name,
        base_price,
        current_price,
        total_bought,
        total_sold,
        weekly_bought,
        weekly_sold,
        balance_factor,
        item_category,
        last_updated
      FROM market_data
      ORDER BY item_category, item_name
    `;
    
    return await this.all(sql);
  }

  // Get job definitions
  async getJobDefinitions() {
    const sql = `
      SELECT 
        job_type,
        display_name,
        required_item,
        required_amount,
        base_payment,
        description
      FROM job_definitions
      ORDER BY job_type
    `;
    
    return await this.all(sql);
  }

  // Get all Job NPCs
  async getJobNPCs() {
    const sql = `
      SELECT 
        npc_uuid,
        job_type,
        npc_name,
        location_world,
        location_x,
        location_y,
        location_z,
        spawn_time
      FROM job_npcs
      ORDER BY spawn_time DESC
    `;
    
    return await this.all(sql);
  }

  // Get server statistics
  async getServerStats() {
    const playerCount = await this.get('SELECT COUNT(*) as count FROM player_balances');
    const jobCount = await this.get('SELECT COUNT(*) as count FROM player_jobs WHERE job_type IS NOT NULL');
    const totalDinero = await this.get('SELECT SUM(balance) as total FROM player_balances');
    const marketItems = await this.get('SELECT COUNT(*) as count FROM market_data');
    
    return {
      totalPlayers: playerCount?.count || 0,
      activeJobs: jobCount?.count || 0,
      totalDineroInEconomy: totalDinero?.total || 0,
      marketItems: marketItems?.count || 0
    };
  }

  // Validate Player ID exists
  async validatePlayerID(playerID) {
    const sql = 'SELECT player_id FROM player_balances WHERE player_id = ? COLLATE NOCASE';
    const result = await this.get(sql, [playerID.toUpperCase()]);
    return !!result;
  }
}

// Create singleton instance
const database = new Database();

module.exports = database;
