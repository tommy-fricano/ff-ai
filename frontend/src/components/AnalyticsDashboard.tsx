'use client'

import { useState, useEffect } from 'react'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'
import { Tabs, TabsContent, TabsList, TabsTrigger } from './ui/tabs'
import { EloChart } from './EloChart'
import { PositionDistributionChart } from './PositionDistributionChart'
import { ConsistencyChart } from './ConsistencyChart'
import { TrendingPlayersChart } from './TrendingPlayersChart'

// Mock data - in real app, this would come from API
const mockEloHistory = [
  { week: 1, season: 2024, eloRating: 1520, performanceScore: 0.65, opponentTeam: { abbreviation: 'DAL' } },
  { week: 2, season: 2024, eloRating: 1545, performanceScore: 0.78, opponentTeam: { abbreviation: 'NYG' } },
  { week: 3, season: 2024, eloRating: 1532, performanceScore: 0.45, opponentTeam: { abbreviation: 'PHI' } },
  { week: 4, season: 2024, eloRating: 1558, performanceScore: 0.82, opponentTeam: { abbreviation: 'WAS' } },
  { week: 5, season: 2024, eloRating: 1575, performanceScore: 0.90, opponentTeam: { abbreviation: 'SF' } },
  { week: 6, season: 2024, eloRating: 1560, performanceScore: 0.55, opponentTeam: { abbreviation: 'BUF' } },
  { week: 7, season: 2024, eloRating: 1582, performanceScore: 0.75, opponentTeam: { abbreviation: 'MIA' } },
  { week: 8, season: 2024, eloRating: 1598, performanceScore: 0.88, opponentTeam: { abbreviation: 'NYJ' } },
]

const mockPositionData = [
  { position: 'QB', averageElo: 1456, playerCount: 45, topPlayerElo: 1680, topPlayerName: 'Josh Allen' },
  { position: 'RB', averageElo: 1478, playerCount: 78, topPlayerElo: 1695, topPlayerName: 'Christian McCaffrey' },
  { position: 'WR', averageElo: 1501, playerCount: 96, topPlayerElo: 1665, topPlayerName: 'Tyreek Hill' },
  { position: 'TE', averageElo: 1389, playerCount: 56, topPlayerElo: 1625, topPlayerName: 'Travis Kelce' },
  { position: 'K', averageElo: 1334, playerCount: 32, topPlayerElo: 1445, topPlayerName: 'Justin Tucker' },
  { position: 'DST', averageElo: 1423, playerCount: 32, topPlayerElo: 1578, topPlayerName: 'San Francisco' },
]

const mockConsistencyData = [
  { playerId: 1, playerName: 'Josh Allen', position: 'QB', averageElo: 1650, consistencyScore: 78, eloStandardDeviation: 35.2 },
  { playerId: 2, playerName: 'C. McCaffrey', position: 'RB', averageElo: 1680, consistencyScore: 85, eloStandardDeviation: 28.7 },
  { playerId: 3, playerName: 'Tyreek Hill', position: 'WR', position: 'WR', averageElo: 1620, consistencyScore: 72, eloStandardDeviation: 42.1 },
  { playerId: 4, playerName: 'Travis Kelce', position: 'TE', averageElo: 1580, consistencyScore: 82, eloStandardDeviation: 31.5 },
  { playerId: 5, playerName: 'Stefon Diggs', position: 'WR', averageElo: 1595, consistencyScore: 75, eloStandardDeviation: 38.9 },
  { playerId: 6, playerName: 'Derrick Henry', position: 'RB', averageElo: 1545, consistencyScore: 68, eloStandardDeviation: 45.3 },
  { playerId: 7, playerName: 'Cooper Kupp', position: 'WR', averageElo: 1610, consistencyScore: 73, eloStandardDeviation: 41.2 },
  { playerId: 8, playerName: 'Nick Chubb', position: 'RB', averageElo: 1565, consistencyScore: 79, eloStandardDeviation: 33.8 },
]

const mockTrendingData = [
  { 
    playerId: 101, 
    playerName: 'Puka Nacua', 
    position: 'WR', 
    currentElo: 1545, 
    eloChange: 85, 
    trend: 'UP' as const, 
    weeksInTrend: 4,
    team: { abbreviation: 'LAR' }
  },
  { 
    playerId: 102, 
    playerName: 'CJ Stroud', 
    position: 'QB', 
    currentElo: 1520, 
    eloChange: 78, 
    trend: 'UP' as const, 
    weeksInTrend: 3,
    team: { abbreviation: 'HOU' }
  },
  { 
    playerId: 103, 
    playerName: 'Russell Wilson', 
    position: 'QB', 
    currentElo: 1420, 
    eloChange: -65, 
    trend: 'DOWN' as const, 
    weeksInTrend: 5,
    team: { abbreviation: 'DEN' }
  },
  { 
    playerId: 104, 
    playerName: 'DJ Moore', 
    position: 'WR', 
    currentElo: 1485, 
    eloChange: 52, 
    trend: 'UP' as const, 
    weeksInTrend: 3,
    team: { abbreviation: 'CHI' }
  },
  { 
    playerId: 105, 
    playerName: 'Ezekiel Elliott', 
    position: 'RB', 
    currentElo: 1365, 
    eloChange: -58, 
    trend: 'DOWN' as const, 
    weeksInTrend: 6,
    team: { abbreviation: 'NE' }
  },
]

