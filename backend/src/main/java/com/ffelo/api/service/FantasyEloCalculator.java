package com.ffelo.api.service;

import com.ffelo.api.model.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class FantasyEloCalculator {
    
    private static final BigDecimal BASE_K_FACTOR = new BigDecimal("20.0");
    private static final BigDecimal ELO_SCALE_FACTOR = new BigDecimal("400.0");
    private static final BigDecimal NEUTRAL_PERFORMANCE = new BigDecimal("0.5");
    
    // Statistical averages for normalization (2024 NFL season data)
    private static final BigDecimal QB_PASSING_YARDS_AVG = new BigDecimal("275.0");
    private static final BigDecimal QB_PASSING_YARDS_STD = new BigDecimal("80.0");
    private static final BigDecimal RB_RUSHING_YARDS_AVG = new BigDecimal("87.5");
    private static final BigDecimal RB_RUSHING_YARDS_STD = new BigDecimal("45.0");
    private static final BigDecimal WR_RECEPTIONS_AVG = new BigDecimal("6.5");
    private static final BigDecimal WR_RECEPTIONS_STD = new BigDecimal("3.5");
    private static final BigDecimal TE_RECEPTIONS_AVG = new BigDecimal("4.5");
    private static final BigDecimal TE_RECEPTIONS_STD = new BigDecimal("2.8");
    
    public double calculateExpectedScore(BigDecimal playerRating, BigDecimal opponentRating) {
        BigDecimal ratingDiff = opponentRating.subtract(playerRating);
        BigDecimal scaledDiff = ratingDiff.divide(ELO_SCALE_FACTOR, 10, RoundingMode.HALF_UP);
        double powerResult = Math.pow(10, scaledDiff.doubleValue());
        return 1.0 / (1.0 + powerResult);
    }
    
    public BigDecimal updateRating(BigDecimal currentRating, BigDecimal kFactor, 
                                  BigDecimal actualScore, double expectedScore) {
        BigDecimal expectedScoreDecimal = BigDecimal.valueOf(expectedScore);
        BigDecimal scoreDifference = actualScore.subtract(expectedScoreDecimal);
        BigDecimal ratingChange = kFactor.multiply(scoreDifference);
        return currentRating.add(ratingChange).setScale(2, RoundingMode.HALF_UP);
    }
    
    public BigDecimal calculatePerformanceScore(GameStatistics stats, PlayerPosition position) {
        BigDecimal baseScore = NEUTRAL_PERFORMANCE;
        
        switch (position) {
            case QB:
                return calculateQBPerformanceScore(stats, baseScore);
            case RB:
                return calculateRBPerformanceScore(stats, baseScore);
            case WR:
                return calculateWRPerformanceScore(stats, baseScore);
            case TE:
                return calculateTEPerformanceScore(stats, baseScore);
            default:
                return baseScore;
        }
    }
    
    private BigDecimal calculateQBPerformanceScore(GameStatistics stats, BigDecimal baseScore) {
        BigDecimal score = baseScore;
        
        // Passing yards contribution (normalized)
        if (stats.getPassingYards() != null && stats.getPassingYards() > 0) {
            BigDecimal passYardScore = normalizeStatistic(
                new BigDecimal(stats.getPassingYards()), 
                QB_PASSING_YARDS_AVG, 
                QB_PASSING_YARDS_STD
            );
            score = score.add(passYardScore);
        }
        
        // Touchdown contributions (heavily weighted)
        if (stats.getPassingTouchdowns() != null) {
            BigDecimal tdScore = new BigDecimal(stats.getPassingTouchdowns()).multiply(new BigDecimal("0.3"));
            score = score.add(tdScore);
        }
        
        if (stats.getRushingTouchdowns() != null) {
            BigDecimal rushTdScore = new BigDecimal(stats.getRushingTouchdowns()).multiply(new BigDecimal("0.4"));
            score = score.add(rushTdScore);
        }
        
        // Interception penalty
        if (stats.getInterceptions() != null) {
            BigDecimal intPenalty = new BigDecimal(stats.getInterceptions()).multiply(new BigDecimal("-0.25"));
            score = score.add(intPenalty);
        }
        
        // Completion percentage bonus
        if (stats.getPassingAttempts() != null && stats.getPassingAttempts() > 0 && 
            stats.getPassingCompletions() != null) {
            BigDecimal completionPct = new BigDecimal(stats.getPassingCompletions())
                .divide(new BigDecimal(stats.getPassingAttempts()), 4, RoundingMode.HALF_UP);
            if (completionPct.compareTo(new BigDecimal("0.6")) > 0) {
                BigDecimal completionBonus = completionPct.subtract(new BigDecimal("0.6"))
                    .multiply(new BigDecimal("0.2"));
                score = score.add(completionBonus);
            }
        }
        
        // Mobile QB bonus
        if (stats.getRushingYards() != null && stats.getRushingYards() > 0) {
            BigDecimal rushingBonus = new BigDecimal(stats.getRushingYards()).multiply(new BigDecimal("0.01"));
            score = score.add(rushingBonus);
        }
        
        return score.max(BigDecimal.ZERO).min(new BigDecimal("2.0"));
    }
    
    private BigDecimal calculateRBPerformanceScore(GameStatistics stats, BigDecimal baseScore) {
        BigDecimal score = baseScore;
        
        // Rushing yards (normalized)
        if (stats.getRushingYards() != null && stats.getRushingYards() > 0) {
            BigDecimal rushYardScore = normalizeStatistic(
                new BigDecimal(stats.getRushingYards()), 
                RB_RUSHING_YARDS_AVG, 
                RB_RUSHING_YARDS_STD
            );
            score = score.add(rushYardScore);
        }
        
        // PPR value
        if (stats.getReceptions() != null) {
            BigDecimal pprScore = new BigDecimal(stats.getReceptions()).multiply(new BigDecimal("0.15"));
            score = score.add(pprScore);
        }
        
        // Goal line carries (high TD probability)
        if (stats.getGoalLineCarries() != null) {
            BigDecimal goalLineScore = new BigDecimal(stats.getGoalLineCarries()).multiply(new BigDecimal("0.2"));
            score = score.add(goalLineScore);
        }
        
        // Pass-catching backs versatility bonus
        if (stats.getReceivingYards() != null && stats.getReceivingYards() > 0) {
            score = score.add(new BigDecimal("0.1"));
        }
        
        // Touchdowns
        if (stats.getRushingTouchdowns() != null) {
            score = score.add(new BigDecimal(stats.getRushingTouchdowns()).multiply(new BigDecimal("0.4")));
        }
        if (stats.getReceivingTouchdowns() != null) {
            score = score.add(new BigDecimal(stats.getReceivingTouchdowns()).multiply(new BigDecimal("0.4")));
        }
        
        return score.max(BigDecimal.ZERO).min(new BigDecimal("2.0"));
    }
    
    private BigDecimal calculateWRPerformanceScore(GameStatistics stats, BigDecimal baseScore) {
        BigDecimal score = baseScore;
        
        // Reception score (normalized)
        if (stats.getReceptions() != null && stats.getReceptions() > 0) {
            BigDecimal receptionScore = normalizeStatistic(
                new BigDecimal(stats.getReceptions()), 
                WR_RECEPTIONS_AVG, 
                WR_RECEPTIONS_STD
            );
            score = score.add(receptionScore);
        }
        
        // Target share (crucial for WRs)
        if (stats.getTargets() != null && stats.getTargets() > 0) {
            // Simplified - assume 35 total team targets per game
            BigDecimal targetShare = new BigDecimal(stats.getTargets())
                .divide(new BigDecimal("35"), 4, RoundingMode.HALF_UP);
            BigDecimal targetShareScore = targetShare.multiply(new BigDecimal("0.3"));
            score = score.add(targetShareScore);
        }
        
        // Air yards (deep threat value)
        if (stats.getAirYards() != null && stats.getAirYards() > 0) {
            BigDecimal airYardsScore = new BigDecimal(stats.getAirYards()).multiply(new BigDecimal("0.005"));
            score = score.add(airYardsScore);
        }
        
        // Red zone targets (TD opportunity)
        if (stats.getRedZoneTargets() != null) {
            BigDecimal redZoneScore = new BigDecimal(stats.getRedZoneTargets()).multiply(new BigDecimal("0.25"));
            score = score.add(redZoneScore);
        }
        
        // Touchdowns
        if (stats.getReceivingTouchdowns() != null) {
            score = score.add(new BigDecimal(stats.getReceivingTouchdowns()).multiply(new BigDecimal("0.4")));
        }
        
        return score.max(BigDecimal.ZERO).min(new BigDecimal("2.0"));
    }
    
    private BigDecimal calculateTEPerformanceScore(GameStatistics stats, BigDecimal baseScore) {
        BigDecimal score = baseScore;
        
        // Reception score (normalized for TE expectations)
        if (stats.getReceptions() != null && stats.getReceptions() > 0) {
            BigDecimal receptionScore = normalizeStatistic(
                new BigDecimal(stats.getReceptions()), 
                TE_RECEPTIONS_AVG, 
                TE_RECEPTIONS_STD
            );
            score = score.add(receptionScore);
        }
        
        // Target value (TEs get fewer targets)
        if (stats.getTargets() != null && stats.getTargets() > 0) {
            BigDecimal targetScore = new BigDecimal(stats.getTargets()).multiply(new BigDecimal("0.2"));
            score = score.add(targetScore);
        }
        
        // Snap count (blocking vs receiving role indication)
        if (stats.getSnapsPlayed() != null && stats.getSnapsPlayed() > 0) {
            BigDecimal snapScore = new BigDecimal(stats.getSnapsPlayed()).multiply(new BigDecimal("0.005"));
            score = score.add(snapScore);
        }
        
        // Touchdowns
        if (stats.getReceivingTouchdowns() != null) {
            score = score.add(new BigDecimal(stats.getReceivingTouchdowns()).multiply(new BigDecimal("0.4")));
        }
        
        return score.max(BigDecimal.ZERO).min(new BigDecimal("2.0"));
    }
    
    private BigDecimal normalizeStatistic(BigDecimal value, BigDecimal mean, BigDecimal standardDeviation) {
        BigDecimal zScore = value.subtract(mean).divide(standardDeviation, 4, RoundingMode.HALF_UP);
        return zScore.multiply(new BigDecimal("0.1")); // Scale factor
    }
    
    public BigDecimal calculateKFactor(PlayerContext context) {
        BigDecimal kFactor = BASE_K_FACTOR;
        
        // Rookie/new players adjust faster
        if (context.getExperienceLevel() < 2) {
            kFactor = kFactor.multiply(new BigDecimal("1.5"));
        }
        
        // Injury recovery period - more volatile
        if (context.isReturningFromInjury()) {
            kFactor = kFactor.multiply(new BigDecimal("1.3"));
        }
        
        // Playoff weeks matter more
        if (context.isPlayoffWeek()) {
            kFactor = kFactor.multiply(new BigDecimal("1.2"));
        }
        
        // Strength of opposing defense affects learning rate
        BigDecimal defenseMultiplier = BigDecimal.ONE.add(
            new BigDecimal(context.getOpposingDefenseRanking() - 16).multiply(new BigDecimal("0.02"))
        );
        
        return kFactor.multiply(defenseMultiplier).setScale(2, RoundingMode.HALF_UP);
    }
    
    // Context class for ELO calculations
    public static class PlayerContext {
        private int experienceLevel;
        private boolean returningFromInjury;
        private boolean playoffWeek;
        private int opposingDefenseRanking;
        
        // Getters and setters
        public int getExperienceLevel() { return experienceLevel; }
        public void setExperienceLevel(int experienceLevel) { this.experienceLevel = experienceLevel; }
        
        public boolean isReturningFromInjury() { return returningFromInjury; }
        public void setReturningFromInjury(boolean returningFromInjury) { this.returningFromInjury = returningFromInjury; }
        
        public boolean isPlayoffWeek() { return playoffWeek; }
        public void setPlayoffWeek(boolean playoffWeek) { this.playoffWeek = playoffWeek; }
        
        public int getOpposingDefenseRanking() { return opposingDefenseRanking; }
        public void setOpposingDefenseRanking(int opposingDefenseRanking) { this.opposingDefenseRanking = opposingDefenseRanking; }
    }
}