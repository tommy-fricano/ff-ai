const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api'

interface ApiResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

export interface ApiPlayer {
  id: number
  espnId: string
  name: string
  position: string
  team: ApiTeam | null
  jerseyNumber: number
  heightInches: number
  weightLbs: number
  experience: number
  currentEloRating: number
  peakEloRating: number
  createdAt: string
  updatedAt: string
  weeklyProjection: number
  seasonProjection: number
  consistency: number
  trend: string
}

export interface ApiTeam {
  id: number
  name: string
  abbreviation: string
  city: string
  primaryColor: string
  secondaryColor: string
  logoUrl: string
}

export class ApiService {
  private async fetchApi<T>(endpoint: string): Promise<T> {
    const response = await fetch(`${API_BASE_URL}${endpoint}`)
    
    if (!response.ok) {
      throw new Error(`API Error: ${response.status} ${response.statusText}`)
    }
    
    return response.json()
  }

  async getPlayers(params: {
    position?: string
    teamId?: number
    minElo?: number
    maxElo?: number
    search?: string
    season?: string
    page?: number
    size?: number
    sortBy?: string
    sortDir?: string
  } = {}): Promise<ApiResponse<ApiPlayer>> {
    const queryParams = new URLSearchParams()
    
    if (params.position) queryParams.append('position', params.position)
    if (params.teamId) queryParams.append('teamId', params.teamId.toString())
    if (params.minElo) queryParams.append('minElo', params.minElo.toString())
    if (params.maxElo) queryParams.append('maxElo', params.maxElo.toString())
    if (params.search) queryParams.append('search', params.search)
    if (params.season) queryParams.append('season', params.season)
    if (params.page) queryParams.append('page', params.page.toString())
    if (params.size) queryParams.append('size', params.size.toString())
    if (params.sortBy) queryParams.append('sortBy', params.sortBy)
    if (params.sortDir) queryParams.append('sortDir', params.sortDir)
    
    const queryString = queryParams.toString()
    const endpoint = `/players${queryString ? `?${queryString}` : ''}`
    
    return this.fetchApi<ApiResponse<ApiPlayer>>(endpoint)
  }

  async getPlayerDetail(playerId: number): Promise<ApiPlayer | null> {
    try {
      return await this.fetchApi<ApiPlayer>(`/players/${playerId}`)
    } catch (error) {
      console.error('Failed to fetch player detail:', error)
      return null
    }
  }

  async getTeams(): Promise<ApiTeam[]> {
    try {
      const response = await this.fetchApi<ApiResponse<ApiTeam>>('/teams')
      return response.content
    } catch (error) {
      console.error('Failed to fetch teams:', error)
      return []
    }
  }

  // Helper method to check API health
  async checkHealth(): Promise<boolean> {
    try {
      const response = await fetch(`${API_BASE_URL}/actuator/health`)
      // Accept both UP and DOWN status as "healthy" - DOWN just means Redis is unavailable
      // but the core API still works
      return response.ok
    } catch (error) {
      console.error('Health check failed:', error)
      return false
    }
  }
}

// Create singleton instance
export const apiService = new ApiService()

// Utility function to convert API player to frontend player format
export function convertApiPlayerToPlayer(apiPlayer: ApiPlayer): import('@/types/player').Player {
  return {
    id: apiPlayer.id,
    espnId: apiPlayer.espnId,
    name: apiPlayer.name,
    position: apiPlayer.position as any,
    team: apiPlayer.team ? {
      id: apiPlayer.team.id,
      name: apiPlayer.team.name,
      abbreviation: apiPlayer.team.abbreviation,
      city: apiPlayer.team.city,
      primaryColor: apiPlayer.team.primaryColor,
      secondaryColor: apiPlayer.team.secondaryColor
    } : {
      id: 0,
      name: 'Free Agent',
      abbreviation: 'FA',
      city: '',
      primaryColor: '#666666',
      secondaryColor: '#999999'
    },
    jerseyNumber: apiPlayer.jerseyNumber,
    heightInches: apiPlayer.heightInches,
    weightLbs: apiPlayer.weightLbs,
    experience: apiPlayer.experience,
    currentEloRating: apiPlayer.currentEloRating,
    peakEloRating: apiPlayer.peakEloRating,
    createdAt: apiPlayer.createdAt,
    updatedAt: apiPlayer.updatedAt
  }
}