import React, { useState, useEffect } from 'react'
import { motion } from 'framer-motion'
import { TrendingUp, TrendingDown, Minus, ShoppingCart, DollarSign } from 'lucide-react'
import axios from 'axios'

interface MarketItem {
  name: string
  basePrice: number
  currentPrice: number
  priceChange: number
  trend: 'rising' | 'falling' | 'stable'
  totalBought: number
  totalSold: number
  weeklyBought: number
  weeklySold: number
}

interface MarketData {
  stats: {
    totalItems: number
    categories: number
    averagePrice: string
    totalTransactions: number
  }
  categories: Record<string, MarketItem[]>
}

const MarketPage: React.FC = () => {
  const [marketData, setMarketData] = useState<MarketData | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [selectedCategory, setSelectedCategory] = useState<string>('all')

  useEffect(() => {
    fetchMarketData()
  }, [])

  const fetchMarketData = async () => {
    try {
      const response = await axios.get('/api/market')
      if (response.data.success) {
        setMarketData(response.data.market)
      }
    } catch (err) {
      console.error('Failed to load market data')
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

  if (!marketData) {
    return (
      <div className="text-center py-12">
        <p className="text-danger-600 dark:text-danger-400">Failed to load market data</p>
      </div>
    )
  }

  const categories = Object.keys(marketData.categories)
  const displayItems = selectedCategory === 'all' 
    ? Object.values(marketData.categories).flat()
    : marketData.categories[selectedCategory] || []

  const getTrendIcon = (trend: string) => {
    switch (trend) {
      case 'rising': return <TrendingUp className="w-4 h-4 text-success-500" />
      case 'falling': return <TrendingDown className="w-4 h-4 text-danger-500" />
      default: return <Minus className="w-4 h-4 text-gray-500" />
    }
  }

  const getTrendColor = (trend: string) => {
    switch (trend) {
      case 'rising': return 'text-success-600 dark:text-success-400'
      case 'falling': return 'text-danger-600 dark:text-danger-400'
      default: return 'text-gray-600 dark:text-gray-400'
    }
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
              Market Overview
            </h1>
            <p className="text-gray-600 dark:text-gray-400 mt-1">
              Real-time item prices and market trends
            </p>
          </div>
          <div className="w-16 h-16 bg-gradient-to-br from-success-500 to-primary-500 rounded-xl flex items-center justify-center">
            <ShoppingCart className="w-8 h-8 text-white" />
          </div>
        </div>
      </motion.div>

      {/* Market Stats */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
          className="stat-card"
        >
          <div className="stat-value text-primary-600 dark:text-primary-400">
            {marketData.stats.totalItems}
          </div>
          <div className="stat-label">Total Items</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="stat-card"
        >
          <div className="stat-value text-secondary-600 dark:text-secondary-400">
            {marketData.stats.categories}
          </div>
          <div className="stat-label">Categories</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
          className="stat-card"
        >
          <div className="stat-value text-success-600 dark:text-success-400">
            {marketData.stats.averagePrice}
          </div>
          <div className="stat-label">Avg Price</div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.4 }}
          className="stat-card"
        >
          <div className="stat-value text-warning-600 dark:text-warning-400">
            {marketData.stats.totalTransactions.toLocaleString()}
          </div>
          <div className="stat-label">Transactions</div>
        </motion.div>
      </div>

      {/* Category Filter */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.5 }}
        className="card p-4"
      >
        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => setSelectedCategory('all')}
            className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
              selectedCategory === 'all'
                ? 'bg-primary-600 text-white'
                : 'bg-gray-100 dark:bg-dark-700 text-gray-700 dark:text-gray-300 hover:bg-gray-200 dark:hover:bg-dark-600'
            }`}
          >
            All Items
          </button>
          {categories.map((category) => (
            <button
              key={category}
              onClick={() => setSelectedCategory(category)}
              className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors capitalize ${
                selectedCategory === category
                  ? 'bg-primary-600 text-white'
                  : 'bg-gray-100 dark:bg-dark-700 text-gray-700 dark:text-gray-300 hover:bg-gray-200 dark:hover:bg-dark-600'
              }`}
            >
              {category}
            </button>
          ))}
        </div>
      </motion.div>

      {/* Items List */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.6 }}
        className="card p-6"
      >
        <h2 className="text-xl font-semibold text-gray-900 dark:text-gray-100 mb-4">
          {selectedCategory === 'all' ? 'All Items' : `${selectedCategory.charAt(0).toUpperCase()}${selectedCategory.slice(1)} Items`}
        </h2>
        
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead>
              <tr className="border-b border-gray-200 dark:border-dark-700">
                <th className="text-left py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Item</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Base Price</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Current Price</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Change</th>
                <th className="text-center py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Trend</th>
                <th className="text-right py-3 px-4 font-medium text-gray-700 dark:text-gray-300">Volume</th>
              </tr>
            </thead>
            <tbody>
              {displayItems.map((item, index) => (
                <motion.tr
                  key={item.name}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: 0.7 + index * 0.05 }}
                  className="border-b border-gray-100 dark:border-dark-700 hover:bg-gray-50 dark:hover:bg-dark-700"
                >
                  <td className="py-3 px-4 font-medium text-gray-900 dark:text-gray-100 capitalize">
                    {item.name.replace(/_/g, ' ')}
                  </td>
                  <td className="py-3 px-4 text-right text-gray-600 dark:text-gray-400">
                    {item.basePrice.toFixed(1)} Dinero
                  </td>
                  <td className="py-3 px-4 text-right font-semibold text-gray-900 dark:text-gray-100">
                    {item.currentPrice.toFixed(1)} Dinero
                  </td>
                  <td className={`py-3 px-4 text-right font-medium ${getTrendColor(item.trend)}`}>
                    {item.priceChange > 0 ? '+' : ''}{item.priceChange}%
                  </td>
                  <td className="py-3 px-4 text-center">
                    {getTrendIcon(item.trend)}
                  </td>
                  <td className="py-3 px-4 text-right text-gray-600 dark:text-gray-400">
                    {(item.totalBought + item.totalSold).toLocaleString()}
                  </td>
                </motion.tr>
              ))}
            </tbody>
          </table>
        </div>
      </motion.div>
    </div>
  )
}

export default MarketPage
