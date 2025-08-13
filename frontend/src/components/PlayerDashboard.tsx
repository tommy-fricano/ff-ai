'use client'

import { useState } from 'react'
import { PlayerTable } from './PlayerTable'
import { PlayerAnalyticsModal } from './PlayerAnalyticsModal'
import { PlayerFilters } from './PlayerFilters'
import { PlayerSort } from './PlayerSort'
import { Input } from './ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from './ui/select'
import { Search, AlertCircle, Loader2, Wifi, WifiOff, RefreshCw } from 'lucide-react'
import { usePlayers, useApiHealth } from '@/hooks/useApi'
import type { PlayerFilter, PlayerSort as PlayerSortType } from '@/types/player'

// Modern API Status Component
function ApiStatus({ isHealthy, checking }: { isHealthy: boolean; checking: boolean }) {
  if (checking) {
    return (
      <div className="glass rounded-2xl p-4 border border-ff-blue/20">
        <div className="flex items-center gap-3">
          <Loader2 className="h-5 w-5 animate-spin text-ff-blue" />
          <div>
            <p className="text-ff-text font-medium">Connecting to API</p>
            <p className="text-ff-text-secondary text-sm">Establishing connection...</p>
          </div>
        </div>
      </div>
    )
  }

  if (!isHealthy) {
    return (
      <div className="glass rounded-2xl p-4 border border-ff-red/20 bg-ff-red/5">
        <div className="flex items-center gap-3">
          <WifiOff className="h-5 w-5 text-ff-red" />
          <div className="flex-1">
            <p className="text-ff-text font-medium">API Connection Lost</p>
            <p className="text-ff-text-secondary text-sm">Backend server is not responding</p>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="glass rounded-2xl p-4 border border-ff-emerald/20 bg-ff-emerald/5">
      <div className="flex items-center gap-3">
        <Wifi className="h-5 w-5 text-ff-emerald" />
        <div>
          <p className="text-ff-text font-medium">Connected</p>
          <p className="text-ff-text-secondary text-sm">Real-time ESPN data</p>
        </div>
      </div>
    </div>
  )
}

export function PlayerDashboard() {
  const [searchTerm, setSearchTerm] = useState('')
  const [filters, setFilters] = useState<PlayerFilter>({})
  const [sort, setSort] = useState<PlayerSortType>({ field: 'currentEloRating', direction: 'desc' })
  const [season, setSeason] = useState<'current' | '2023' | 'alltime'>('current')
  const [selectedPlayer, setSelectedPlayer] = useState<any>(null)
  const [isModalOpen, setIsModalOpen] = useState(false)

  const handlePlayerClick = (player: any) => {
    setSelectedPlayer(player)
    setIsModalOpen(true)
  }

  const handleModalClose = () => {
    setIsModalOpen(false)
    setSelectedPlayer(null)
  }
  
  // Use real API data
  const { isHealthy, checking } = useApiHealth()
  const { players, loading, error, totalElements, refetch } = usePlayers({
    filters,
    sort,
    search: searchTerm,
    season,
    size: 50 // Load more players at once
  })

  return (
    <div className="space-y-8 animate-fade-in">
      {/* API Status */}
      <ApiStatus isHealthy={isHealthy} checking={checking} />
      
      {/* Controls Panel */}
      <div className="glass rounded-2xl p-6">
        {/* Header */}
        <div className="flex items-center justify-between mb-6">
          <div className="flex items-center gap-3">
            <h2 className="text-2xl font-bold gradient-text-blue">Player Analytics</h2>
            {loading && <Loader2 className="h-6 w-6 animate-spin text-ff-blue" />}
          </div>
          {!loading && totalElements > 0 && (
            <div className="glass rounded-xl px-4 py-2">
              <span className="text-ff-text font-semibold">{totalElements}</span>
              <span className="text-ff-text-secondary text-sm ml-1">players</span>
            </div>
          )}
        </div>

        {/* Season Dropdown */}
        <div className="mb-6">
          <div className="flex items-center gap-3 mb-2">
            <h3 className="text-sm font-medium text-ff-text-secondary">ELO Period</h3>
          </div>
          <Select 
            value={season} 
            onValueChange={(value: 'current' | '2023' | 'alltime') => setSeason(value)}
            disabled={!isHealthy}
          >
            <SelectTrigger className="w-48 h-10 glass border-white/20 bg-white/5 text-ff-text focus:border-ff-blue focus:ring-ff-blue/20 rounded-xl">
              <SelectValue placeholder="Select ELO period" />
            </SelectTrigger>
            <SelectContent className="glass border-white/20 bg-ff-surface/95 backdrop-blur-xl rounded-xl">
              <SelectItem 
                value="current" 
                className="text-ff-text hover:bg-ff-blue/10 focus:bg-ff-blue/10 rounded-lg"
              >
                2024 Season
              </SelectItem>
              <SelectItem 
                value="2023" 
                className="text-ff-text hover:bg-ff-blue/10 focus:bg-ff-blue/10 rounded-lg"
              >
                2023 Season
              </SelectItem>
              <SelectItem 
                value="alltime" 
                className="text-ff-text hover:bg-ff-blue/10 focus:bg-ff-blue/10 rounded-lg"
              >
                All Time
              </SelectItem>
            </SelectContent>
          </Select>
        </div>

        {/* Search Bar */}
        <div className="relative mb-6">
          <Search className="absolute left-4 top-1/2 transform -translate-y-1/2 h-5 w-5 text-ff-text-secondary" />
          <Input
            placeholder="Search for players by name..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="pl-12 h-12 text-lg glass border-white/20 bg-white/5 text-ff-text placeholder:text-ff-text-secondary focus:border-ff-blue focus:ring-ff-blue/20 rounded-xl"
            disabled={!isHealthy}
          />
        </div>
        
        {/* Filters and Sort */}
        <div className="flex flex-col lg:flex-row gap-4">
          <div className="flex-1">
            <PlayerFilters 
              filters={filters} 
              onFiltersChange={setFilters}
              disabled={!isHealthy}
            />
          </div>
          <div className="lg:w-80">
            <PlayerSort 
              sort={sort} 
              onSortChange={setSort}
              disabled={!isHealthy}
            />
          </div>
        </div>

        {/* Error State */}
        {error && (
          <div className="mt-6 glass rounded-xl p-4 border border-ff-red/20 bg-ff-red/5">
            <div className="flex items-start gap-3">
              <AlertCircle className="h-5 w-5 text-ff-red mt-0.5" />
              <div className="flex-1">
                <p className="text-ff-text font-medium">Error loading players</p>
                <p className="text-ff-text-secondary text-sm mt-1">{error}</p>
                <button 
                  onClick={refetch}
                  className="mt-2 inline-flex items-center gap-2 text-ff-blue hover:text-ff-blue/80 transition-colors font-medium"
                >
                  <RefreshCw className="h-4 w-4" />
                  Try again
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Loading State */}
      {loading && (
        <div className="glass rounded-2xl p-12 text-center">
          <div className="flex flex-col items-center gap-4">
            <div className="relative">
              <Loader2 className="h-12 w-12 animate-spin text-ff-blue" />
              <div className="absolute inset-0 h-12 w-12 rounded-full border-2 border-ff-blue/20 animate-pulse" />
            </div>
            <div>
              <p className="text-ff-text font-medium text-lg">Loading players...</p>
              <p className="text-ff-text-secondary">Fetching latest ESPN data</p>
            </div>
          </div>
        </div>
      )}

      {/* Players Table */}
      {!loading && !error && players.length > 0 && (
        <div className="animate-fade-in">
          <PlayerTable 
            players={players} 
            loading={loading}
            onPlayerClick={handlePlayerClick}
          />
        </div>
      )}

      {/* Empty State */}
      {!loading && !error && players.length === 0 && (
        <div className="glass rounded-2xl p-12 text-center">
          <div className="max-w-md mx-auto">
            <Search className="h-16 w-16 text-ff-text-secondary mx-auto mb-4 opacity-50" />
            <h3 className="text-xl font-semibold text-ff-text mb-2">
              {totalElements === 0 ? "No Player Data Available" : "No Players Found"}
            </h3>
            <p className="text-ff-text-secondary mb-4">
              {totalElements === 0 
                ? "No players have been loaded from ESPN yet. The backend needs to ingest player data first." 
                : "Try adjusting your search criteria or filters to find players."
              }
            </p>
            {totalElements === 0 && (
              <div className="glass rounded-xl p-4 bg-ff-blue/5 border border-ff-blue/20">
                <p className="text-sm text-ff-text-secondary">
                  💡 Use the development API endpoints to load ESPN player data into the system
                </p>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Player Analytics Modal */}
      <PlayerAnalyticsModal
        player={selectedPlayer}
        isOpen={isModalOpen}
        onClose={handleModalClose}
      />
    </div>
  )
}