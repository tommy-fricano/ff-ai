'use client'

import { Scatter, ScatterChart, ResponsiveContainer, Tooltip, XAxis, YAxis, ReferenceLine, Cell } from 'recharts'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'

interface ConsistencyDataPoint {
  playerId: number
  playerName: string
  position: string
  averageElo: number
  consistencyScore: number
  eloStandardDeviation: number
}

interface ConsistencyChartProps {
  data: ConsistencyDataPoint[]
}

const POSITION_COLORS: Record<string, string> = {
  QB: '#ef4444',
  RB: '#22c55e', 
  WR: '#3b82f6',
  TE: '#f59e0b',
  K: '#8b5cf6',
  DST: '#6b7280'
}

export function ConsistencyChart({ data }: ConsistencyChartProps) {
  const CustomTooltip = ({ active, payload }: any) => {
    if (active && payload && payload.length) {
      const data = payload[0].payload
      return (
        <div className="bg-white p-3 border rounded shadow-lg">
          <p className="font-semibold">{data.playerName}</p>
          <p className="text-sm">{data.position}</p>
          <p className="text-sm">ELO: <span className="font-medium">{Math.round(data.averageElo)}</span></p>
          <p className="text-sm">Consistency: <span className="font-medium">{Math.round(data.consistencyScore)}%</span></p>
          <p className="text-sm">Std Dev: <span className="font-medium">{data.eloStandardDeviation.toFixed(1)}</span></p>
        </div>
      )
    }
    return null
  }

  // Group data by position for legend
  const positions = [...new Set(data.map(d => d.position))]

  return (
    <Card>
      <CardHeader>
        <CardTitle>ELO vs Consistency Analysis</CardTitle>
        <p className="text-sm text-muted-foreground">
          Higher ELO and consistency scores indicate more reliable fantasy performance
        </p>
      </CardHeader>
      <CardContent>
        <ResponsiveContainer width="100%" height={400}>
          <ScatterChart data={data} margin={{ top: 20, right: 20, bottom: 20, left: 20 }}>
            <XAxis 
              type="number" 
              dataKey="averageElo" 
              domain={['dataMin - 50', 'dataMax + 50']}
              label={{ value: 'Average ELO Rating', position: 'insideBottom', offset: -10 }}
            />
            <YAxis 
              type="number" 
              dataKey="consistencyScore" 
              domain={[0, 100]}
              label={{ value: 'Consistency Score (%)', angle: -90, position: 'insideLeft' }}
            />
            <Tooltip content={<CustomTooltip />} />
            
            {/* Reference lines for quadrants */}
            <ReferenceLine x={1500} stroke="#e5e7eb" strokeDasharray="5 5" />
            <ReferenceLine y={50} stroke="#e5e7eb" strokeDasharray="5 5" />
            
            <Scatter>
              {data.map((entry, index) => (
                <Cell 
                  key={`cell-${index}`} 
                  fill={POSITION_COLORS[entry.position] || '#6b7280'} 
                />
              ))}
            </Scatter>
          </ScatterChart>
        </ResponsiveContainer>
        
        {/* Legend */}
        <div className="flex flex-wrap gap-4 mt-4 text-sm">
          {positions.map((position) => (
            <div key={position} className="flex items-center space-x-2">
              <div 
                className="w-3 h-3 rounded-full"
                style={{ backgroundColor: POSITION_COLORS[position] }}
              />
              <span>{position}</span>
            </div>
          ))}
        </div>
        
        {/* Quadrant labels */}
        <div className="grid grid-cols-2 gap-4 mt-4 text-xs text-muted-foreground">
          <div className="text-right">
            <p className="font-medium">High ELO, Low Consistency</p>
            <p>Boom/bust players</p>
          </div>
          <div>
            <p className="font-medium">High ELO, High Consistency</p>
            <p>Elite, reliable players</p>
          </div>
          <div className="text-right">
            <p className="font-medium">Low ELO, Low Consistency</p>
            <p>Unreliable performers</p>
          </div>
          <div>
            <p className="font-medium">Low ELO, High Consistency</p>
            <p>Safe floor plays</p>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}