const express = require('express');
const database = require('../database');
const router = express.Router();

// GET /api/players/:playerID - Get full player data by Player ID
router.get('/:playerID', async (req, res) => {
  try {
    const { playerID } = req.params;

    // Validate Player ID format
    const playerIDRegex = /^[A-Z0-9]{9}$/i;
    if (!playerIDRegex.test(playerID)) {
      return res.status(400).json({
        success: false,
        error: 'Invalid Player ID format'
      });
    }

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get player data
    const playerData = await database.getPlayerByID(playerID);
    
    if (!playerData) {
      return res.status(404).json({
        success: false,
        error: 'Player not found'
      });
    }

    // Format the response with all player information
    const response = {
      success: true,
      player: {
        // Basic Info
        playerID: playerData.player_id,
        uuid: playerData.uuid,
        
        // Financial Data
        balance: playerData.balance || 0,
        
        // Job Data
        job: {
          hasJob: !!playerData.job_type,
          jobType: playerData.job_type || null,
          streakCount: playerData.streak_count || 0,
          totalDeliveries: playerData.total_deliveries || 0,
          lastDelivery: playerData.last_delivery_timestamp || null,
          nextDeliveryDue: playerData.next_delivery_due_timestamp || null,
          jobStarted: playerData.job_started_timestamp || null,
          lastQuitTick: playerData.last_job_quit_tick || null
        }
      }
    };

    // Add job status calculations
    if (playerData.job_type && playerData.next_delivery_due_timestamp) {
      const now = new Date();
      const dueDate = new Date(playerData.next_delivery_due_timestamp);
      
      response.player.job.isDeliveryReady = now >= dueDate;
      response.player.job.timeUntilDelivery = dueDate - now; // milliseconds
      
      // Calculate delivery status
      if (now >= dueDate) {
        response.player.job.deliveryStatus = 'ready';
      } else {
        const minutesLeft = Math.ceil((dueDate - now) / (1000 * 60));
        response.player.job.deliveryStatus = 'waiting';
        response.player.job.minutesUntilDelivery = minutesLeft;
      }
    }

    // Add specialist status (5+ streak)
    if (playerData.streak_count >= 5) {
      response.player.job.isSpecialist = true;
      response.player.job.specialistType = `${playerData.job_type}_specialist`;
    }

    res.json(response);

  } catch (error) {
    console.error('Player data error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching player data'
    });
  }
});

// GET /api/players/:playerID/stats - Get player statistics and achievements
router.get('/:playerID/stats', async (req, res) => {
  try {
    const { playerID } = req.params;

    // Validate Player ID format
    const playerIDRegex = /^[A-Z0-9]{9}$/i;
    if (!playerIDRegex.test(playerID)) {
      return res.status(400).json({
        success: false,
        error: 'Invalid Player ID format'
      });
    }

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get player data
    const playerData = await database.getPlayerByID(playerID);
    
    if (!playerData) {
      return res.status(404).json({
        success: false,
        error: 'Player not found'
      });
    }

    // Calculate achievements and stats
    const stats = {
      success: true,
      stats: {
        // Financial Stats
        totalDinero: playerData.balance || 0,
        
        // Job Stats
        totalJobs: playerData.job_type ? 1 : 0,
        totalDeliveries: playerData.total_deliveries || 0,
        currentStreak: playerData.streak_count || 0,
        longestStreak: playerData.streak_count || 0, // Would need historical data for this
        
        // Job Performance
        jobSuccessRate: playerData.total_deliveries > 0 ? 
          (playerData.streak_count / playerData.total_deliveries * 100).toFixed(1) : 0,
        
        // Achievements
        achievements: []
      }
    };

    // Add achievements based on stats
    if (playerData.total_deliveries >= 1) {
      stats.stats.achievements.push({
        name: 'First Delivery',
        description: 'Complete your first job delivery',
        icon: '📦',
        earned: true
      });
    }

    if (playerData.streak_count >= 5) {
      stats.stats.achievements.push({
        name: 'Specialist',
        description: 'Achieve a 5+ delivery streak',
        icon: '⭐',
        earned: true
      });
    }

    if (playerData.total_deliveries >= 10) {
      stats.stats.achievements.push({
        name: 'Reliable Worker',
        description: 'Complete 10 job deliveries',
        icon: '🏆',
        earned: true
      });
    }

    if (playerData.balance >= 100) {
      stats.stats.achievements.push({
        name: 'Wealthy',
        description: 'Accumulate 100+ Dinero',
        icon: '💰',
        earned: true
      });
    }

    res.json(stats);

  } catch (error) {
    console.error('Player stats error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching player stats'
    });
  }
});

module.exports = router;
