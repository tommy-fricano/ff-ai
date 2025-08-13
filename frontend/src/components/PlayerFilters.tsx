'use client'

import { useState } from 'react'
import { Button } from './ui/button'
import { Input } from './ui/input'
import { Label } from './ui/label'
import { Checkbox } from './ui/checkbox'
import { Popover, PopoverContent, PopoverTrigger } from './ui/popover'
import { Filter, X } from 'lucide-react'
import type { PlayerFilter, PlayerPosition } from '@/types/player'

interface PlayerFiltersProps {
  filters: PlayerFilter
  onFiltersChange: (filters: PlayerFilter) => void
  disabled?: boolean
}

const positions: PlayerPosition[] = ['QB', 'RB', 'WR', 'TE', 'K', 'DST']
const teams = ['BUF', 'MIA', 'NE', 'NYJ', 'BAL', 'CIN', 'CLE', 'PIT', 'HOU', 'IND', 'JAX', 'TEN', 'DEN', 'KC', 'LV', 'LAC', 'DAL', 'NYG', 'PHI', 'WAS', 'CHI', 'DET', 'GB', 'MIN', 'ATL', 'CAR', 'NO', 'TB', 'ARI', 'LAR', 'SF', 'SEA']

export function PlayerFilters({ filters, onFiltersChange, disabled = false }: PlayerFiltersProps) {
  const [isOpen, setIsOpen] = useState(false)

  const handlePositionChange = (position: PlayerPosition, checked: boolean) => {
    const currentPositions = filters.position || []
    if (checked) {
      onFiltersChange({
        ...filters,
        position: [...currentPositions, position]
      })
    } else {
      onFiltersChange({
        ...filters,
        position: currentPositions.filter(p => p !== position)
      })
    }
  }

  const handleTeamChange = (team: string, checked: boolean) => {
    const currentTeams = filters.team || []
    if (checked) {
      onFiltersChange({
        ...filters,
        team: [...currentTeams, team]
      })
    } else {
      onFiltersChange({
        ...filters,
        team: currentTeams.filter(t => t !== team)
      })
    }
  }

  const handleEloRangeChange = (field: 'minElo' | 'maxElo', value: string) => {
    const numValue = value === '' ? undefined : Number(value)
    onFiltersChange({
      ...filters,
      [field]: numValue
    })
  }

  const clearFilters = () => {
    onFiltersChange({})
  }

  const hasActiveFilters = Object.values(filters).some(value => 
    Array.isArray(value) ? value.length > 0 : value !== undefined
  )

  return (
    <div className="flex items-center gap-2">
      <Popover open={isOpen} onOpenChange={setIsOpen}>
        <PopoverTrigger asChild>
          <Button variant="outline" size="sm" className="gap-2" disabled={disabled}>
            <Filter className="h-4 w-4" />
            Filters
            {hasActiveFilters && (
              <span className="ml-1 rounded-full bg-primary px-1.5 py-0.5 text-xs text-primary-foreground">
                {(filters.position?.length || 0) + (filters.team?.length || 0) + 
                 (filters.minElo ? 1 : 0) + (filters.maxElo ? 1 : 0)}
              </span>
            )}
          </Button>
        </PopoverTrigger>
        <PopoverContent className="w-80" align="start">
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <h4 className="font-medium">Filters</h4>
              {hasActiveFilters && (
                <Button variant="ghost" size="sm" onClick={clearFilters}>
                  <X className="h-4 w-4" />
                  Clear
                </Button>
              )}
            </div>

            {/* Position Filter */}
            <div className="space-y-2">
              <Label className="text-sm font-medium">Position</Label>
              <div className="grid grid-cols-3 gap-2">
                {positions.map(position => (
                  <div key={position} className="flex items-center space-x-2">
                    <Checkbox
                      id={`position-${position}`}
                      checked={filters.position?.includes(position) || false}
                      onCheckedChange={(checked) => 
                        handlePositionChange(position, checked as boolean)
                      }
                    />
                    <Label 
                      htmlFor={`position-${position}`}
                      className="text-xs cursor-pointer"
                    >
                      {position}
                    </Label>
                  </div>
                ))}
              </div>
            </div>

            {/* ELO Range Filter */}
            <div className="space-y-2">
              <Label className="text-sm font-medium">ELO Rating Range</Label>
              <div className="flex items-center space-x-2">
                <Input
                  type="number"
                  placeholder="Min"
                  value={filters.minElo || ''}
                  onChange={(e) => handleEloRangeChange('minElo', e.target.value)}
                  className="w-20 h-8 text-xs"
                />
                <span className="text-xs text-muted-foreground">to</span>
                <Input
                  type="number"
                  placeholder="Max"
                  value={filters.maxElo || ''}
                  onChange={(e) => handleEloRangeChange('maxElo', e.target.value)}
                  className="w-20 h-8 text-xs"
                />
              </div>
            </div>

            {/* Team Filter */}
            <div className="space-y-2">
              <Label className="text-sm font-medium">Team</Label>
              <div className="grid grid-cols-4 gap-1 max-h-32 overflow-y-auto">
                {teams.map(team => (
                  <div key={team} className="flex items-center space-x-2">
                    <Checkbox
                      id={`team-${team}`}
                      checked={filters.team?.includes(team) || false}
                      onCheckedChange={(checked) => 
                        handleTeamChange(team, checked as boolean)
                      }
                    />
                    <Label 
                      htmlFor={`team-${team}`}
                      className="text-xs cursor-pointer"
                    >
                      {team}
                    </Label>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </PopoverContent>
      </Popover>
    </div>
  )
}