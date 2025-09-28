const express = require('express');
const database = require('../database');
const router = express.Router();

// POST /api/auth/login - Login with Player ID
router.post('/login', async (req, res) => {
  try {
    const { playerID } = req.body;

    // Validate input
    if (!playerID) {
      return res.status(400).json({
        success: false,
        error: 'Player ID is required'
      });
    }

    // Validate Player ID format (9 characters, alphanumeric)
    const playerIDRegex = /^[A-Z0-9]{9}$/i;
    if (!playerIDRegex.test(playerID)) {
      return res.status(400).json({
        success: false,
        error: 'Invalid Player ID format. Must be 9 alphanumeric characters.'
      });
    }

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Check if Player ID exists
    const isValid = await database.validatePlayerID(playerID);
    
    if (!isValid) {
      return res.status(401).json({
        success: false,
        error: 'Player ID not found. Please check your ID or contact an admin.'
      });
    }

    // Get player data
    const playerData = await database.getPlayerByID(playerID);
    
    if (!playerData) {
      return res.status(401).json({
        success: false,
        error: 'Player data not found'
      });
    }

    // Return success with player info (don't include sensitive data)
    res.json({
      success: true,
      message: 'Login successful',
      player: {
        playerID: playerData.player_id,
        uuid: playerData.uuid,
        hasJob: !!playerData.job_type
      }
    });

  } catch (error) {
    console.error('Auth error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error during authentication'
    });
  }
});

// GET /api/auth/validate/:playerID - Validate if Player ID exists
router.get('/validate/:playerID', async (req, res) => {
  try {
    const { playerID } = req.params;

    // Validate Player ID format
    const playerIDRegex = /^[A-Z0-9]{9}$/i;
    if (!playerIDRegex.test(playerID)) {
      return res.status(400).json({
        success: false,
        valid: false,
        error: 'Invalid Player ID format'
      });
    }

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Check if Player ID exists
    const isValid = await database.validatePlayerID(playerID);
    
    res.json({
      success: true,
      valid: isValid,
      playerID: playerID.toUpperCase()
    });

  } catch (error) {
    console.error('Validation error:', error);
    res.status(500).json({
      success: false,
      valid: false,
      error: 'Internal server error during validation'
    });
  }
});

module.exports = router;
