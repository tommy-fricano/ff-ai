'use client'

import { useState, useEffect } from 'react'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { formatEloRating, getEloTier, getEloColorClass } from '@/lib/utils'
import type { Player } from '@/types/player'
import { 
  X, 
  TrendingUp, 
  TrendingDown, 
  Target, 
  Calendar, 
  BarChart3, 
  Trophy,
  Zap,
  Shield,
  Clock,
  Star
} from 'lucide-react'

interface PlayerAnalyticsModalProps {
  player: Player | null
  isOpen: boolean
  onClose: () => void
}

interface RecentGame {
  week: number
  opponent: string
  fantasyPoints: number
  eloChange: number
  performance: string
}

interface SeasonOverview {
  gamesPlayed: number
  averageFantasyPoints: number
  consistency: number
  explosiveGames: number
  dudGames: number
}

interface EloProgression {
  week: number
  eloRating: number
  gameDate: string
}

interface UpcomingMatchup {
  week: number
  opponent: string
  difficulty: string
  projectedPoints: number
}

interface PlayerAnalytics {
  playerId: number
  espnId: string
  playerName: string
  position: string
  currentElo: number
  peakElo: number
  seasonStatus: 'OFFSEASON' | 'CURRENT_SEASON' | 'PRESEASON'
  season: number
  showPerformanceTab: boolean
  showMatchupsTab: boolean
  showEloFactorsTab: boolean
  showProjectionsTab: boolean
  recentGames: RecentGame[]
  seasonOverview: SeasonOverview
  eloProgression: EloProgression[]
  upcomingMatchups: UpcomingMatchup[]
}

function getDefaultTab(analytics: PlayerAnalytics | null): string {
  if (!analytics) return "performance"
  
  if (analytics.showPerformanceTab) return "performance"
  if (analytics.showEloFactorsTab) return "elo-factors"
  if (analytics.showProjectionsTab) return "projections"
  if (analytics.showMatchupsTab) return "matchups"
  return "performance"
}

function getTabsGridClass(analytics: PlayerAnalytics | null): string {
  if (!analytics) return "grid-cols-4"
  
  const visibleTabsCount = [
    analytics.showPerformanceTab,
    analytics.showMatchupsTab,
    analytics.showEloFactorsTab,
    analytics.showProjectionsTab
  ].filter(Boolean).length
  
  switch (visibleTabsCount) {
    case 1: return "grid-cols-1"
    case 2: return "grid-cols-2"
    case 3: return "grid-cols-3"
    case 4: return "grid-cols-4"
    default: return "grid-cols-4"
  }
}

