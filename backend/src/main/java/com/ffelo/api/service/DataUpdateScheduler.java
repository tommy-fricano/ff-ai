package com.ffelo.api.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class DataUpdateScheduler {
    
    private static final Logger logger = LoggerFactory.getLogger(DataUpdateScheduler.class);
    
    @Autowired
    private DataIngestionService dataIngestionService;
    
    @Autowired
    private EspnApiService espnApiService;
    
    @Value("${app.data.update.live-games-interval:900000}")
    private long liveGamesInterval; // 15 minutes default
    
    private final AtomicBoolean isLiveUpdateRunning = new AtomicBoolean(false);
    private final AtomicBoolean isDailyUpdateRunning = new AtomicBoolean(false);
    
    // Live game updates - every 15 minutes during game days
    @Scheduled(fixedRateString = "${app.data.update.live-games-interval:900000}")
    public void updateLiveGameData() {
        if (!isGameDay()) {
            logger.debug("Skipping live update - not a game day");
            return;
        }
        
        if (!isLiveUpdateRunning.compareAndSet(false, true)) {
            logger.warn("Live update already running, skipping this cycle");
            return;
        }
        
        try {
            logger.info("Starting live game data update at {}", LocalDateTime.now());
            
            int currentSeason = getCurrentSeason();
            int currentWeek = getCurrentWeek();
            
            // Update weekly stats for current week
            dataIngestionService.ingestWeeklyStats(currentSeason, currentWeek)
                .doOnSuccess(result -> logger.info("Successfully updated live game data"))
                .doOnError(error -> logger.error("Error updating live game data: {}", error.getMessage()))
                .subscribe();
                
        } catch (Exception e) {
            logger.error("Unexpected error during live data update: {}", e.getMessage(), e);
        } finally {
            isLiveUpdateRunning.set(false);
        }
    }
    
    // Daily data updates - 6 AM every day
    @Scheduled(cron = "${app.data.update.daily-update-cron:0 0 6 * * *}")
    public void updateDailyData() {
        if (!isDailyUpdateRunning.compareAndSet(false, true)) {
            logger.warn("Daily update already running, skipping this cycle");
            return;
        }
        
        try {
            logger.info("Starting daily data update at {}", LocalDateTime.now());
            
            // Update team data (less frequent)
            if (shouldUpdateTeams()) {
                updateTeams();
            }
            
            // Update player data
            updatePlayers();
            
            // Update injury reports (would integrate with injury API)
            updateInjuryReports();
            
            // Update depth charts (would integrate with depth chart API)
            updateDepthCharts();
            
            // Update weather forecasts for upcoming games
            updateWeatherForecasts();
            
            logger.info("Daily data update completed successfully");
            
        } catch (Exception e) {
            logger.error("Error during daily data update: {}", e.getMessage(), e);
        } finally {
            isDailyUpdateRunning.set(false);
        }
    }
    
    // Weekly data updates - Sunday at 2 AM (before games)
    @Scheduled(cron = "0 0 2 * * SUN")
    public void updateWeeklyData() {
        logger.info("Starting weekly data preparation at {}", LocalDateTime.now());
        
        try {
            int currentSeason = getCurrentSeason();
            int currentWeek = getCurrentWeek();
            
            // Pre-load matchup data for the upcoming week
            prepareWeeklyMatchups(currentSeason, currentWeek);
            
            // Update defensive rankings
            updateDefensiveRankings(currentSeason, currentWeek);
            
            // Calculate weekly projections
            calculateWeeklyProjections();
            
            logger.info("Weekly data preparation completed");
            
        } catch (Exception e) {
            logger.error("Error during weekly data preparation: {}", e.getMessage(), e);
        }
    }
    
    // Season start updates - update player rosters and team info
    @Scheduled(cron = "0 0 3 1 9 *") // September 1st at 3 AM
    public void updateSeasonStartData() {
        logger.info("Starting season initialization at {}", LocalDateTime.now());
        
        try {
            // Full roster update
            updateFullRoster();
            
            // Reset seasonal stats
            resetSeasonalStats();
            
            // Initialize ELO ratings for new players
            initializeNewPlayerElos();
            
            logger.info("Season initialization completed");
            
        } catch (Exception e) {
            logger.error("Error during season initialization: {}", e.getMessage(), e);
        }
    }
    
    private void updateTeams() {
        logger.debug("Updating team information");
        dataIngestionService.ingestTeamsFromEspn()
            .doOnSuccess(result -> logger.debug("Team update completed"))
            .doOnError(error -> logger.warn("Team update failed: {}", error.getMessage()))
            .subscribe();
    }
    
    private void updatePlayers() {
        logger.debug("Updating player information");
        
        // Update in batches to avoid overwhelming the API
        int batchSize = 50;
        int totalBatches = 10; // Approximately 500 players
        
        for (int batch = 0; batch < totalBatches; batch++) {
            final int currentBatch = batch; // Make effectively final for lambda
            int offset = batch * batchSize;
            
            dataIngestionService.ingestPlayersFromEspn(batchSize, offset)
                .doOnSuccess(result -> logger.debug("Player batch {} completed", currentBatch))
                .doOnError(error -> logger.warn("Player batch {} failed: {}", currentBatch, error.getMessage()))
                .subscribe();
                
            // Rate limiting - wait between batches
            try {
                Thread.sleep(2000); // 2 second delay between batches
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Player update interrupted");
                break;
            }
        }
    }
    
    private void updateInjuryReports() {
        logger.debug("Updating injury reports (placeholder)");
        // This would integrate with an injury report API
        // For now, this is a placeholder
    }
    
    private void updateDepthCharts() {
        logger.debug("Updating depth charts (placeholder)");
        // This would integrate with a depth chart API
        // For now, this is a placeholder
    }
    
    private void updateWeatherForecasts() {
        logger.debug("Updating weather forecasts (placeholder)");
        // This would integrate with a weather API for upcoming games
        // For now, this is a placeholder
    }
    
    private void prepareWeeklyMatchups(int season, int week) {
        logger.debug("Preparing matchups for season {} week {}", season, week);
        // This would fetch and prepare matchup data
    }
    
    private void updateDefensiveRankings(int season, int week) {
        logger.debug("Updating defensive rankings for season {} week {}", season, week);
        // This would calculate defensive strength against each position
    }
    
    private void calculateWeeklyProjections() {
        logger.debug("Calculating weekly projections");
        // This would recalculate projections for all players
    }
    
    private void updateFullRoster() {
        logger.debug("Performing full roster update");
        // This would do a complete roster refresh
    }
    
    private void resetSeasonalStats() {
        logger.debug("Resetting seasonal statistics");
        // This would reset season-specific statistics
    }
    
    private void initializeNewPlayerElos() {
        logger.debug("Initializing ELO ratings for new players");
        // This would set default ELO ratings for new players
    }
    
    private boolean isGameDay() {
        LocalDateTime now = LocalDateTime.now();
        DayOfWeek dayOfWeek = now.getDayOfWeek();
        
        // NFL games are typically Thursday, Sunday, Monday
        return dayOfWeek == DayOfWeek.THURSDAY || 
               dayOfWeek == DayOfWeek.SUNDAY || 
               dayOfWeek == DayOfWeek.MONDAY;
    }
    
    private boolean shouldUpdateTeams() {
        // Update teams weekly instead of daily
        LocalDateTime now = LocalDateTime.now();
        return now.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
    
    private int getCurrentSeason() {
        LocalDateTime now = LocalDateTime.now();
        int year = now.getYear();
        
        // NFL season runs from September to February
        if (now.getMonthValue() >= 9) {
            return year;
        } else if (now.getMonthValue() <= 2) {
            return year - 1;
        } else {
            // Offseason - return previous season
            return year - 1;
        }
    }
    
    private int getCurrentWeek() {
        // This is a simplified calculation
        // In reality, you'd want to integrate with NFL schedule API
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime seasonStart = LocalDateTime.of(getCurrentSeason(), 9, 5, 0, 0);
        
        if (now.isBefore(seasonStart)) {
            return 1; // Preseason or start of season
        }
        
        long daysSinceStart = java.time.temporal.ChronoUnit.DAYS.between(seasonStart, now);
        int week = (int) (daysSinceStart / 7) + 1;
        
        return Math.max(1, Math.min(18, week)); // Weeks 1-18
    }
    
    // Manual trigger methods for testing/admin use
    public void triggerLiveUpdate() {
        logger.info("Manually triggered live update");
        updateLiveGameData();
    }
    
    public void triggerDailyUpdate() {
        logger.info("Manually triggered daily update");
        updateDailyData();
    }
    
    public void triggerWeeklyUpdate() {
        logger.info("Manually triggered weekly update");
        updateWeeklyData();
    }
}