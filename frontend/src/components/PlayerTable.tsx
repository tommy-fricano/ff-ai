'use client'

import { useState } from 'react'
import { formatEloRating, getPositionColor, getEloTier, getEloColorClass } from '@/lib/utils'
import type { Player } from '@/types/player'
import { TrendingUp, TrendingDown, Minus, Star, ChevronRight } from 'lucide-react'

interface PlayerTableProps {
  players: Player[]
  loading?: boolean
  onPlayerClick: (player: Player) => void
}

export function PlayerTable({ players, loading = false, onPlayerClick }: PlayerTableProps) {
  const [hoveredRow, setHoveredRow] = useState<number | null>(null)

  // Get tier badge styling
  const getTierBadgeStyle = (rating: number) => {
    if (rating >= 1800) return 'bg-ff-emerald/20 text-ff-emerald border-ff-emerald/30'
    if (rating >= 1650) return 'bg-ff-blue/20 text-ff-blue border-ff-blue/30'
    if (rating >= 1500) return 'bg-ff-purple/20 text-ff-purple border-ff-purple/30'
    if (rating >= 1350) return 'bg-ff-amber/20 text-ff-amber border-ff-amber/30'
    return 'bg-white/10 text-ff-text-secondary border-white/20'
  }

  const getPositionGradient = (position: string) => {
    switch (position) {
      case 'QB': return 'from-ff-blue to-ff-purple'
      case 'RB': return 'from-ff-emerald to-ff-blue'
      case 'WR': return 'from-ff-purple to-ff-blue'
      case 'TE': return 'from-ff-amber to-ff-emerald'
      case 'K': return 'from-ff-red to-ff-amber'
      case 'DST': return 'from-ff-purple to-ff-red'
      default: return 'from-ff-blue to-ff-purple'
    }
  }

  const getEloColor = (rating: number) => {
    if (rating >= 1800) return 'text-ff-emerald'      // Elite tier (1800+)
    if (rating >= 1650) return 'text-ff-blue'        // High tier (1650-1799)
    if (rating >= 1500) return 'text-ff-purple'      // Mid tier (1500-1649)
    if (rating >= 1350) return 'text-ff-amber'       // Low tier (1350-1499)
    return 'text-ff-text-secondary'                  // Below average (<1350)
  }

  const getTrendIndicator = (player: Player) => {
    // Calculate trend based on current vs peak ELO with realistic thresholds for new ranges
    const trend = player.currentEloRating / player.peakEloRating
    const eloDiff = player.currentEloRating - player.peakEloRating
    
    // For players at or near peak ELO (within 25 points)
    if (Math.abs(eloDiff) <= 25 || trend > 0.97) {
      return <TrendingUp className="h-4 w-4 text-ff-emerald" />
    } 
    // For players significantly below peak (50+ ELO difference or <90% of peak)
    else if (eloDiff < -50 || trend < 0.90) {
      return <TrendingDown className="h-4 w-4 text-ff-red" />
    }
    // Stable/moderate decline
    return <Minus className="h-4 w-4 text-ff-text-secondary" />
  }

  if (loading) {
    return (
      <div className="glass rounded-2xl p-6">
        <div className="space-y-4">
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="animate-pulse">
              <div className="h-12 bg-white/10 rounded-xl" />
            </div>
          ))}
        </div>
      </div>
    )
  }

  return (
    <div className="glass rounded-2xl overflow-hidden">
      {/* Table Header */}
      <div className="bg-gradient-to-r from-ff-blue/20 to-ff-purple/20 px-6 py-4 border-b border-white/10">
        <div className="grid grid-cols-12 gap-4 text-sm font-semibold text-ff-text-secondary uppercase tracking-wide">
          <div className="col-span-4">Player</div>
          <div className="col-span-2 text-center">Position</div>
          <div className="col-span-2 text-center">ELO Rating</div>
          <div className="col-span-2 text-center">Peak ELO</div>
          <div className="col-span-1 text-center">Trend</div>
          <div className="col-span-1 text-center">Details</div>
        </div>
      </div>

      {/* Table Body */}
      <div className="divide-y divide-white/5">
        {players.map((player, index) => (
          <div
            key={player.id}
            className={`
              grid grid-cols-12 gap-4 p-4 cursor-pointer transition-all duration-300 group
              ${hoveredRow === index ? 'bg-white/5 shadow-lg' : 'hover:bg-white/2'}
            `}
            onMouseEnter={() => setHoveredRow(index)}
            onMouseLeave={() => setHoveredRow(null)}
            onClick={() => onPlayerClick(player)}
          >
            {/* Player Info */}
            <div className="col-span-4 flex items-center gap-3">
              <div className="flex-1">
                <div className="flex items-center gap-2">
                  <h3 className="font-bold text-ff-text group-hover:gradient-text-blue transition-all duration-300">
                    {player.name}
                  </h3>
                  {player.currentEloRating >= 1750 && (
                    <Star className="h-4 w-4 text-ff-amber animate-pulse" />
                  )}
                  <div className={`px-2 py-0.5 rounded text-xs font-medium border ${getTierBadgeStyle(player.currentEloRating)}`}>
                    {getEloTier(player.currentEloRating)}
                  </div>
                </div>
                <p className="text-sm text-ff-text-secondary">
                  {player.team?.city} {player.team?.name} • #{player.jerseyNumber}
                </p>
              </div>
            </div>

            {/* Position */}
            <div className="col-span-2 flex justify-center items-center">
              <div className={`px-3 py-1 rounded-full bg-gradient-to-r ${getPositionGradient(player.position)} text-white text-sm font-bold shadow-lg`}>
                {player.position}
              </div>
            </div>

            {/* Current ELO */}
            <div className="col-span-2 flex flex-col items-center justify-center">
              <span className={`text-lg font-bold ${getEloColorClass(player.currentEloRating)}`}>
                {formatEloRating(player.currentEloRating)}
              </span>
              <span className="text-xs text-ff-text-secondary font-medium">
                {getEloTier(player.currentEloRating)} Tier
              </span>
              {/* ELO Progress Bar */}
              <div className="w-full bg-ff-card rounded-full h-1 mt-1 overflow-hidden">
                <div 
                  className="h-full bg-gradient-to-r from-ff-blue to-ff-emerald rounded-full transition-all duration-1000 ease-out"
                  style={{ width: `${Math.min(((player.currentEloRating - 1200) / (1950 - 1200)) * 100, 100)}%` }}
                />
              </div>
            </div>

            {/* Peak ELO */}
            <div className="col-span-2 flex flex-col items-center justify-center">
              <span className={`text-lg font-bold ${getEloColorClass(player.peakEloRating)}`}>
                {formatEloRating(player.peakEloRating)}
              </span>
              <span className="text-xs text-ff-text-secondary">All-time High</span>
            </div>

            {/* Trend */}
            <div className="col-span-1 flex justify-center items-center">
              {getTrendIndicator(player)}
            </div>

            {/* Details Arrow */}
            <div className="col-span-1 flex justify-center items-center">
              <ChevronRight className={`h-5 w-5 text-ff-text-secondary transition-all duration-300 ${
                hoveredRow === index ? 'text-ff-blue transform translate-x-1' : ''
              }`} />
            </div>
          </div>
        ))}
      </div>

      {/* Empty State */}
      {players.length === 0 && (
        <div className="p-12 text-center">
          <p className="text-ff-text-secondary text-lg">No players found</p>
          <p className="text-ff-text-secondary text-sm mt-2">
            Try adjusting your search criteria or filters
          </p>
        </div>
      )}
    </div>
  )
}