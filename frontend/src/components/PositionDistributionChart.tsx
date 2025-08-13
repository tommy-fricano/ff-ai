'use client'

import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis, Cell } from 'recharts'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'

interface PositionData {
  position: string
  averageElo: number
  playerCount: number
  topPlayerElo: number
  topPlayerName: string
}

interface PositionDistributionChartProps {
  data: PositionData[]
}

const POSITION_COLORS: Record<string, string> = {
  QB: '#ef4444', // red
  RB: '#22c55e', // green
  WR: '#3b82f6', // blue
  TE: '#f59e0b', // yellow
  K: '#8b5cf6',  // purple
  DST: '#6b7280' // gray
}

export function PositionDistributionChart({ data }: PositionDistributionChartProps) {
  const CustomTooltip = ({ active, payload }: any) => {
    if (active && payload && payload.length) {
      const data = payload[0].payload
      return (
        <div className="bg-white p-3 border rounded shadow-lg">
          <p className="font-semibold">{data.position}</p>
          <p className="text-sm">Average ELO: <span className="font-medium">{Math.round(data.averageElo)}</span></p>
          <p className="text-sm">Players: <span className="font-medium">{data.playerCount}</span></p>
          <p className="text-sm">Top Player: <span className="font-medium">{data.topPlayerName}</span></p>
          <p className="text-sm">Top ELO: <span className="font-medium">{Math.round(data.topPlayerElo)}</span></p>
        </div>
      )
    }
    return null
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Average ELO by Position</CardTitle>
        <p className="text-sm text-muted-foreground">
          Comparing average ratings across all positions
        </p>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={300}>
          <BarChart data={data} margin={{ top: 20, right: 30, left: 20, bottom: 5 }}>
            <XAxis dataKey="position" />
            <YAxis 
              domain={[1200, 1700]}
              label={{ value: 'Average ELO', angle: -90, position: 'insideLeft' }}
            />
            <Tooltip content={<CustomTooltip />} />
            <Bar dataKey="averageElo" radius={[4, 4, 0, 0]}>
              {data.map((entry, index) => (
                <Cell 
                  key={`cell-${index}`} 
                  fill={POSITION_COLORS[entry.position] || '#6b7280'} 
                />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
        
        <div className="grid grid-cols-3 gap-4 mt-4 text-sm">
          {data.map((position) => (
            <div key={position.position} className="flex items-center space-x-2">
              <div 
                className="w-3 h-3 rounded"
                style={{ backgroundColor: POSITION_COLORS[position.position] }}
              />
              <span className="font-medium">{position.position}</span>
              <span className="text-muted-foreground">
                {Math.round(position.averageElo)}
              </span>
            </div>
          ))}
        </div>
      </CardContent>
    </Card>
  )
}