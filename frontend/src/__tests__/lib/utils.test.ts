import { 
  formatEloRating, 
  formatFantasyPoints, 
  getPositionColor, 
  getTrendIcon, 
  calculateTrend 
} from '@/lib/utils'

describe('Utils', () => {
  describe('formatEloRating', () => {
    it('should round ELO rating to nearest integer', () => {
      expect(formatEloRating(1523.7)).toBe('1524')
      expect(formatEloRating(1523.3)).toBe('1523')
      expect(formatEloRating(1500.0)).toBe('1500')
    })
  })

  describe('formatFantasyPoints', () => {
    it('should format fantasy points to one decimal place', () => {
      expect(formatFantasyPoints(23.456)).toBe('23.5')
      expect(formatFantasyPoints(15.0)).toBe('15.0')
      expect(formatFantasyPoints(8.99)).toBe('9.0')
    })
  })

  describe('getPositionColor', () => {
    it('should return correct colors for each position', () => {
      expect(getPositionColor('QB')).toBe('bg-red-100 text-red-800')
      expect(getPositionColor('RB')).toBe('bg-green-100 text-green-800')
      expect(getPositionColor('WR')).toBe('bg-blue-100 text-blue-800')
      expect(getPositionColor('TE')).toBe('bg-yellow-100 text-yellow-800')
      expect(getPositionColor('K')).toBe('bg-purple-100 text-purple-800')
      expect(getPositionColor('DST')).toBe('bg-gray-100 text-gray-800')
    })

    it('should return default color for unknown position', () => {
      expect(getPositionColor('UNKNOWN')).toBe('bg-gray-100 text-gray-800')
      expect(getPositionColor('')).toBe('bg-gray-100 text-gray-800')
    })
  })

  describe('getTrendIcon', () => {
    it('should return correct icons for each trend', () => {
      expect(getTrendIcon('UP')).toBe('↗️')
      expect(getTrendIcon('DOWN')).toBe('↘️')
      expect(getTrendIcon('STABLE')).toBe('➡️')
    })

    it('should return default icon for invalid trend', () => {
      expect(getTrendIcon('INVALID' as any)).toBe('➡️')
    })
  })

  describe('calculateTrend', () => {
    it('should return STABLE for insufficient data', () => {
      expect(calculateTrend([])).toBe('STABLE')
      expect(calculateTrend([1500])).toBe('STABLE')
    })

    it('should calculate UP trend correctly', () => {
      const risingRatings = [1500, 1510, 1525, 1540]
      expect(calculateTrend(risingRatings)).toBe('UP')
    })

    it('should calculate DOWN trend correctly', () => {
      const fallingRatings = [1600, 1580, 1565, 1545]
      expect(calculateTrend(fallingRatings)).toBe('DOWN')
    })

    it('should calculate STABLE trend correctly', () => {
      const stableRatings = [1500, 1505, 1502, 1508]
      expect(calculateTrend(stableRatings)).toBe('STABLE')
    })

    it('should only consider last 4 ratings', () => {
      // First part shows decline, but last 4 show rise
      const mixedRatings = [1600, 1580, 1560, 1540, 1550, 1565, 1575, 1585]
      expect(calculateTrend(mixedRatings)).toBe('UP')
    })

    it('should handle edge case of exactly 10 point difference', () => {
      const exactUpTrend = [1500, 1505, 1508, 1510]
      const exactDownTrend = [1510, 1505, 1502, 1500]
      
      expect(calculateTrend(exactUpTrend)).toBe('STABLE') // 10 is not > 10
      expect(calculateTrend(exactDownTrend)).toBe('STABLE') // -10 is not < -10
    })

    it('should handle exactly 11 point difference', () => {
      const upTrend = [1500, 1505, 1508, 1511]
      const downTrend = [1511, 1505, 1502, 1500]
      
      expect(calculateTrend(upTrend)).toBe('UP') // 11 > 10
      expect(calculateTrend(downTrend)).toBe('DOWN') // -11 < -10
    })
  })
})