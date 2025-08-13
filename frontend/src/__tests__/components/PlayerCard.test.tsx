import { render, screen } from '@testing-library/react'
import { PlayerCard } from '@/components/PlayerCard'
import type { Player } from '@/types/player'

const mockPlayer: Player = {
  id: 1,
  espnId: '123',
  name: 'Josh Allen',
  position: 'QB',
  team: {
    id: 1,
    name: 'Bills',
    abbreviation: 'BUF',
    city: 'Buffalo',
    primaryColor: '#00338D',
    secondaryColor: '#C60C30'
  },
  jerseyNumber: 17,
  heightInches: 77,
  weightLbs: 237,
  experience: 6,
  currentEloRating: 1650,
  peakEloRating: 1720,
  createdAt: '2024-01-01T00:00:00Z',
  updatedAt: '2024-01-01T00:00:00Z'
}

describe('PlayerCard', () => {
  it('renders player information correctly', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    expect(screen.getByText('Josh Allen')).toBeInTheDocument()
    expect(screen.getByText('Buffalo Bills • #17')).toBeInTheDocument()
    expect(screen.getByText('QB')).toBeInTheDocument()
    expect(screen.getByText('1650')).toBeInTheDocument()
  })
  
  it('displays ELO rating prominently', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    const eloRating = screen.getByText('1650')
    expect(eloRating).toHaveClass('text-xl', 'font-bold', 'text-primary')
  })
  
  it('shows peak ELO rating', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    expect(screen.getByText('Peak ELO')).toBeInTheDocument()
    expect(screen.getByText('1720')).toBeInTheDocument()
  })
  
  it('displays player physical stats', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    expect(screen.getByText('Exp: 6 yrs')).toBeInTheDocument()
    expect(screen.getByText('77" • 237 lbs')).toBeInTheDocument()
  })
  
  it('shows position badge with correct styling', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    const positionBadge = screen.getByText('QB')
    expect(positionBadge).toBeInTheDocument()
    // QB should have red color class
    expect(positionBadge.closest('.bg-red-100')).toBeInTheDocument()
  })
  
  it('calculates and displays weekly projection', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    expect(screen.getByText('Weekly Projection')).toBeInTheDocument()
    // Should display calculated projection (1650 * 0.015 = 24.8)
    expect(screen.getByText('24.8 pts')).toBeInTheDocument()
  })
  
  it('handles missing team information gracefully', () => {
    const playerWithoutTeam = { ...mockPlayer, team: null }
    
    render(<PlayerCard player={playerWithoutTeam} />)
    
    expect(screen.getByText('Josh Allen')).toBeInTheDocument()
    // Should still render the card without crashing
    expect(screen.getByText('QB')).toBeInTheDocument()
  })
  
  it('handles missing jersey number gracefully', () => {
    const playerWithoutJersey = { ...mockPlayer, jerseyNumber: null }
    
    render(<PlayerCard player={playerWithoutJersey} />)
    
    expect(screen.getByText('Josh Allen')).toBeInTheDocument()
    expect(screen.getByText('Buffalo Bills')).toBeInTheDocument()
  })
  
  it('applies hover effect styling', () => {
    render(<PlayerCard player={mockPlayer} />)
    
    const card = screen.getByText('Josh Allen').closest('.hover\\:shadow-lg')
    expect(card).toBeInTheDocument()
    expect(card).toHaveClass('transition-shadow', 'cursor-pointer')
  })
})