'use client'

import { useState, useEffect, useCallback } from 'react'
import { apiService, convertApiPlayerToPlayer, type ApiPlayer } from '@/lib/api'
import type { Player, PlayerFilter, PlayerSort } from '@/types/player'

interface UsePlayersResult {
  players: Player[]
  loading: boolean
  error: string | null
  totalElements: number
  totalPages: number
  currentPage: number
  refetch: () => void
}

interface UsePlayersParams {
  filters?: PlayerFilter
  sort?: PlayerSort
  search?: string
  season?: 'current' | '2023' | 'alltime'
  page?: number
  size?: number
}

export function usePlayers(params: UsePlayersParams = {}): UsePlayersResult {
  const [players, setPlayers] = useState<Player[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [totalElements, setTotalElements] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [currentPage, setCurrentPage] = useState(0)

  const fetchPlayers = useCallback(async () => {
    try {
      setLoading(true)
      setError(null)

      const apiParams = {
        position: params.filters?.position?.[0], // Take first position if multiple
        minElo: params.filters?.minElo,
        maxElo: params.filters?.maxElo,
        search: params.search,
        season: params.season || 'current',
        page: params.page || 0,
        size: params.size || 20,
        sortBy: params.sort?.field === 'eloRating' ? 'currentEloRating' : params.sort?.field,
        sortDir: params.sort?.direction || 'desc'
      }

      const response = await apiService.getPlayers(apiParams)
      
      // Convert API players to frontend format
      const convertedPlayers = response.content.map(convertApiPlayerToPlayer)
      
      setPlayers(convertedPlayers)
      setTotalElements(response.totalElements)
      setTotalPages(response.totalPages)
      setCurrentPage(response.number)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to fetch players')
      setPlayers([])
    } finally {
      setLoading(false)
    }
  }, [params.filters, params.sort, params.search, params.season, params.page, params.size])

  useEffect(() => {
    fetchPlayers()
  }, [fetchPlayers])

  return {
    players,
    loading,
    error,
    totalElements,
    totalPages,
    currentPage,
    refetch: fetchPlayers
  }
}

interface UsePlayerDetailResult {
  player: Player | null
  loading: boolean
  error: string | null
}

export function usePlayerDetail(playerId: number | null): UsePlayerDetailResult {
  const [player, setPlayer] = useState<Player | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!playerId) {
      setPlayer(null)
      return
    }

    const fetchPlayer = async () => {
      try {
        setLoading(true)
        setError(null)
        
        const apiPlayer = await apiService.getPlayerDetail(playerId)
        if (apiPlayer) {
          setPlayer(convertApiPlayerToPlayer(apiPlayer))
        } else {
          setPlayer(null)
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to fetch player')
        setPlayer(null)
      } finally {
        setLoading(false)
      }
    }

    fetchPlayer()
  }, [playerId])

  return { player, loading, error }
}

interface UseApiHealthResult {
  isHealthy: boolean
  checking: boolean
}

export function useApiHealth(): UseApiHealthResult {
  const [isHealthy, setIsHealthy] = useState(false)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    const checkHealth = async () => {
      try {
        const healthy = await apiService.checkHealth()
        setIsHealthy(healthy)
      } catch {
        setIsHealthy(false)
      } finally {
        setChecking(false)
      }
    }

    checkHealth()
    
    // Check health every 30 seconds
    const interval = setInterval(checkHealth, 30000)
    return () => clearInterval(interval)
  }, [])

  return { isHealthy, checking }
}