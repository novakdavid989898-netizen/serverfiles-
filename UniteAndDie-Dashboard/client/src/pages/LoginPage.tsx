import React, { useState } from 'react'
import { motion } from 'framer-motion'
import { LogIn, Gamepad2, Shield, TrendingUp, Users } from 'lucide-react'
import axios from 'axios'

interface LoginPageProps {
  onLogin: (player: { playerID: string; uuid: string; hasJob: boolean }) => void
}

const LoginPage: React.FC<LoginPageProps> = ({ onLogin }) => {
  const [playerID, setPlayerID] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    setIsLoading(true)

    try {
      const response = await axios.post('/api/auth/login', {
        playerID: playerID.toUpperCase()
      })

      if (response.data.success) {
        onLogin(response.data.player)
      } else {
        setError(response.data.error || 'Login failed')
      }
    } catch (err: any) {
      setError(err.response?.data?.error || 'Connection error. Please try again.')
    } finally {
      setIsLoading(false)
    }
  }

  const features = [
    {
      icon: Gamepad2,
      title: 'Player Stats',
      description: 'View your Dinero balance, job progress, and achievements'
    },
    {
      icon: TrendingUp,
      title: 'Market Data',
      description: 'Track item prices and market trends in real-time'
    },
    {
      icon: Shield,
      title: 'Job System',
      description: 'Monitor your job deliveries, streaks, and specialist status'
    },
    {
      icon: Users,
      title: 'Server Stats',
      description: 'See server-wide statistics and leaderboards'
    }
  ]

  return (
    <div className="min-h-screen bg-gradient-minecraft flex">
      {/* Left side - Hero section */}
      <div className="flex-1 flex items-center justify-center px-4 sm:px-6 lg:px-8">
        <motion.div
          initial={{ opacity: 0, x: -50 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.6 }}
          className="max-w-md w-full"
        >
          {/* Logo and title */}
          <div className="text-center mb-8">
            <motion.div
              initial={{ scale: 0 }}
              animate={{ scale: 1 }}
              transition={{ delay: 0.2, type: "spring", stiffness: 200 }}
              className="mx-auto w-20 h-20 bg-primary-600 rounded-2xl flex items-center justify-center mb-6 shadow-elegant"
            >
              <Gamepad2 className="w-10 h-10 text-white" />
            </motion.div>
            <h1 className="text-4xl font-bold text-white mb-2">
              Unite and Die
            </h1>
            <p className="text-xl text-gray-300">
              Player Dashboard
            </p>
          </div>

          {/* Login form */}
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.3, duration: 0.6 }}
            className="bg-white/10 backdrop-blur-md rounded-xl p-6 shadow-elegant border border-white/20"
          >
            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label htmlFor="playerID" className="block text-sm font-medium text-gray-200 mb-2">
                  Player ID
                </label>
                <input
                  id="playerID"
                  type="text"
                  value={playerID}
                  onChange={(e) => setPlayerID(e.target.value.toUpperCase())}
                  placeholder="Enter your 9-character ID"
                  maxLength={9}
                  className="w-full px-4 py-3 bg-white/20 border border-white/30 rounded-lg text-white placeholder-gray-300 focus:outline-none focus:ring-2 focus:ring-primary-400 focus:border-transparent transition-all duration-200"
                  required
                />
                <p className="mt-1 text-xs text-gray-400">
                  Use /playerid in-game to get your ID
                </p>
              </div>

              {error && (
                <motion.div
                  initial={{ opacity: 0, scale: 0.9 }}
                  animate={{ opacity: 1, scale: 1 }}
                  className="p-3 bg-danger-500/20 border border-danger-500/30 rounded-lg text-danger-200 text-sm"
                >
                  {error}
                </motion.div>
              )}

              <motion.button
                type="submit"
                disabled={isLoading || playerID.length !== 9}
                className="w-full flex items-center justify-center px-4 py-3 bg-primary-600 hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium rounded-lg transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-primary-400"
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.98 }}
              >
                {isLoading ? (
                  <div className="w-5 h-5 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                ) : (
                  <>
                    <LogIn className="w-5 h-5 mr-2" />
                    Access Dashboard
                  </>
                )}
              </motion.button>
            </form>
          </motion.div>

          {/* Help text */}
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.6 }}
            className="text-center mt-6"
          >
            <p className="text-gray-400 text-sm">
              Don't have a Player ID?{' '}
              <span className="text-primary-400 font-medium">
                Join the server and type /playerid
              </span>
            </p>
          </motion.div>
        </motion.div>
      </div>

      {/* Right side - Features */}
      <div className="hidden lg:flex flex-1 items-center justify-center px-8">
        <motion.div
          initial={{ opacity: 0, x: 50 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.6, delay: 0.3 }}
          className="max-w-lg"
        >
          <h2 className="text-3xl font-bold text-white mb-8">
            Your Gaming Hub
          </h2>
          
          <div className="space-y-6">
            {features.map((feature, index) => (
              <motion.div
                key={feature.title}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.5 + index * 0.1 }}
                className="flex items-start space-x-4"
              >
                <div className="flex-shrink-0 w-12 h-12 bg-white/10 rounded-lg flex items-center justify-center">
                  <feature.icon className="w-6 h-6 text-primary-400" />
                </div>
                <div>
                  <h3 className="text-lg font-semibold text-white mb-1">
                    {feature.title}
                  </h3>
                  <p className="text-gray-300">
                    {feature.description}
                  </p>
                </div>
              </motion.div>
            ))}
          </div>

          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 1 }}
            className="mt-8 p-4 bg-white/5 rounded-lg border border-white/10"
          >
            <p className="text-gray-300 text-sm">
              🎮 Connect from anywhere on the ZeroTier network
            </p>
            <p className="text-gray-400 text-xs mt-1">
              Access your stats at 172.22.5.219:3000
            </p>
          </motion.div>
        </motion.div>
      </div>
    </div>
  )
}

export default LoginPage
