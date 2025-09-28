import React, { useState, useEffect } from 'react'
import { motion } from 'framer-motion'
import { Coins, Briefcase, TrendingUp, Award, Clock, Target, Zap } from 'lucide-react'
import axios from 'axios'

interface DashboardPageProps {
  playerID: string
}

interface PlayerData {
  playerID: string
  uuid: string
  balance: number
  job: {
    hasJob: boolean
    jobType: string | null
    streakCount: number
    totalDeliveries: number
    lastDelivery: string | null
    nextDeliveryDue: string | null
    isDeliveryReady: boolean
    minutesUntilDelivery?: number
    deliveryStatus: string
    isSpecialist?: boolean
  }
}

interface PlayerStats {
  totalDinero: number
  totalJobs: number
  totalDeliveries: number
  currentStreak: number
  jobSuccessRate: number
  achievements: Array<{
    name: string
    description: string
    icon: string
    earned: boolean
  }>
}

const DashboardPage: React.FC<DashboardPageProps> = ({ playerID }) => {
  const [playerData, setPlayerData] = useState<PlayerData | null>(null)
  const [playerStats, setPlayerStats] = useState<PlayerStats | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    fetchPlayerData()
    fetchPlayerStats()
  }, [playerID])

  const fetchPlayerData = async () => {
    try {
      const response = await axios.get(`/api/players/${playerID}`)
      if (response.data.success) {
        setPlayerData(response.data.player)
      }
    } catch (err: any) {
      setError('Failed to load player data')
    }
  }

  const fetchPlayerStats = async () => {
    try {
      const response = await axios.get(`/api/players/${playerID}/stats`)
      if (response.data.success) {
        setPlayerStats(response.data.stats)
      }
    } catch (err: any) {
      console.error('Failed to load player stats')
    } finally {
      setIsLoading(false)
    }
  }

  if (isLoading) {
    return (
      <div className="flex items-center justify-center min-h-96">
        <motion.div
          animate={{ rotate: 360 }}
          transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
          className="w-8 h-8 border-2 border-primary-600 border-t-transparent rounded-full"
        />
      </div>
    )
  }

  if (error || !playerData) {
    return (
      <div className="text-center py-12">
        <p className="text-danger-600 dark:text-danger-400">{error || 'Failed to load data'}</p>
      </div>
    )
  }

  const formatTime = (minutes: number) => {
    if (minutes <= 0) return 'Ready!'
    const hours = Math.floor(minutes / 60)
    const mins = minutes % 60
    if (hours > 0) return `${hours}h ${mins}m`
    return `${mins}m`
  }

  return (
    <div className="space-y-6">
      {/* Welcome Section */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        className="card p-6"
      >
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
              Welcome back!
            </h1>
            <p className="text-gray-600 dark:text-gray-400 mt-1">
              Player ID: <span className="font-mono text-primary-600 dark:text-primary-400">{playerData.playerID}</span>
            </p>
          </div>
          <motion.div
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.2, type: "spring" }}
            className="w-16 h-16 bg-gradient-to-br from-primary-500 to-secondary-500 rounded-xl flex items-center justify-center"
          >
            <Coins className="w-8 h-8 text-white" />
          </motion.div>
        </div>
      </motion.div>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
          className="stat-card"
        >
          <div className="flex items-center justify-center w-12 h-12 bg-success-100 dark:bg-success-900/50 rounded-lg mb-4 mx-auto">
            <Coins className="w-6 h-6 text-success-600 dark:text-success-400" />
          </div>
          <div className="stat-value text-success-600 dark:text-success-400">
            {playerData.balance.toLocaleString()}
          </div>
          <div className="stat-label">Dinero Balance</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="stat-card"
        >
          <div className="flex items-center justify-center w-12 h-12 bg-primary-100 dark:bg-primary-900/50 rounded-lg mb-4 mx-auto">
            <Briefcase className="w-6 h-6 text-primary-600 dark:text-primary-400" />
          </div>
          <div className="stat-value text-primary-600 dark:text-primary-400">
            {playerData.job.totalDeliveries}
          </div>
          <div className="stat-label">Total Deliveries</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
          className="stat-card"
        >
          <div className="flex items-center justify-center w-12 h-12 bg-warning-100 dark:bg-warning-900/50 rounded-lg mb-4 mx-auto">
            <Zap className="w-6 h-6 text-warning-600 dark:text-warning-400" />
          </div>
          <div className="stat-value text-warning-600 dark:text-warning-400">
            {playerData.job.streakCount}
          </div>
          <div className="stat-label">Current Streak</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
          className="stat-card"
        >
          <div className="flex items-center justify-center w-12 h-12 bg-secondary-100 dark:bg-secondary-900/50 rounded-lg mb-4 mx-auto">
            <TrendingUp className="w-6 h-6 text-secondary-600 dark:text-secondary-400" />
          </div>
          <div className="stat-value text-secondary-600 dark:text-secondary-400">
            {playerStats?.jobSuccessRate || 0}%
          </div>
          <div className="stat-label">Success Rate</div>
        </motion.div>
      </div>

      {/* Job Status */}
      {playerData.job.hasJob && (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.5 }}
          className="card p-6"
        >
          <div className="flex items-center justify-between mb-6">
            <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100">
              Current Job: {playerData.job.jobType?.charAt(0).toUpperCase()}{playerData.job.jobType?.slice(1)}
            </h2>
            {playerData.job.isSpecialist && (
              <div className="badge-warning flex items-center">
                <Award className="w-4 h-4 mr-1" />
                Specialist
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="space-y-4">
              <div className="flex items-center">
                <Target className="w-5 h-5 text-gray-500 mr-3" />
                <div>
                  <div className="text-sm text-gray-600 dark:text-gray-400">Delivery Status</div>
                  <div className={`font-semibold ${
                    playerData.job.isDeliveryReady 
                      ? 'text-success-600 dark:text-success-400' 
                      : 'text-warning-600 dark:text-warning-400'
                  }`}>
                    {playerData.job.isDeliveryReady ? 'Ready to deliver!' : 'In progress'}
                  </div>
                </div>
              </div>

              <div className="flex items-center">
                <Clock className="w-5 h-5 text-gray-500 mr-3" />
                <div>
                  <div className="text-sm text-gray-600 dark:text-gray-400">Time Until Delivery</div>
                  <div className="font-semibold text-gray-900 dark:text-gray-100">
                    {playerData.job.isDeliveryReady 
                      ? 'Ready!' 
                      : formatTime(playerData.job.minutesUntilDelivery || 0)
                    }
                  </div>
                </div>
              </div>
            </div>

            <div className="space-y-4">
              <div className="text-center p-4 bg-gray-50 dark:bg-dark-700 rounded-lg">
                <div className="text-2xl font-bold text-primary-600 dark:text-primary-400">
                  {playerData.job.streakCount}
                </div>
                <div className="text-sm text-gray-600 dark:text-gray-400">
                  Delivery Streak
                </div>
              </div>

              {playerData.job.streakCount >= 5 && (
                <div className="text-center p-3 bg-gradient-to-r from-warning-500 to-warning-600 rounded-lg text-white">
                  <div className="flex items-center justify-center mb-1">
                    <Award className="w-4 h-4 mr-1" />
                    <span className="font-semibold">Specialist Perks Active!</span>
                  </div>
                  <div className="text-xs opacity-90">
                    Enhanced rewards for your job type
                  </div>
                </div>
              )}
            </div>
          </div>
        </motion.div>
      )}

      {/* Achievements */}
      {playerStats?.achievements && playerStats.achievements.length > 0 && (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.6 }}
          className="card p-6"
        >
          <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-4">
            Achievements
          </h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {playerStats.achievements.map((achievement, index) => (
              <motion.div
                key={achievement.name}
                initial={{ opacity: 0, scale: 0.9 }}
                animate={{ opacity: 1, scale: 1 }}
                transition={{ delay: 0.7 + index * 0.1 }}
                className="flex items-center p-4 bg-gray-50 dark:bg-dark-700 rounded-lg"
              >
                <div className="text-2xl mr-4">{achievement.icon}</div>
                <div>
                  <div className="font-semibold text-gray-900 dark:text-gray-100">
                    {achievement.name}
                  </div>
                  <div className="text-sm text-gray-600 dark:text-gray-400">
                    {achievement.description}
                  </div>
                </div>
              </motion.div>
            ))}
          </div>
        </motion.div>
      )}

      {/* Quick Actions */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.8 }}
        className="card p-6"
      >
        <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-4">
          Quick Tips
        </h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 bg-primary-50 dark:bg-primary-900/20 rounded-lg border border-primary-200 dark:border-primary-800">
            <h3 className="font-semibold text-primary-900 dark:text-primary-100 mb-2">
              💰 Earn More Dinero
            </h3>
            <p className="text-sm text-primary-800 dark:text-primary-200">
              Complete job deliveries on time to build your streak and unlock specialist perks!
            </p>
          </div>
          <div className="p-4 bg-success-50 dark:bg-success-900/20 rounded-lg border border-success-200 dark:border-success-800">
            <h3 className="font-semibold text-success-900 dark:text-success-100 mb-2">
              📈 Market Trading
            </h3>
            <p className="text-sm text-success-800 dark:text-success-200">
              Check the market page to see which items are trending up in price for maximum profit!
            </p>
          </div>
        </div>
      </motion.div>
    </div>
  )
}

export default DashboardPage
