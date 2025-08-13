package com.ffelo.api.service;

import com.ffelo.api.model.*;
import com.ffelo.api.repository.PlayerEloHistoryRepository;
import com.ffelo.api.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class EloRatingService {
    
    @Autowired
    private FantasyEloCalculator eloCalculator;
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private PlayerEloHistoryRepository eloHistoryRepository;
    
    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "playerData", key = "'detail:' + #player.id"),
        @CacheEvict(value = "historicalData", key = "'elo-history:' + #player.id"),
        @CacheEvict(value = "projections", key = "'projection:' + #player.id"),
        @CacheEvict(value = "analytics", allEntries = true)
    })
    public void updatePlayerElo(Player player, GamePerformance performance) {
        // 1. Calculate performance score (0.0 to 1.0+)
        BigDecimal performanceScore = eloCalculator.calculatePerformanceScore(
            performance.getStats(), player.getPosition()
        );
        
        // 2. Get opponent defense rating for this position
        BigDecimal opponentRating = getDefensiveRating(performance.getOpponent(), player.getPosition());
        
        // 3. Calculate expected performance
        double expectedScore = eloCalculator.calculateExpectedScore(
            player.getCurrentEloRating(), opponentRating
        );
        
        // 4. Determine K-factor based on context
        BigDecimal kFactor = eloCalculator.calculateKFactor(performance.getContext());
        
        // 5. Apply environmental context
        BigDecimal contextMultiplier = calculateContextMultiplier(performance.getGameContext());
        BigDecimal adjustedPerformanceScore = performanceScore.multiply(contextMultiplier);
        
        // 6. Update rating
        BigDecimal newRating = eloCalculator.updateRating(
            player.getCurrentEloRating(),
            kFactor,
            adjustedPerformanceScore,
            expectedScore
        );
        
        // 7. Update peak rating if necessary
        if (player.getPeakEloRating() == null || newRating.compareTo(player.getPeakEloRating()) > 0) {
            player.setPeakEloRating(newRating);
        }
        
        // 8. Store historical rating for trending
        PlayerEloHistory historyEntry = new PlayerEloHistory();
        historyEntry.setPlayer(player);
        historyEntry.setWeek(performance.getWeek());
        historyEntry.setSeason(performance.getSeason());
        historyEntry.setEloRating(newRating);
        historyEntry.setPerformanceScore(performanceScore);
        historyEntry.setOpponentTeam(performance.getOpponent());
        historyEntry.setGameDate(performance.getGameDate());
        
        eloHistoryRepository.save(historyEntry);
        
        // 9. Update player's current rating
        player.setCurrentEloRating(newRating);
        playerRepository.save(player);
    }
    
    private BigDecimal getDefensiveRating(Team opponent, PlayerPosition position) {
        // Mock implementation - would query team_defense_ratings table
        // For now, return a base rating that varies slightly by team
        BigDecimal baseRating = new BigDecimal("1500.0");
        
        // Add some variation based on team (mock data)
        int teamVariation = opponent.getId().hashCode() % 200 - 100; // -100 to +100
        return baseRating.add(new BigDecimal(teamVariation));
    }
    
    private BigDecimal calculateContextMultiplier(GameContext gameContext) {
        BigDecimal multiplier = BigDecimal.ONE;
        
        if (gameContext == null) {
            return multiplier;
        }
        
        // Weather effects (especially for outdoor games)
        if (gameContext.getWeather() != null) {
            switch (gameContext.getWeather()) {
                case HEAVY_RAIN:
                case SNOW:
                    multiplier = multiplier.multiply(new BigDecimal("0.85"));
                    break;
                case HIGH_WIND:
                    multiplier = multiplier.multiply(new BigDecimal("0.90"));
                    break;
                default:
                    break;
            }
        }
        
        // Prime time games often have different dynamics
        if (gameContext.isPrimeTime()) {
            multiplier = multiplier.multiply(new BigDecimal("1.05"));
        }
        
        // Rest advantages
        if (gameContext.getRestDays() > 10) {
            multiplier = multiplier.multiply(new BigDecimal("1.1")); // Coming off bye week
        } else if (gameContext.getRestDays() < 5) {
            multiplier = multiplier.multiply(new BigDecimal("0.95")); // Short rest
        }
        
        return multiplier;
    }
    
    @Transactional
    public void initializePlayerElo(Player player) {
        if (player.getCurrentEloRating() == null) {
            BigDecimal defaultRating = player.getPosition().getDefaultEloRating();
            player.setCurrentEloRating(defaultRating);
            player.setPeakEloRating(defaultRating);
            playerRepository.save(player);
        }
    }
    
    // Inner classes for data transfer
    public static class GamePerformance {
        private GameStatistics stats;
        private Team opponent;
        private FantasyEloCalculator.PlayerContext context;
        private GameContext gameContext;
        private Integer week;
        private Integer season;
        private LocalDate gameDate;
        
        // Getters and setters
        public GameStatistics getStats() { return stats; }
        public void setStats(GameStatistics stats) { this.stats = stats; }
        
        public Team getOpponent() { return opponent; }
        public void setOpponent(Team opponent) { this.opponent = opponent; }
        
        public FantasyEloCalculator.PlayerContext getContext() { return context; }
        public void setContext(FantasyEloCalculator.PlayerContext context) { this.context = context; }
        
        public GameContext getGameContext() { return gameContext; }
        public void setGameContext(GameContext gameContext) { this.gameContext = gameContext; }
        
        public Integer getWeek() { return week; }
        public void setWeek(Integer week) { this.week = week; }
        
        public Integer getSeason() { return season; }
        public void setSeason(Integer season) { this.season = season; }
        
        public LocalDate getGameDate() { return gameDate; }
        public void setGameDate(LocalDate gameDate) { this.gameDate = gameDate; }
    }
    
    public static class GameContext {
        private WeatherCondition weather;
        private VenueType venue;
        private Double gamePace;
        private boolean primeTime;
        private int restDays;
        private boolean divisionalGame;
        
        // Getters and setters
        public WeatherCondition getWeather() { return weather; }
        public void setWeather(WeatherCondition weather) { this.weather = weather; }
        
        public VenueType getVenue() { return venue; }
        public void setVenue(VenueType venue) { this.venue = venue; }
        
        public Double getGamePace() { return gamePace; }
        public void setGamePace(Double gamePace) { this.gamePace = gamePace; }
        
        public boolean isPrimeTime() { return primeTime; }
        public void setPrimeTime(boolean primeTime) { this.primeTime = primeTime; }
        
        public int getRestDays() { return restDays; }
        public void setRestDays(int restDays) { this.restDays = restDays; }
        
        public boolean isDivisionalGame() { return divisionalGame; }
        public void setDivisionalGame(boolean divisionalGame) { this.divisionalGame = divisionalGame; }
    }
    
    public enum WeatherCondition {
        CLEAR, CLOUDY, LIGHT_RAIN, HEAVY_RAIN, SNOW, HIGH_WIND
    }
    
    public enum VenueType {
        DOME, OUTDOOR, RETRACTABLE_ROOF
    }
}