import React from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import { motion } from 'framer-motion'
import { 
  LayoutDashboard, 
  TrendingUp, 
  Briefcase, 
  LogOut,
  Gamepad2
} from 'lucide-react'

interface LayoutProps {
  children: React.ReactNode
  player: {
    playerID: string
    uuid: string
    hasJob: boolean
  }
  onLogout: () => void
}

const Layout: React.FC<LayoutProps> = ({ children, player, onLogout }) => {
  const location = useLocation()

  const navigationItems = [
    {
      name: 'Dashboard',
      path: '/dashboard',
      icon: LayoutDashboard
    },
    {
      name: 'Market',
      path: '/market',
      icon: TrendingUp
    },
    {
      name: 'Jobs',
      path: '/jobs',
      icon: Briefcase
    }
  ]

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-dark-900">
      {/* Navigation Header */}
      <header className="bg-white dark:bg-dark-800 border-b border-gray-200 dark:border-dark-700">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-between items-center h-16">
            {/* Logo and Navigation */}
            <div className="flex items-center">
              <motion.div
                whileHover={{ scale: 1.05 }}
                className="flex items-center mr-8"
              >
                <div className="w-8 h-8 bg-primary-600 rounded-lg flex items-center justify-center mr-3">
                  <Gamepad2 className="w-5 h-5 text-white" />
                </div>
                <h1 className="text-xl font-bold text-gray-900 dark:text-gray-100">
                  Unite and Die
                </h1>
              </motion.div>

              {/* Navigation Links */}
              <nav className="hidden md:flex space-x-8">
                {navigationItems.map((item) => {
                  const isActive = location.pathname === item.path
                  return (
                    <NavLink
                      key={item.name}
                      to={item.path}
                      className={`nav-link ${isActive ? 'active' : ''}`}
                    >
                      <item.icon className="w-4 h-4 mr-2" />
                      {item.name}
                    </NavLink>
                  )
                })}
              </nav>
            </div>

            {/* User Info and Logout */}
            <div className="flex items-center space-x-4">
              <div className="hidden sm:flex items-center space-x-3">
                <div className="text-right">
                  <div className="text-sm font-medium text-gray-900 dark:text-gray-100">
                    Player ID
                  </div>
                  <div className="text-xs text-gray-500 dark:text-gray-400 font-mono">
                    {player.playerID}
                  </div>
                </div>
                <div className="w-8 h-8 bg-gradient-to-br from-primary-500 to-secondary-500 rounded-full flex items-center justify-center">
                  <span className="text-white text-sm font-semibold">
                    {player.playerID.charAt(0)}
                  </span>
                </div>
              </div>

              <motion.button
                onClick={onLogout}
                whileHover={{ scale: 1.05 }}
                whileTap={{ scale: 0.95 }}
                className="p-2 text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200 hover:bg-gray-100 dark:hover:bg-dark-700 rounded-lg transition-colors"
                title="Logout"
              >
                <LogOut className="w-5 h-5" />
              </motion.button>
            </div>
          </div>
        </div>

        {/* Mobile Navigation */}
        <div className="md:hidden border-t border-gray-200 dark:border-dark-700">
          <div className="px-4 py-3 space-y-1">
            {navigationItems.map((item) => {
              const isActive = location.pathname === item.path
              return (
                <NavLink
                  key={item.name}
                  to={item.path}
                  className={`nav-link w-full ${isActive ? 'active' : ''}`}
                >
                  <item.icon className="w-4 h-4 mr-2" />
                  {item.name}
                </NavLink>
              )
            })}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.3 }}
        >
          {children}
        </motion.div>
      </main>

      {/* Footer */}
      <footer className="bg-white dark:bg-dark-800 border-t border-gray-200 dark:border-dark-700 mt-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <div className="text-center text-sm text-gray-500 dark:text-gray-400">
            <p>
              © 2025 Unite and Die Minecraft Server • 
              <span className="ml-2">Connected to 172.22.5.219</span>
            </p>
          </div>
        </div>
      </footer>
    </div>
  )
}

export default Layout
