import React, { useState, useEffect } from 'react'
import { motion } from 'framer-motion'
import { Briefcase, Users, MapPin, Trophy, Clock } from 'lucide-react'
import axios from 'axios'

interface JobsPageProps {
  playerID: string
}

interface JobDefinition {
  jobType: string
  displayName: string
  requiredItem: string
  requiredAmount: number
  payment: number
  description: string
  npcCount: number
}

interface JobNPC {
  uuid: string
  jobType: string
  name: string
  location: {
    world: string
    x: number
    y: number
    z: number
  }
  spawnTime: string
}

interface JobsData {
  definitions: JobDefinition[]
  serverStats: {
    totalJobTypes: number
    activeJobMasters: number
    playersWithJobs: number
  }
  npcs: JobNPC[]
}

const JobsPage: React.FC<JobsPageProps> = ({ playerID }) => {
  const [jobsData, setJobsData] = useState<JobsData | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    fetchJobsData()
  }, [])

  const fetchJobsData = async () => {
    try {
      const response = await axios.get('/api/jobs')
      if (response.data.success) {
        setJobsData(response.data.jobs)
      }
    } catch (err) {
      console.error('Failed to load jobs data')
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

  if (!jobsData) {
    return (
      <div className="text-center py-12">
        <p className="text-danger-600 dark:text-danger-400">Failed to load jobs data</p>
      </div>
    )
  }

  const getJobIcon = (jobType: string) => {
    const icons: Record<string, string> = {
      fisherman: '🎣',
      miner: '⛏️',
      farmer: '🌾',
      hunter: '🏹',
      builder: '🔨'
    }
    return icons[jobType] || '💼'
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        className="card p-6"
      >
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
              Job System
            </h1>
            <p className="text-gray-600 dark:text-gray-400 mt-1">
              Available jobs and server statistics
            </p>
          </div>
          <div className="w-16 h-16 bg-gradient-to-br from-primary-500 to-warning-500 rounded-xl flex items-center justify-center">
            <Briefcase className="w-8 h-8 text-white" />
          </div>
        </div>
      </motion.div>

      {/* Server Stats */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
          className="stat-card"
        >
          <div className="stat-value text-primary-600 dark:text-primary-400">
            {jobsData.serverStats.totalJobTypes}
          </div>
          <div className="stat-label">Available Jobs</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="stat-card"
        >
          <div className="stat-value text-success-600 dark:text-success-400">
            {jobsData.serverStats.activeJobMasters}
          </div>
          <div className="stat-label">Job Masters</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
          className="stat-card"
        >
          <div className="stat-value text-warning-600 dark:text-warning-400">
            {jobsData.serverStats.playersWithJobs}
          </div>
          <div className="stat-label">Active Workers</div>
        </motion.div>
      </div>

      {/* Available Jobs */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.4 }}
        className="card p-6"
      >
        <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-6">
          Available Jobs
        </h2>
        
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {jobsData.definitions.map((job, index) => (
            <motion.div
              key={job.jobType}
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ delay: 0.5 + index * 0.1 }}
              className="bg-gray-50 dark:bg-dark-700 rounded-lg p-4 border border-gray-200 dark:border-dark-600"
            >
              <div className="flex items-center mb-3">
                <div className="text-2xl mr-3">
                  {getJobIcon(job.jobType)}
                </div>
                <div>
                  <h3 className="font-semibold text-gray-900 dark:text-gray-100">
                    {job.displayName}
                  </h3>
                  <div className="text-sm text-gray-600 dark:text-gray-400">
                    {job.npcCount} NPCs available
                  </div>
                </div>
              </div>

              <p className="text-sm text-gray-700 dark:text-gray-300 mb-4">
                {job.description}
              </p>

              <div className="space-y-2 text-sm">
                <div className="flex justify-between">
                  <span className="text-gray-600 dark:text-gray-400">Required:</span>
                  <span className="font-medium text-gray-900 dark:text-gray-100">
                    {job.requiredAmount}x {job.requiredItem.replace(/_/g, ' ')}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="text-gray-600 dark:text-gray-400">Payment:</span>
                  <span className="font-semibold text-success-600 dark:text-success-400">
                    {job.payment} Dinero
                  </span>
                </div>
              </div>
            </motion.div>
          ))}
        </div>
      </motion.div>

      {/* Job Masters Locations */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.8 }}
        className="card p-6"
      >
        <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-6 flex items-center">
          <MapPin className="w-5 h-5 mr-2" />
          Job Master Locations
        </h2>
        
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead>
              <tr className="border-b border-gray-200 dark:border-dark-700">
                <th className="text-left py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Job Master</th>
                <th className="text-left py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Job Type</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Location</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Spawn Time</th>
              </tr>
            </thead>
            <tbody>
              {jobsData.npcs.map((npc, index) => (
                <motion.tr
                  key={npc.uuid}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.9 + index * 0.05 }}
                  className="border-b border-gray-100 dark:border-dark-700 hover:bg-gray-50 dark:hover:bg-dark-700"
                >
                  <td className="py-3 px-4 font-medium text-gray-900 dark:text-gray-100">
                    <div className="flex items-center">
                      <span className="text-xl mr-2">{getJobIcon(npc.jobType)}</span>
                      {npc.name.replace(/§[a-f0-9]/g, '')}
                    </div>
                  </td>
                  <td className="py-3 px-4 text-gray-700 dark:text-gray-300 capitalize">
                    {npc.jobType}
                  </td>
                  <td className="py-3 px-4 text-right font-mono text-sm text-gray-600 dark:text-gray-400">
                    {npc.location.x}, {npc.location.y}, {npc.location.z}
                  </td>
                  <td className="py-3 px-4 text-right text-gray-600 dark:text-gray-400">
                    {new Date(npc.spawnTime).toLocaleDateString()}
                  </td>
                </motion.tr>
              ))}
            </tbody>
          </table>
        </div>
      </motion.div>

      {/* Job Tips */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 1 }}
        className="card p-6"
      >
        <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-4">
          💡 Job Tips
        </h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 bg-primary-50 dark:bg-primary-900/20 rounded-lg">
            <h3 className="font-semibold text-primary-900 dark:text-primary-100 mb-2 flex items-center">
              <Trophy className="w-4 h-4 mr-2" />
              Specialist Perks
            </h3>
            <p className="text-sm text-primary-800 dark:text-primary-200">
              Achieve 5+ consecutive deliveries to unlock specialist perks for bonus rewards!
            </p>
          </div>
          <div className="p-4 bg-success-50 dark:bg-success-900/20 rounded-lg">
            <h3 className="font-semibold text-success-900 dark:text-success-100 mb-2 flex items-center">
              <Clock className="w-4 h-4 mr-2" />
              Delivery Timing
            </h3>
            <p className="text-sm text-success-800 dark:text-success-200">
              Deliveries are due every 20 minutes. Plan ahead and maintain your streak!
            </p>
          </div>
        </div>
      </motion.div>
    </div>
  )
}

export default JobsPage
