const express = require('express');
const database = require('../database');
const router = express.Router();

// GET /api/jobs - Get all job definitions and server job info
router.get('/', async (req, res) => {
  try {
    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get job definitions
    const jobDefinitions = await database.getJobDefinitions();
    
    // Get job NPCs
    const jobNPCs = await database.getJobNPCs();
    
    // Get server stats
    const serverStats = await database.getServerStats();

    // Format job definitions with additional info
    const formattedJobs = jobDefinitions.map(job => ({
      jobType: job.job_type,
      displayName: job.display_name,
      requiredItem: job.required_item,
      requiredAmount: job.required_amount,
      payment: job.base_payment,
      description: job.description,
      // Add NPC count for this job type
      npcCount: jobNPCs.filter(npc => npc.job_type === job.job_type).length
    }));

    res.json({
      success: true,
      jobs: {
        definitions: formattedJobs,
        serverStats: {
          totalJobTypes: jobDefinitions.length,
          activeJobMasters: jobNPCs.length,
          playersWithJobs: serverStats.activeJobs
        },
        npcs: jobNPCs.map(npc => ({
          uuid: npc.npc_uuid,
          jobType: npc.job_type,
          name: npc.npc_name,
          location: {
            world: npc.location_world,
            x: parseFloat(npc.location_x.toFixed(1)),
            y: parseFloat(npc.location_y.toFixed(1)),
            z: parseFloat(npc.location_z.toFixed(1))
          },
          spawnTime: npc.spawn_time
        }))
      }
    });

  } catch (error) {
    console.error('Jobs data error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching jobs data'
    });
  }
});

// GET /api/jobs/:jobType - Get detailed info about a specific job type
router.get('/:jobType', async (req, res) => {
  try {
    const { jobType } = req.params;

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get job definition
    const sql = 'SELECT * FROM job_definitions WHERE job_type = ? COLLATE NOCASE';
    const jobDef = await database.get(sql, [jobType]);
    
    if (!jobDef) {
      return res.status(404).json({
        success: false,
        error: `Job type '${jobType}' not found`
      });
    }

    // Get NPCs for this job type
    const npcSql = 'SELECT * FROM job_npcs WHERE job_type = ? COLLATE NOCASE';
    const npcs = await database.all(npcSql, [jobType]);
    
    // Get players with this job type
    const playerSql = 'SELECT COUNT(*) as count FROM player_jobs WHERE job_type = ? COLLATE NOCASE';
    const playerCount = await database.get(playerSql, [jobType]);

    // Get job statistics
    const statsSql = `
      SELECT 
        COUNT(*) as total_workers,
        AVG(streak_count) as avg_streak,
        MAX(streak_count) as max_streak,
        SUM(total_deliveries) as total_deliveries,
        AVG(total_deliveries) as avg_deliveries
      FROM player_jobs 
      WHERE job_type = ? COLLATE NOCASE
    `;
    const stats = await database.get(statsSql, [jobType]);

    res.json({
      success: true,
      job: {
        // Basic Info
        jobType: jobDef.job_type,
        displayName: jobDef.display_name,
        requiredItem: jobDef.required_item,
        requiredAmount: jobDef.required_amount,
        payment: jobDef.base_payment,
        description: jobDef.description,
        
        // Statistics
        stats: {
          totalWorkers: stats?.total_workers || 0,
          averageStreak: parseFloat((stats?.avg_streak || 0).toFixed(1)),
          maxStreak: stats?.max_streak || 0,
          totalDeliveries: stats?.total_deliveries || 0,
          averageDeliveries: parseFloat((stats?.avg_deliveries || 0).toFixed(1))
        },
        
        // NPCs
        jobMasters: npcs.map(npc => ({
          uuid: npc.npc_uuid,
          name: npc.npc_name,
          location: {
            world: npc.location_world,
            x: parseFloat(npc.location_x.toFixed(1)),
            y: parseFloat(npc.location_y.toFixed(1)),
            z: parseFloat(npc.location_z.toFixed(1))
          },
          spawnTime: npc.spawn_time
        }))
      }
    });

  } catch (error) {
    console.error('Job details error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching job details'
    });
  }
});

// GET /api/jobs/leaderboard/:jobType - Get leaderboard for a specific job type
router.get('/leaderboard/:jobType', async (req, res) => {
  try {
    const { jobType } = req.params;

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get top players for this job type by streak
    const leaderboardSql = `
      SELECT 
        pj.player_uuid,
        pb.player_id,
        pj.streak_count,
        pj.total_deliveries,
        pj.job_started_timestamp
      FROM player_jobs pj
      JOIN player_balances pb ON pj.player_uuid = pb.uuid
      WHERE pj.job_type = ? COLLATE NOCASE
      ORDER BY pj.streak_count DESC, pj.total_deliveries DESC
      LIMIT 10
    `;
    
    const leaderboard = await database.all(leaderboardSql, [jobType]);

    res.json({
      success: true,
      leaderboard: {
        jobType: jobType,
        players: leaderboard.map((player, index) => ({
          rank: index + 1,
          playerID: player.player_id,
          uuid: player.player_uuid,
          currentStreak: player.streak_count,
          totalDeliveries: player.total_deliveries,
          jobStarted: player.job_started_timestamp,
          isSpecialist: player.streak_count >= 5
        }))
      }
    });

  } catch (error) {
    console.error('Job leaderboard error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching job leaderboard'
    });
  }
});

module.exports = router;
