import { render, screen } from '@testing-library/react'
import { EloChart } from '@/components/EloChart'

const mockEloData = [
  { 
    week: 1, 
    season: 2024, 
    eloRating: 1520, 
    performanceScore: 0.65, 
    opponentTeam: { abbreviation: 'DAL' } 
  },
  { 
    week: 2, 
    season: 2024, 
    eloRating: 1545, 
    performanceScore: 0.78, 
    opponentTeam: { abbreviation: 'NYG' } 
  },
  { 
    week: 3, 
    season: 2024, 
    eloRating: 1532, 
    performanceScore: 0.45, 
    opponentTeam: { abbreviation: 'PHI' } 
  },
]

describe('EloChart', () => {
  it('renders chart with correct title', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText('ELO Rating History - Josh Allen')).toBeInTheDocument()
  })
  
  it('displays tracking information', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText(/Tracking rating changes over the last 3 games/)).toBeInTheDocument()
  })
  
  it('renders the chart components', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByTestId('line-chart')).toBeInTheDocument()
    expect(screen.getByTestId('line')).toBeInTheDocument()
    expect(screen.getByTestId('x-axis')).toBeInTheDocument()
    expect(screen.getByTestId('y-axis')).toBeInTheDocument()
  })
  
  it('displays current ELO rating', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText(/Current:/)).toBeInTheDocument()
    expect(screen.getByText(/1532/)).toBeInTheDocument() // Latest rating
  })
  
  it('calculates and displays peak ELO', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText(/Peak:/)).toBeInTheDocument()
    expect(screen.getByText(/1545/)).toBeInTheDocument() // Highest rating
  })
  
  it('calculates and displays ELO change', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText(/Change:/)).toBeInTheDocument()
    // Change from first to last: 1532 - 1520 = 12
    expect(screen.getByText(/12/)).toBeInTheDocument()
  })
  
  it('handles empty data gracefully', () => {
    render(
      <EloChart 
        data={[]} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText('ELO Rating History - Josh Allen')).toBeInTheDocument()
    expect(screen.getByTestId('line-chart')).toBeInTheDocument()
  })
  
  it('handles single data point', () => {
    const singleDataPoint = [mockEloData[0]]
    
    render(
      <EloChart 
        data={singleDataPoint} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    expect(screen.getByText('ELO Rating History - Josh Allen')).toBeInTheDocument()
    expect(screen.getByText(/Current:/)).toBeInTheDocument()
    expect(screen.getByText(/Change:/)).toBeInTheDocument()
    expect(screen.getByText(/0/)).toBeInTheDocument() // No change with single point
  })
  
  it('displays position-specific baseline reference', () => {
    render(
      <EloChart 
        data={mockEloData} 
        playerName="Josh Allen" 
        position="QB" 
      />
    )
    
    // Reference lines should be present (mocked as divs)
    expect(screen.getAllByTestId('reference-line')).toHaveLength(2) // Baseline and average
  })
})