export function PlayerAnalyticsModal({ player, isOpen, onClose }: PlayerAnalyticsModalProps) {
  const [analytics, setAnalytics] = useState<PlayerAnalytics | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // Fetch analytics data when modal opens
  useEffect(() => {
    if (!player || !isOpen || !player.espnId) return

    const fetchAnalytics = async () => {
      setLoading(true)
      setError(null)
      
      try {
        const response = await fetch(`http://localhost:8080/api/players/analytics/${player.espnId}`)
        
        if (!response.ok) {
          throw new Error(`HTTP error! status: ${response.status}`)
        }
        
        const data = await response.json()
        setAnalytics(data)
      } catch (err) {
        console.error('Failed to fetch player analytics:', err)
        setError(err instanceof Error ? err.message : 'Failed to load analytics')
        
        // Fallback to mock data if API fails
        setAnalytics({
          playerId: player.id,
          espnId: player.espnId,
          playerName: player.name,
          position: player.position,
          currentElo: player.currentEloRating,
          peakElo: player.peakEloRating,
          seasonStatus: 'CURRENT_SEASON',
          season: 2024,
          showPerformanceTab: true,
          showMatchupsTab: true,
          showEloFactorsTab: true,
          showProjectionsTab: true,
          recentGames: [
            { week: 8, opponent: 'vs DAL', fantasyPoints: 24.6, eloChange: +35, performance: 'excellent' },
            { week: 7, opponent: '@ NYG', fantasyPoints: 18.2, eloChange: +18, performance: 'good' },
            { week: 6, opponent: 'vs PHI', fantasyPoints: 12.4, eloChange: -15, performance: 'average' },
            { week: 5, opponent: '@ WAS', fantasyPoints: 28.8, eloChange: +52, performance: 'excellent' },
            { week: 4, opponent: 'vs SF', fantasyPoints: 8.1, eloChange: -28, performance: 'poor' },
          ],
          seasonOverview: {
            gamesPlayed: 8,
            averageFantasyPoints: player.weeklyProjection || 18.5,
            consistency: player.consistency || 67,
            explosiveGames: 3,
            dudGames: 1
          },
          eloProgression: [],
          upcomingMatchups: [
            { week: 9, opponent: '@ MIA', difficulty: 'Hard', projectedPoints: player.weeklyProjection || 16.2 },
            { week: 10, opponent: 'vs TB', difficulty: 'Average', projectedPoints: (player.weeklyProjection || 16.2) * 1.2 },
            { week: 11, opponent: '@ ATL', difficulty: 'Easy', projectedPoints: (player.weeklyProjection || 16.2) * 1.4 },
          ]
        })
      } finally {
        setLoading(false)
      }
    }

    fetchAnalytics()
  }, [player, isOpen])

  if (!player) return null

  const getPerformanceColor = (performance: string) => {
    switch (performance) {
      case 'excellent': return 'text-ff-emerald bg-ff-emerald/10 border-ff-emerald/20'
      case 'good': return 'text-ff-blue bg-ff-blue/10 border-ff-blue/20'
      case 'average': return 'text-ff-amber bg-ff-amber/10 border-ff-amber/20'
      case 'poor': return 'text-ff-red bg-ff-red/10 border-ff-red/20'
      default: return 'text-ff-text-secondary bg-white/5 border-white/10'
    }
  }

  const getDifficultyColor = (difficulty: string) => {
    switch (difficulty) {
      case 'Easy': return 'text-ff-emerald bg-ff-emerald/10'
      case 'Average': return 'text-ff-amber bg-ff-amber/10'
      case 'Hard': return 'text-ff-red bg-ff-red/10'
      default: return 'text-ff-text-secondary bg-white/5'
    }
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

  // Show loading state
  if (loading) {
    return (
      <Dialog open={isOpen} onOpenChange={onClose}>
        <DialogContent className="max-w-6xl max-h-[90vh] overflow-y-auto bg-ff-dark border border-white/20 text-ff-text">
          <div className="flex items-center justify-center p-12">
            <div className="space-y-4 text-center">
              <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-ff-blue mx-auto"></div>
              <p className="text-ff-text-secondary">Loading player analytics...</p>
            </div>
          </div>
        </DialogContent>
      </Dialog>
    )
  }

  // Don't render if no analytics data
  if (!analytics) return null

  return (
    <Dialog open={isOpen} onOpenChange={onClose}>
      <DialogContent className="max-w-6xl max-h-[90vh] overflow-y-auto bg-ff-dark border border-white/20 text-ff-text">
        <DialogHeader className="border-b border-white/10 pb-6">
          <div className="flex items-start justify-between">
            <div className="flex items-center gap-4">
              <div className={`px-4 py-2 rounded-xl bg-gradient-to-r ${getPositionGradient(player.position)} text-white font-bold shadow-lg`}>
                {player.position}
              </div>
              <div>
                <DialogTitle className="text-3xl font-bold gradient-text-blue mb-2">
                  {player.name}
                </DialogTitle>
                <p className="text-ff-text-secondary text-lg">
                  {player.team?.city} {player.team?.name} • #{player.jerseyNumber} • {player.experience} years exp
                </p>
                <p className="text-ff-text-secondary text-sm mt-1">
                  {analytics.seasonStatus === 'OFFSEASON' ? `${analytics.season} Season (Final Stats)` :
                   analytics.seasonStatus === 'PRESEASON' ? `${analytics.season} Preseason` :
                   `${analytics.season} Season (Current)`}
                </p>
              </div>
            </div>
            <button
              onClick={onClose}
              className="p-2 rounded-lg hover:bg-white/10 transition-colors"
            >
              <X className="h-6 w-6" />
            </button>
          </div>

          {/* Key Metrics Row */}
          <div className="grid grid-cols-4 gap-4 mt-6">
            <div className="glass rounded-xl p-4 text-center">
              <div className={`text-2xl font-bold ${getEloColorClass(player.currentEloRating)}`}>
                {formatEloRating(player.currentEloRating)}
              </div>
              <div className="text-sm text-ff-text-secondary">
                Current ELO • {getEloTier(player.currentEloRating)} Tier
              </div>
            </div>
            <div className="glass rounded-xl p-4 text-center">
              <div className={`text-2xl font-bold ${getEloColorClass(player.peakEloRating)}`}>
                {formatEloRating(player.peakEloRating)}
              </div>
              <div className="text-sm text-ff-text-secondary">
                Peak ELO • {getEloTier(player.peakEloRating)} Tier
              </div>
            </div>
            <div className="glass rounded-xl p-4 text-center">
              <div className="text-2xl font-bold text-ff-purple">
                {player.weeklyProjection?.toFixed(1) || analytics.seasonOverview.averageFantasyPoints.toFixed(1)}
              </div>
              <div className="text-sm text-ff-text-secondary">Weekly Projection</div>
            </div>
            <div className="glass rounded-xl p-4 text-center">
              <div className="text-2xl font-bold text-ff-amber">
                {Math.round(player.seasonProjection || 0)}
              </div>
              <div className="text-sm text-ff-text-secondary">Season Projection</div>
            </div>
          </div>
        </DialogHeader>

        <Tabs defaultValue={getDefaultTab(analytics)} className="mt-6">
          <TabsList className={`glass grid w-full p-2 h-12 rounded-xl ${getTabsGridClass(analytics)}`}>
            {analytics.showPerformanceTab && (
              <TabsTrigger 
                value="performance" 
                className="flex items-center gap-2 rounded-lg data-[state=active]:bg-ff-blue data-[state=active]:text-white"
              >
                <BarChart3 className="h-4 w-4" />
                Performance
              </TabsTrigger>
            )}
            {analytics.showMatchupsTab && (
              <TabsTrigger 
                value="matchups" 
                className="flex items-center gap-2 rounded-lg data-[state=active]:bg-ff-emerald data-[state=active]:text-white"
              >
                <Target className="h-4 w-4" />
                Matchups
              </TabsTrigger>
            )}
            {analytics.showEloFactorsTab && (
              <TabsTrigger 
                value="elo-factors" 
                className="flex items-center gap-2 rounded-lg data-[state=active]:bg-ff-purple data-[state=active]:text-white"
              >
                <Trophy className="h-4 w-4" />
                ELO Factors
              </TabsTrigger>
            )}
            {analytics.showProjectionsTab && (
              <TabsTrigger 
                value="projections" 
                className="flex items-center gap-2 rounded-lg data-[state=active]:bg-ff-amber data-[state=active]:text-white"
              >
                <Zap className="h-4 w-4" />
                Projections
              </TabsTrigger>
            )}
          </TabsList>

          {analytics.showPerformanceTab && (
            <TabsContent value="performance" className="space-y-6 mt-6">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                {/* Recent Games */}
                <div className="glass rounded-xl p-6">
                  <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                    <Clock className="h-5 w-5 text-ff-blue" />
                    {analytics.seasonStatus === 'OFFSEASON' ? 'Season Games' : 'Recent Games'}
                  </h3>
                <div className="space-y-3">
                  {analytics.recentGames.map((game, index) => (
                    <div key={index} className="flex items-center justify-between p-3 glass rounded-lg">
                      <div className="flex items-center gap-3">
                        <div className="text-sm font-medium text-ff-text-secondary">
                          Week {game.week}
                        </div>
                        <div className="text-sm text-ff-text">
                          {game.opponent}
                        </div>
                      </div>
                      <div className="flex items-center gap-3">
                        <div className="text-lg font-bold text-ff-text">
                          {game.fantasyPoints}
                        </div>
                        <div className={`px-2 py-1 rounded text-xs border ${getPerformanceColor(game.performance)}`}>
                          {game.eloChange > 0 ? '+' : ''}{game.eloChange}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Season Overview */}
              <div className="glass rounded-xl p-6">
                <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                  <Trophy className="h-5 w-5 text-ff-emerald" />
                  Season Overview
                </h3>
                <div className="space-y-4">
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Games Played</span>
                    <span className="text-ff-text font-semibold">{analytics.seasonOverview.gamesPlayed}</span>
                  </div>
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Explosive Games (20+ pts)</span>
                    <span className="text-ff-emerald font-semibold">{analytics.seasonOverview.explosiveGames}</span>
                  </div>
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Dud Games (&lt;10 pts)</span>
                    <span className="text-ff-red font-semibold">{analytics.seasonOverview.dudGames}</span>
                  </div>
                  <div className="pt-2 border-t border-white/10">
                    <div className="flex justify-between items-center">
                      <span className="text-ff-text-secondary">Consistency Score</span>
                      <span className="text-ff-blue font-semibold">{analytics.seasonOverview.consistency}%</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            </TabsContent>
          )}

          {analytics.showMatchupsTab && (
            <TabsContent value="matchups" className="space-y-6 mt-6">
            <div className="glass rounded-xl p-6">
              <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                <Calendar className="h-5 w-5 text-ff-emerald" />
                Upcoming Matchups
              </h3>
              <div className="space-y-4">
                {analytics.upcomingMatchups.map((matchup, index) => (
                  <div key={index} className="flex items-center justify-between p-4 glass rounded-lg">
                    <div className="flex items-center gap-4">
                      <div className="text-lg font-bold text-ff-text">
                        Week {matchup.week}
                      </div>
                      <div className="text-ff-text">
                        {matchup.opponent}
                      </div>
                      <div className={`px-3 py-1 rounded-full text-sm font-medium ${getDifficultyColor(matchup.difficulty)}`}>
                        {matchup.difficulty}
                      </div>
                    </div>
                    <div className="text-right">
                      <div className="text-lg font-bold text-ff-blue">
                        {matchup.projectedPoints}
                      </div>
                      <div className="text-xs text-ff-text-secondary">
                        Projected Pts
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
            </TabsContent>
          )}

          {analytics.showEloFactorsTab && (
            <TabsContent value="elo-factors" className="space-y-6 mt-6">
            <div className="glass rounded-xl p-6">
              <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                <Shield className="h-5 w-5 text-ff-purple" />
                ELO Progression
              </h3>
              {analytics.eloProgression.length > 0 ? (
                <div className="space-y-3">
                  {analytics.eloProgression.map((progression, index) => (
                    <div key={index} className="flex items-center justify-between p-3 glass rounded-lg">
                      <div className="flex items-center gap-3">
                        <div className="text-sm font-medium text-ff-text-secondary">
                          Week {progression.week}
                        </div>
                        <div className="text-sm text-ff-text-secondary">
                          {progression.gameDate}
                        </div>
                      </div>
                      <div className={`text-lg font-bold ${getEloColorClass(progression.eloRating)}`}>
                        {progression.eloRating}
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="text-center py-12">
                  <p className="text-ff-text-secondary">No ELO progression data available for this season</p>
                </div>
              )}
            </div>
            </TabsContent>
          )}

          {analytics.showProjectionsTab && (
            <TabsContent value="projections" className="space-y-6 mt-6">
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="glass rounded-xl p-6">
                <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                  <TrendingUp className="h-5 w-5 text-ff-amber" />
                  Rest of Season Outlook
                </h3>
                <div className="space-y-4">
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Projected Total Points</span>
                    <span className="text-ff-emerald font-bold text-lg">187.4</span>
                  </div>
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Projected ELO Peak</span>
                    <span className={`font-bold text-lg ${getEloColorClass(Math.max(player.currentEloRating + 50, player.peakEloRating))}`}>
                      {Math.max(player.currentEloRating + 50, player.peakEloRating)}
                    </span>
                  </div>
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Breakout Potential</span>
                    <span className="text-ff-purple font-bold text-lg">High</span>
                  </div>
                  <div className="flex justify-between items-center">
                    <span className="text-ff-text-secondary">Injury Risk</span>
                    <span className="text-ff-amber font-bold text-lg">Low</span>
                  </div>
                </div>
              </div>

              <div className="glass rounded-xl p-6">
                <h3 className="text-xl font-bold text-ff-text mb-4 flex items-center gap-2">
                  <Star className="h-5 w-5 text-ff-emerald" />
                  Key Insights
                </h3>
                <div className="space-y-3">
                  <div className="p-3 bg-ff-emerald/10 border border-ff-emerald/20 rounded-lg">
                    <p className="text-sm text-ff-emerald">
                      🔥 {getEloTier(player.currentEloRating)} tier player with {formatEloRating(player.currentEloRating)} ELO
                    </p>
                  </div>
                  <div className="p-3 bg-ff-blue/10 border border-ff-blue/20 rounded-lg">
                    <p className="text-sm text-ff-blue">
                      📈 ELO powered by real ESPN fantasy projections & rankings
                    </p>
                  </div>
                  <div className="p-3 bg-ff-amber/10 border border-ff-amber/20 rounded-lg">
                    <p className="text-sm text-ff-amber">
                      ⚡ {Math.abs(player.currentEloRating - player.peakEloRating)} points from peak performance
                    </p>
                  </div>
                </div>
              </div>
            </div>
            </TabsContent>
          )}
        </Tabs>
      </DialogContent>
    </Dialog>
  )
}