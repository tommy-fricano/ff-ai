'use client'

import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis, ReferenceLine } from 'recharts'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'

interface EloDataPoint {
  week: number
  season: number
  eloRating: number
  performanceScore: number
  opponentTeam?: {
    abbreviation: string
  }
}

interface EloChartProps {
  data: EloDataPoint[]
  playerName: string
  position: string
}

export function EloChart({ data, playerName, position }: EloChartProps) {
  // Transform data for chart
  const chartData = data.map((point, index) => ({
    gameNumber: index + 1,
    elo: point.eloRating,
    performance: point.performanceScore * 1000, // Scale for visibility
    label: `Week ${point.week}${point.opponentTeam ? ` vs ${point.opponentTeam.abbreviation}` : ''}`,
    week: point.week,
    season: point.season
  })).reverse() // Show chronological order
  
  // Calculate average ELO for reference line
  const averageElo = chartData.reduce((sum, point) => sum + point.elo, 0) / chartData.length
  
  // Get position baseline
  const positionBaselines: Record<string, number> = {
    QB: 1400,
    RB: 1450,
    WR: 1500,
    TE: 1350,
    K: 1300,
    DST: 1400
  }
  
  const baseline = positionBaselines[position] || 1500

  const CustomTooltip = ({ active, payload, label }: any) => {
    if (active && payload && payload.length) {
      const data = payload[0].payload
      return (
        <div className="bg-white p-3 border rounded shadow-lg">
          <p className="font-semibold">{data.label}</p>
          <p className="text-blue-600">
            ELO Rating: <span className="font-medium">{Math.round(data.elo)}</span>
          </p>
          <p className="text-green-600">
            Performance: <span className="font-medium">{(data.performance / 1000).toFixed(2)}</span>
          </p>
        </div>
      )
    }
    return null
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>ELO Rating History - {playerName}</CardTitle>
        <p className="text-sm text-muted-foreground">
          Tracking rating changes over the last {chartData.length} games
        </p>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={400}>
          <LineChart data={chartData}>
            <XAxis 
              dataKey="gameNumber" 
              label={{ value: 'Game Number', position: 'insideBottom', offset: -5 }}
            />
            <YAxis 
              domain={['dataMin - 50', 'dataMax + 50']}
              label={{ value: 'ELO Rating', angle: -90, position: 'insideLeft' }}
            />
            <Tooltip content={<CustomTooltip />} />
            
            {/* Reference lines */}
            <ReferenceLine 
              y={baseline} 
              stroke="#94a3b8" 
              strokeDasharray="5 5" 
              label={`${position} Baseline`}
            />
            <ReferenceLine 
              y={averageElo} 
              stroke="#f59e0b" 
              strokeDasharray="3 3" 
              label="Average"
            />
            
            {/* ELO line */}
            <Line
              type="monotone"
              dataKey="elo"
              stroke="#3b82f6"
              strokeWidth={3}
              dot={{ fill: '#3b82f6', strokeWidth: 2, r: 4 }}
              activeDot={{ r: 6, stroke: '#3b82f6', strokeWidth: 2 }}
            />
          </LineChart>
        </ResponsiveContainer>
        
        <div className="flex justify-between text-sm text-muted-foreground mt-4">
          <span>Current: {Math.round(chartData[chartData.length - 1]?.elo || 0)}</span>
          <span>Peak: {Math.round(Math.max(...chartData.map(d => d.elo)))}</span>
          <span>Change: {chartData.length > 1 ? 
            Math.round(chartData[chartData.length - 1].elo - chartData[0].elo) : 0}
          </span>
        </div>
      </CardContent>
    </Card>
  )
}