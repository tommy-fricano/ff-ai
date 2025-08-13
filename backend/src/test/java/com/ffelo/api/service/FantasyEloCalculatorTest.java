package com.ffelo.api.service;

import com.ffelo.api.model.GameStatistics;
import com.ffelo.api.model.PlayerPosition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class FantasyEloCalculatorTest {
    
    private FantasyEloCalculator calculator;
    
    @BeforeEach
    void setUp() {
        calculator = new FantasyEloCalculator();
    }
    
    @Test
    @DisplayName("Calculate expected score - equal ratings should return 0.5")
    void testCalculateExpectedScore_EqualRatings() {
        BigDecimal playerRating = new BigDecimal("1500");
        BigDecimal opponentRating = new BigDecimal("1500");
        
        double expectedScore = calculator.calculateExpectedScore(playerRating, opponentRating);
        
        assertEquals(0.5, expectedScore, 0.001);
    }
    
    @Test
    @DisplayName("Calculate expected score - higher rated player should have higher expected score")
    void testCalculateExpectedScore_HigherRatedPlayer() {
        BigDecimal playerRating = new BigDecimal("1600");
        BigDecimal opponentRating = new BigDecimal("1500");
        
        double expectedScore = calculator.calculateExpectedScore(playerRating, opponentRating);
        
        assertTrue(expectedScore > 0.5);
        assertTrue(expectedScore < 1.0);
    }
    
    @Test
    @DisplayName("Update rating - good performance should increase rating")
    void testUpdateRating_GoodPerformance() {
        BigDecimal currentRating = new BigDecimal("1500");
        BigDecimal kFactor = new BigDecimal("20");
        BigDecimal actualScore = new BigDecimal("0.8"); // Good performance
        double expectedScore = 0.5; // Expected average
        
        BigDecimal newRating = calculator.updateRating(currentRating, kFactor, actualScore, expectedScore);
        
        assertTrue(newRating.compareTo(currentRating) > 0);
    }
    
    @Test
    @DisplayName("Update rating - poor performance should decrease rating")
    void testUpdateRating_PoorPerformance() {
        BigDecimal currentRating = new BigDecimal("1500");
        BigDecimal kFactor = new BigDecimal("20");
        BigDecimal actualScore = new BigDecimal("0.2"); // Poor performance
        double expectedScore = 0.5; // Expected average
        
        BigDecimal newRating = calculator.updateRating(currentRating, kFactor, actualScore, expectedScore);
        
        assertTrue(newRating.compareTo(currentRating) < 0);
    }
    
    @Test
    @DisplayName("QB performance score calculation")
    void testCalculatePerformanceScore_QB() {
        GameStatistics stats = new GameStatistics();
        stats.setPassingYards(300);
        stats.setPassingTouchdowns(3);
        stats.setInterceptions(0);
        stats.setPassingAttempts(35);
        stats.setPassingCompletions(25);
        stats.setRushingYards(20);
        stats.setRushingTouchdowns(1);
        
        BigDecimal performanceScore = calculator.calculatePerformanceScore(stats, PlayerPosition.QB);
        
        assertNotNull(performanceScore);
        assertTrue(performanceScore.compareTo(new BigDecimal("0.5")) > 0); // Should be above neutral
        assertTrue(performanceScore.compareTo(new BigDecimal("2.0")) <= 0); // Should be within bounds
    }
    
    @Test
    @DisplayName("RB performance score calculation")
    void testCalculatePerformanceScore_RB() {
        GameStatistics stats = new GameStatistics();
        stats.setRushingYards(120);
        stats.setRushingTouchdowns(2);
        stats.setRushingAttempts(25);
        stats.setReceptions(5);
        stats.setReceivingYards(40);
        stats.setReceivingTouchdowns(0);
        stats.setGoalLineCarries(3);
        
        BigDecimal performanceScore = calculator.calculatePerformanceScore(stats, PlayerPosition.RB);
        
        assertNotNull(performanceScore);
        assertTrue(performanceScore.compareTo(new BigDecimal("0.5")) > 0); // Should be above neutral
    }
    
    @Test
    @DisplayName("WR performance score calculation")
    void testCalculatePerformanceScore_WR() {
        GameStatistics stats = new GameStatistics();
        stats.setReceptions(8);
        stats.setReceivingYards(110);
        stats.setReceivingTouchdowns(1);
        stats.setTargets(12);
        stats.setRedZoneTargets(2);
        stats.setAirYards(90);
        
        BigDecimal performanceScore = calculator.calculatePerformanceScore(stats, PlayerPosition.WR);
        
        assertNotNull(performanceScore);
        assertTrue(performanceScore.compareTo(new BigDecimal("0.5")) > 0); // Should be above neutral
    }
    
    @Test
    @DisplayName("K-factor calculation - rookie should have higher K-factor")
    void testCalculateKFactor_Rookie() {
        FantasyEloCalculator.PlayerContext context = new FantasyEloCalculator.PlayerContext();
        context.setExperienceLevel(1); // Rookie
        context.setReturningFromInjury(false);
        context.setPlayoffWeek(false);
        context.setOpposingDefenseRanking(16); // Average defense
        
        BigDecimal kFactor = calculator.calculateKFactor(context);
        
        assertTrue(kFactor.compareTo(new BigDecimal("20")) > 0); // Should be higher than base
    }
    
    @Test
    @DisplayName("K-factor calculation - playoff week should increase K-factor")
    void testCalculateKFactor_PlayoffWeek() {
        FantasyEloCalculator.PlayerContext context = new FantasyEloCalculator.PlayerContext();
        context.setExperienceLevel(5); // Veteran
        context.setReturningFromInjury(false);
        context.setPlayoffWeek(true); // Playoff week
        context.setOpposingDefenseRanking(16);
        
        BigDecimal kFactor = calculator.calculateKFactor(context);
        
        assertTrue(kFactor.compareTo(new BigDecimal("20")) > 0); // Should be higher than base
    }
    
    @Test
    @DisplayName("Performance score should never be negative")
    void testPerformanceScore_NeverNegative() {
        GameStatistics badStats = new GameStatistics();
        badStats.setPassingYards(50); // Very poor performance
        badStats.setPassingTouchdowns(0);
        badStats.setInterceptions(4);
        
        BigDecimal performanceScore = calculator.calculatePerformanceScore(badStats, PlayerPosition.QB);
        
        assertTrue(performanceScore.compareTo(BigDecimal.ZERO) >= 0);
    }
    
    @Test
    @DisplayName("Performance score should be capped at maximum")
    void testPerformanceScore_CappedAtMaximum() {
        GameStatistics amazingStats = new GameStatistics();
        amazingStats.setPassingYards(500); // Amazing performance
        amazingStats.setPassingTouchdowns(6);
        amazingStats.setInterceptions(0);
        amazingStats.setRushingYards(100);
        amazingStats.setRushingTouchdowns(2);
        amazingStats.setPassingAttempts(30);
        amazingStats.setPassingCompletions(28);
        
        BigDecimal performanceScore = calculator.calculatePerformanceScore(amazingStats, PlayerPosition.QB);
        
        assertTrue(performanceScore.compareTo(new BigDecimal("2.0")) <= 0);
    }
}