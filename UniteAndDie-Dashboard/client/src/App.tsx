import React, { useState, useEffect } from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import MarketPage from './pages/MarketPage'
import JobsPage from './pages/JobsPage'
import Layout from './components/Layout'

interface Player {
  playerID: string
  uuid: string
  hasJob: boolean
}

function App() {
  const [player, setPlayer] = useState<Player | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    // Check if user is already logged in (from localStorage)
    const savedPlayer = localStorage.getItem('uniteanddie_player')
    if (savedPlayer) {
      try {
        const playerData = JSON.parse(savedPlayer)
        setPlayer(playerData)
      } catch (error) {
        console.error('Error parsing saved player data:', error)
        localStorage.removeItem('uniteanddie_player')
      }
    }
    setIsLoading(false)
  }, [])

  const handleLogin = (playerData: Player) => {
    setPlayer(playerData)
    localStorage.setItem('uniteanddie_player', JSON.stringify(playerData))
  }

  const handleLogout = () => {
    setPlayer(null)
    localStorage.removeItem('uniteanddie_player')
  }

  if (isLoading) {
    return (
      <div className="min-h-screen bg-gradient-minecraft flex items-center justify-center">
        <motion.div
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
          className="text-center"
        >
          <div className="loading-logo mb-6"></div>
          <h2 className="text-2xl font-bold text-white mb-2">Unite and Die</h2>
          <p className="text-gray-300">Initializing dashboard...</p>
        </motion.div>
      </div>
    )
  }

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-dark-900">
      <AnimatePresence mode="wait">
        {!player ? (
          <motion.div
            key="login"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.3 }}
          >
            <LoginPage onLogin={handleLogin} />
          </motion.div>
        ) : (
          <motion.div
            key="dashboard"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.3 }}
          >
            <Layout player={player} onLogout={handleLogout}>
              <Routes>
                <Route path="/" element={<Navigate to="/dashboard" replace />} />
                <Route 
                  path="/dashboard" 
                  element={<DashboardPage playerID={player.playerID} />} 
                />
                <Route 
                  path="/market" 
                  element={<MarketPage />} 
                />
                <Route 
                  path="/jobs" 
                  element={<JobsPage playerID={player.playerID} />} 
                />
                <Route path="*" element={<Navigate to="/dashboard" replace />} />
              </Routes>
            </Layout>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

export default App
