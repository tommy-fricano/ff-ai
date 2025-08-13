'use client'

import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from './ui/select'
import { Button } from './ui/button'
import { ArrowUpDown, ArrowUp, ArrowDown } from 'lucide-react'
import type { PlayerSort as PlayerSortType } from '@/types/player'

interface PlayerSortProps {
  sort: PlayerSortType
  onSortChange: (sort: PlayerSortType) => void
  disabled?: boolean
}

const sortOptions = [
  { value: 'currentEloRating', label: 'Current ELO Rating' },
  { value: 'peakEloRating', label: 'Peak ELO Rating' },
  { value: 'name', label: 'Player Name' },
  { value: 'experience', label: 'Experience' },
] as const

export function PlayerSort({ sort, onSortChange, disabled = false }: PlayerSortProps) {
  const handleFieldChange = (field: string) => {
    onSortChange({
      ...sort,
      field: field as PlayerSortType['field']
    })
  }

  const handleDirectionToggle = () => {
    onSortChange({
      ...sort,
      direction: sort.direction === 'desc' ? 'asc' : 'desc'
    })
  }

  const DirectionIcon = sort.direction === 'desc' ? ArrowDown : ArrowUp

  return (
    <div className="flex items-center gap-2">
      <Select value={sort.field} onValueChange={handleFieldChange} disabled={disabled}>
        <SelectTrigger className="w-48">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {sortOptions.map(option => (
            <SelectItem key={option.value} value={option.value}>
              {option.label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      
      <Button
        variant="outline"
        size="sm"
        onClick={handleDirectionToggle}
        disabled={disabled}
        className="px-3"
      >
        <DirectionIcon className="h-4 w-4" />
      </Button>
    </div>
  )
}