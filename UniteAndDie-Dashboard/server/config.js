module.exports = {
  // Server Configuration
  port: process.env.PORT || 3001,
  host: '172.22.5.219',
  
  // Database Configuration
  dbPath: process.env.DB_PATH || '../plugins/UniteAndDie/dinero.db',
  
  // Client Configuration
  clientUrl: process.env.CLIENT_URL || 'http://172.22.5.219:3000',
  
  // Security
  corsOptions: {
    origin: ['http://172.22.5.219:3000', 'http://localhost:3000'],
    credentials: true
  },
  
  // Rate limiting
  rateLimit: {
    windowMs: 15 * 60 * 1000, // 15 minutes
    max: 100 // requests per window
  }
}
