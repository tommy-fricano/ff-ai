export interface Player {
  id: number;
  espnId: string;
  name: string;
  position: PlayerPosition;
  team: Team;
  jerseyNumber: number;
  heightInches: number;
  weightLbs: number;
  experience: number;
  currentEloRating: number;
  peakEloRating: number;
  createdAt: string;
  updatedAt: string;
}

export interface PlayerDetail extends Player {
  eloHistory: EloHistoryEntry[];
  recentStats: GameStatistics[];
  projections: PlayerProjection;
  matchupAnalysis: MatchupAnalysis;
}

export interface EloHistoryEntry {
  id: number;
  week: number;
  season: number;
  eloRating: number;
  performanceScore: number;
  opponentTeam: Team;
  gameDate: string;
}

export interface GameStatistics {
  id: number;
  gameId: string;
  week: number;
  season: number;
  snapsPlayed: number;
  fantasyPoints: number;
  
  // QB Stats
  passingAttempts: number;
  passingCompletions: number;
  passingYards: number;
  passingTouchdowns: number;
  interceptions: number;
  passerRating: number;
  airYards: number;
  
  // Rushing Stats
  rushingAttempts: number;
  rushingYards: number;
  rushingTouchdowns: number;
  goalLineCarries: number;
  
  // Receiving Stats
  targets: number;
  receptions: number;
  receivingYards: number;
  receivingTouchdowns: number;
  yardsAfterCatch: number;
  redZoneTargets: number;
}

export interface Team {
  id: number;
  name: string;
  abbreviation: string;
  city: string;
  primaryColor: string;
  secondaryColor: string;
}

export interface PlayerProjection {
  weeklyProjection: number;
  seasonProjection: number;
  consistency: number;
  breakoutPotential: number;
}

export interface MatchupAnalysis {
  difficulty: 'EASY' | 'AVERAGE' | 'HARD';
  projectedFantasyPoints: number;
  confidenceInterval: [number, number];
  keyFactors: string[];
}

export interface PlayerFilter {
  position?: PlayerPosition[];
  team?: string[];
  minElo?: number;
  maxElo?: number;
  availability?: AvailabilityStatus[];
  matchupDifficulty?: MatchupDifficulty[];
  trendDirection?: TrendDirection[];
}

export interface PlayerSort {
  field: 'currentEloRating' | 'peakEloRating' | 'name' | 'experience';
  direction: 'asc' | 'desc';
}

export type PlayerPosition = 'QB' | 'RB' | 'WR' | 'TE' | 'K' | 'DST';
export type AvailabilityStatus = 'AVAILABLE' | 'QUESTIONABLE' | 'OUT' | 'BYE';
export type MatchupDifficulty = 'EASY' | 'AVERAGE' | 'HARD';
export type TrendDirection = 'UP' | 'DOWN' | 'STABLE';