export function AnalyticsDashboard() {
  const [selectedPlayer] = useState({
    name: 'Dak Prescott',
    position: 'QB'
  })

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h2 className="text-2xl font-bold tracking-tight">Analytics Dashboard</h2>
      </div>

      <Tabs defaultValue="overview" className="space-y-4">
        <TabsList className="grid w-full grid-cols-4">
          <TabsTrigger value="overview">Overview</TabsTrigger>
          <TabsTrigger value="trends">Trends</TabsTrigger>
          <TabsTrigger value="consistency">Consistency</TabsTrigger>
          <TabsTrigger value="positions">Positions</TabsTrigger>
        </TabsList>

        <TabsContent value="overview" className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <Card>
              <CardHeader>
                <CardTitle>System Overview</CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="grid grid-cols-2 gap-4">
                  <div className="text-center p-4 bg-blue-50 rounded-lg">
                    <div className="text-2xl font-bold text-blue-600">2,847</div>
                    <div className="text-sm text-muted-foreground">Total Players</div>
                  </div>
                  <div className="text-center p-4 bg-green-50 rounded-lg">
                    <div className="text-2xl font-bold text-green-600">1,502</div>
                    <div className="text-sm text-muted-foreground">Avg ELO Rating</div>
                  </div>
                  <div className="text-center p-4 bg-purple-50 rounded-lg">
                    <div className="text-2xl font-bold text-purple-600">Week 8</div>
                    <div className="text-sm text-muted-foreground">Current Week</div>
                  </div>
                  <div className="text-center p-4 bg-orange-50 rounded-lg">
                    <div className="text-2xl font-bold text-orange-600">2024</div>
                    <div className="text-sm text-muted-foreground">Season</div>
                  </div>
                </div>
              </CardContent>
            </Card>

            <PositionDistributionChart data={mockPositionData} />
          </div>

          <EloChart 
            data={mockEloHistory} 
            playerName={selectedPlayer.name}
            position={selectedPlayer.position}
          />
        </TabsContent>

        <TabsContent value="trends" className="space-y-6">
          <TrendingPlayersChart data={mockTrendingData} />
          
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <Card>
              <CardHeader>
                <CardTitle className="text-green-600">Rising Stars</CardTitle>
              </CardHeader>
              <CardContent>
                <div className="space-y-2">
                  {mockTrendingData.filter(p => p.trend === 'UP').slice(0, 3).map(player => (
                    <div key={player.playerId} className="flex justify-between items-center">
                      <div>
                        <div className="font-medium">{player.playerName}</div>
                        <div className="text-sm text-muted-foreground">{player.position} - {player.team.abbreviation}</div>
                      </div>
                      <div className="text-green-600 font-medium">+{Math.round(player.eloChange)}</div>
                    </div>
                  ))}
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle className="text-red-600">Declining Players</CardTitle>
              </CardHeader>
              <CardContent>
                <div className="space-y-2">
                  {mockTrendingData.filter(p => p.trend === 'DOWN').slice(0, 3).map(player => (
                    <div key={player.playerId} className="flex justify-between items-center">
                      <div>
                        <div className="font-medium">{player.playerName}</div>
                        <div className="text-sm text-muted-foreground">{player.position} - {player.team.abbreviation}</div>
                      </div>
                      <div className="text-red-600 font-medium">{Math.round(player.eloChange)}</div>
                    </div>
                  ))}
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Volatility Alert</CardTitle>
              </CardHeader>
              <CardContent>
                <div className="space-y-2">
                  {mockConsistencyData
                    .filter(p => p.consistencyScore < 70)
                    .slice(0, 3)
                    .map(player => (
                    <div key={player.playerId} className="flex justify-between items-center">
                      <div>
                        <div className="font-medium">{player.playerName}</div>
                        <div className="text-sm text-muted-foreground">{player.position}</div>
                      </div>
                      <div className="text-orange-600 font-medium">{Math.round(player.consistencyScore)}%</div>
                    </div>
                  ))}
                </div>
              </CardContent>
            </Card>
          </div>
        </TabsContent>

        <TabsContent value="consistency" className="space-y-6">
          <ConsistencyChart data={mockConsistencyData} />
        </TabsContent>

        <TabsContent value="positions" className="space-y-6">
          <PositionDistributionChart data={mockPositionData} />
          
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {mockPositionData.map(position => (
              <Card key={position.position}>
                <CardHeader>
                  <CardTitle className="flex items-center justify-between">
                    {position.position}
                    <span className="text-sm font-normal text-muted-foreground">
                      {position.playerCount} players
                    </span>
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <div className="space-y-2">
                    <div className="flex justify-between">
                      <span className="text-sm">Average ELO:</span>
                      <span className="font-medium">{Math.round(position.averageElo)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-sm">Top Player:</span>
                      <span className="font-medium">{position.topPlayerName}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-sm">Top ELO:</span>
                      <span className="font-medium">{Math.round(position.topPlayerElo)}</span>
                    </div>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        </TabsContent>
      </Tabs>
    </div>
  )
}