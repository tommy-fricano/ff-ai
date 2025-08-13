'use client'

import { formatEloRating, getPositionColor, calculateTrend, getTrendIcon } from '@/lib/utils'
import type { Player } from '@/types/player'
import { TrendingUp, TrendingDown, Minus, Star } from 'lucide-react'

interface PlayerCardProps {
  player: Player
}

export function PlayerCard({ player }: PlayerCardProps) {
  // Mock data for trends and projections - using real API data when available
  const recentRatings = [player.currentEloRating - 20, player.currentEloRating - 10, player.currentEloRating]
  const trend = calculateTrend(recentRatings)
  const weeklyProjection = (player.currentEloRating * 0.015).toFixed(1)
  const consistency = Math.floor(((player.currentEloRating / player.peakEloRating) * 100))
  
  // Position-specific colors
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

  const getTrendIndicator = (trend: number) => {
    if (trend > 0) {
      return <TrendingUp className="h-4 w-4 text-ff-emerald" />
    } else if (trend < 0) {
      return <TrendingDown className="h-4 w-4 text-ff-red" />
    }
    return <Minus className="h-4 w-4 text-ff-text-secondary" />
  }

  const getEloColor = (rating: number) => {
    if (rating >= 1600) return 'text-ff-emerald'
    if (rating >= 1500) return 'text-ff-blue'
    if (rating >= 1400) return 'text-ff-amber'
    return 'text-ff-text-secondary'
  }

  return (
    <div className="group glass-hover rounded-2xl p-6 card-float cursor-pointer transform transition-all duration-500">
      {/* Header Section */}
      <div className="flex items-start justify-between mb-6">
        <div className="flex-1">
          <div className="flex items-center gap-3 mb-2">
            <h3 className="text-xl font-bold text-ff-text group-hover:gradient-text-blue transition-all duration-300">
              {player.name}
            </h3>
            {player.currentEloRating >= 1600 && (
              <Star className="h-5 w-5 text-ff-amber animate-pulse" />
            )}
          </div>
          <p className="text-ff-text-secondary text-sm">
            {player.team.city} {player.team.name} • #{player.jerseyNumber}
          </p>
        </div>
        
        <div className="flex items-center gap-3">
          <div className={`px-3 py-1 rounded-full bg-gradient-to-r ${getPositionGradient(player.position)} text-white text-sm font-bold shadow-lg`}>
            {player.position}
          </div>
          {getTrendIndicator(trend)}
        </div>
      </div>

      {/* ELO Rating - Primary Metric */}
      <div className="relative mb-6">
        <div className="flex items-baseline gap-2 mb-2">
          <span className="text-3xl font-bold gradient-text-blue">
            {formatEloRating(player.currentEloRating)}
          </span>
          <span className="text-ff-text-secondary text-sm">ELO Rating</span>
        </div>
        
        {/* ELO Progress Bar */}
        <div className="w-full bg-ff-card rounded-full h-2 overflow-hidden">
          <div 
            className="h-full bg-gradient-to-r from-ff-blue to-ff-emerald rounded-full transition-all duration-1000 ease-out"
            style={{ width: `${Math.min((player.currentEloRating / 2000) * 100, 100)}%` }}
          />
        </div>
        <div className="flex justify-between text-xs text-ff-text-secondary mt-1">
          <span>1000</span>
          <span>2000</span>
        </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-2 gap-4 mb-6">
        <div className="glass rounded-xl p-3 text-center">
          <div className="text-lg font-bold text-ff-emerald">{weeklyProjection}</div>
          <div className="text-xs text-ff-text-secondary">Weekly Proj</div>
        </div>
        <div className="glass rounded-xl p-3 text-center">
          <div className="text-lg font-bold text-ff-purple">{consistency}%</div>
          <div className="text-xs text-ff-text-secondary">Consistency</div>
        </div>
      </div>

      {/* Secondary Stats */}
      <div className="space-y-3 mb-4">
        <div className="flex items-center justify-between">
          <span className="text-sm text-ff-text-secondary">Peak ELO</span>
          <span className={`font-semibold ${getEloColor(player.peakEloRating)}`}>
            {formatEloRating(player.peakEloRating)}
          </span>
        </div>
        
        <div className="flex items-center justify-between">
          <span className="text-sm text-ff-text-secondary">Experience</span>
          <span className="text-ff-text font-medium">{player.experience} years</span>
        </div>
      </div>

      {/* Footer */}
      <div className="pt-4 border-t border-white/10">
        <div className="flex items-center justify-between text-xs text-ff-text-secondary">
          <span>
            {Math.floor(player.heightInches / 12)}'{player.heightInches % 12}" • {player.weightLbs} lbs
          </span>
          <span className="opacity-60">
            Updated {new Date(player.updatedAt).toLocaleDateString()}
          </span>
        </div>
      </div>

      {/* Hover Glow Effect */}
      <div className="absolute inset-0 rounded-2xl opacity-0 group-hover:opacity-100 transition-opacity duration-500 pointer-events-none glow-blue" />
    </div>
  )
}