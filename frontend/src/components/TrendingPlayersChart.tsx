'use client'

import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis, Cell } from 'recharts'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'
import { TrendingUp, TrendingDown } from 'lucide-react'

interface TrendingPlayer {
  playerId: number
  playerName: string
  position: string
  currentElo: number
  eloChange: number
  trend: 'UP' | 'DOWN'
  weeksInTrend: number
  team: {
    abbreviation: string
  }
}

interface TrendingPlayersChartProps {
  data: TrendingPlayer[]
}

export function TrendingPlayersChart({ data }: TrendingPlayersChartProps) {
  // Sort by absolute ELO change for chart
  const sortedData = [...data]
    .sort((a, b) => Math.abs(b.eloChange) - Math.abs(a.eloChange))
    .slice(0, 15) // Top 15 trending players

  const CustomTooltip = ({ active, payload }: any) => {
    if (active && payload && payload.length) {
      const data = payload[0].payload
      return (
        <div className="bg-white p-3 border rounded shadow-lg">
          <p className="font-semibold">{data.playerName}</p>
          <p className="text-sm">{data.position} - {data.team.abbreviation}</p>
          <p className="text-sm">Current ELO: <span className="font-medium">{Math.round(data.currentElo)}</span></p>
          <p className="text-sm">
            Change: <span className={`font-medium ${data.eloChange > 0 ? 'text-green-600' : 'text-red-600'}`}>
              {data.eloChange > 0 ? '+' : ''}{Math.round(data.eloChange)}
            </span>
          </p>
          <p className="text-sm">Trend Duration: {data.weeksInTrend} weeks</p>
        </div>
      )
    }
    return null
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center gap-2">
          <TrendingUp className="h-5 w-5 text-green-500" />
          Trending Players
        </CardTitle>
        <p className="text-sm text-muted-foreground">
          Players with the most significant ELO rating changes
        </p>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={400}>
          <BarChart 
            data={sortedData} 
            layout="horizontal"
            margin={{ top: 5, right: 30, left: 100, bottom: 5 }}
          >
            <XAxis 
              type="number" 
              domain={['dataMin - 10', 'dataMax + 10']}
              label={{ value: 'ELO Change', position: 'insideBottom', offset: -5 }}
            />
            <YAxis 
              type="category" 
              dataKey="playerName" 
              width={100}
              tick={{ fontSize: 12 }}
            />
            <Tooltip content={<CustomTooltip />} />
            <Bar dataKey="eloChange" radius={[0, 4, 4, 0]}>
              {sortedData.map((entry, index) => (
                <Cell 
                  key={`cell-${index}`} 
                  fill={entry.eloChange > 0 ? '#22c55e' : '#ef4444'} 
                />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
        
        {/* Summary stats */}
        <div className="flex justify-between text-sm text-muted-foreground mt-4">
          <div className="flex items-center gap-2">
            <TrendingUp className="h-4 w-4 text-green-500" />
            <span>
              {sortedData.filter(p => p.eloChange > 0).length} trending up
            </span>
          </div>
          <div className="flex items-center gap-2">
            <TrendingDown className="h-4 w-4 text-red-500" />
            <span>
              {sortedData.filter(p => p.eloChange < 0).length} trending down
            </span>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}