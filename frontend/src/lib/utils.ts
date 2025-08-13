import { type ClassValue, clsx } from "clsx"
import { twMerge } from "tailwind-merge"

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

export function formatEloRating(rating: number): string {
  return Math.round(rating).toString()
}

// Get ELO tier label for display
export function getEloTier(rating: number): string {
  if (rating >= 1800) return 'Elite'
  if (rating >= 1650) return 'High'
  if (rating >= 1500) return 'Mid'
  if (rating >= 1350) return 'Low'
  return 'Developing'
}

// Get ELO color class for consistent theming
export function getEloColorClass(rating: number): string {
  if (rating >= 1800) return 'text-ff-emerald'
  if (rating >= 1650) return 'text-ff-blue'
  if (rating >= 1500) return 'text-ff-purple'
  if (rating >= 1350) return 'text-ff-amber'
  return 'text-ff-text-secondary'
}

export function formatFantasyPoints(points: number): string {
  return points.toFixed(1)
}

export function getPositionColor(position: string): string {
  const colors = {
    QB: 'bg-red-100 text-red-800',
    RB: 'bg-green-100 text-green-800',
    WR: 'bg-blue-100 text-blue-800',
    TE: 'bg-yellow-100 text-yellow-800',
    K: 'bg-purple-100 text-purple-800',
    DST: 'bg-gray-100 text-gray-800',
  }
  return colors[position as keyof typeof colors] || 'bg-gray-100 text-gray-800'
}

export function getTrendIcon(trend: 'UP' | 'DOWN' | 'STABLE'): string {
  switch (trend) {
    case 'UP': return '↗️'
    case 'DOWN': return '↘️'
    case 'STABLE': return '➡️'
    default: return '➡️'
  }
}

export function calculateTrend(recentRatings: number[]): 'UP' | 'DOWN' | 'STABLE' {
  if (recentRatings.length < 2) return 'STABLE'
  
  const recent = recentRatings.slice(-4) // Last 4 weeks
  const first = recent[0]
  const last = recent[recent.length - 1]
  const diff = last - first
  
  // Adjusted thresholds for realistic ELO ranges
  if (diff > 25) return 'UP'    // 25+ ELO gain is significant
  if (diff < -25) return 'DOWN' // 25+ ELO loss is significant
  return 'STABLE'
}