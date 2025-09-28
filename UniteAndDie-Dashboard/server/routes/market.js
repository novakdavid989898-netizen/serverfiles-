const express = require('express');
const database = require('../database');
const router = express.Router();

// GET /api/market - Get all market data
router.get('/', async (req, res) => {
  try {
    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    // Get market data
    const marketData = await database.getMarketData();
    
    // Group items by category
    const groupedData = marketData.reduce((acc, item) => {
      const category = item.item_category;
      if (!acc[category]) {
        acc[category] = [];
      }
      
      // Calculate price change percentage
      const priceChange = ((item.current_price - item.base_price) / item.base_price * 100).toFixed(1);
      
      // Determine trend
      let trend = 'stable';
      if (priceChange > 5) trend = 'rising';
      else if (priceChange < -5) trend = 'falling';
      
      acc[category].push({
        name: item.item_name,
        basePrice: parseFloat(item.base_price),
        currentPrice: parseFloat(item.current_price),
        priceChange: parseFloat(priceChange),
        trend: trend,
        totalBought: item.total_bought,
        totalSold: item.total_sold,
        weeklyBought: item.weekly_bought,
        weeklySold: item.weekly_sold,
        balanceFactor: item.balance_factor,
        lastUpdated: item.last_updated
      });
      
      return acc;
    }, {});

    // Calculate overall market stats
    const stats = {
      totalItems: marketData.length,
      categories: Object.keys(groupedData).length,
      averagePrice: (marketData.reduce((sum, item) => sum + item.current_price, 0) / marketData.length).toFixed(2),
      totalTransactions: marketData.reduce((sum, item) => sum + item.total_bought + item.total_sold, 0)
    };

    res.json({
      success: true,
      market: {
        stats: stats,
        categories: groupedData,
        lastUpdated: new Date().toISOString()
      }
    });

  } catch (error) {
    console.error('Market data error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching market data'
    });
  }
});

// GET /api/market/trends - Get trending items
router.get('/trends', async (req, res) => {
  try {
    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    const marketData = await database.getMarketData();
    
    // Calculate trends for each item
    const itemsWithTrends = marketData.map(item => {
      const priceChange = ((item.current_price - item.base_price) / item.base_price * 100);
      
      return {
        name: item.item_name,
        category: item.item_category,
        basePrice: parseFloat(item.base_price),
        currentPrice: parseFloat(item.current_price),
        priceChange: parseFloat(priceChange.toFixed(1)),
        weeklyVolume: item.weekly_bought + item.weekly_sold,
        totalVolume: item.total_bought + item.total_sold
      };
    });

    // Sort by different criteria
    const trending = {
      hottest: itemsWithTrends
        .filter(item => item.weeklyVolume > 0)
        .sort((a, b) => b.weeklyVolume - a.weeklyVolume)
        .slice(0, 5),
      
      risingPrices: itemsWithTrends
        .filter(item => item.priceChange > 0)
        .sort((a, b) => b.priceChange - a.priceChange)
        .slice(0, 5),
      
      fallingPrices: itemsWithTrends
        .filter(item => item.priceChange < 0)
        .sort((a, b) => a.priceChange - b.priceChange)
        .slice(0, 5),
      
      mostTraded: itemsWithTrends
        .sort((a, b) => b.totalVolume - a.totalVolume)
        .slice(0, 5)
    };

    res.json({
      success: true,
      trends: trending,
      generatedAt: new Date().toISOString()
    });

  } catch (error) {
    console.error('Market trends error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching market trends'
    });
  }
});

// GET /api/market/category/:category - Get items by category
router.get('/category/:category', async (req, res) => {
  try {
    const { category } = req.params;

    // Connect to database if not connected
    if (!database.db) {
      await database.connect();
    }

    const sql = `
      SELECT * FROM market_data 
      WHERE item_category = ? COLLATE NOCASE
      ORDER BY item_name
    `;
    
    const items = await database.all(sql, [category]);
    
    if (items.length === 0) {
      return res.status(404).json({
        success: false,
        error: `No items found in category: ${category}`
      });
    }

    // Format the items
    const formattedItems = items.map(item => ({
      name: item.item_name,
      basePrice: parseFloat(item.base_price),
      currentPrice: parseFloat(item.current_price),
      priceChange: ((item.current_price - item.base_price) / item.base_price * 100).toFixed(1),
      totalBought: item.total_bought,
      totalSold: item.total_sold,
      weeklyBought: item.weekly_bought,
      weeklySold: item.weekly_sold,
      balanceFactor: item.balance_factor,
      lastUpdated: item.last_updated
    }));

    res.json({
      success: true,
      category: category,
      items: formattedItems,
      count: formattedItems.length
    });

  } catch (error) {
    console.error('Market category error:', error);
    res.status(500).json({
      success: false,
      error: 'Internal server error while fetching category data'
    });
  }
});

module.exports = router;
