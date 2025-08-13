package com.ffelo.api.service;

import com.ffelo.api.model.GameStatistics;
import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerEloHistory;
import com.ffelo.api.repository.GameStatisticsRepository;
import com.ffelo.api.repository.PlayerEloHistoryRepository;
import com.ffelo.api.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for calculating comprehensive player analytics based on real data
 * Replaces mock data with calculated metrics from GameStatistics and PlayerEloHistory
 */
@Service
public class PlayerAnalyticsService {
    
    private static final Logger logger = LoggerFactory.getLogger(PlayerAnalyticsService.class);
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private GameStatisticsRepository gameStatisticsRepository;
    
    @Autowired
    private PlayerEloHistoryRepository eloHistoryRepository;
    
    /**
     * Enumeration for season status
     */
    public enum SeasonStatus {
        OFFSEASON,         // Mid February - End of August
        CURRENT_SEASON,    // September - Mid February (next year)
        PRESEASON         // Early August - Early September
    }
    
    /**
     * Determine the current season status based on the date
     */
    private SeasonStatus getCurrentSeasonStatus() {
        LocalDate now = LocalDate.now();
        Month month = now.getMonth();
        int day = now.getDayOfMonth();
        
        // Offseason: Mid February (15th) to End of August (31st)
        if ((month == Month.FEBRUARY && day >= 15) || 
            (month.getValue() >= 3 && month.getValue() <= 7) || 
            (month == Month.AUGUST && day <= 31)) {
            return SeasonStatus.OFFSEASON;
        }
        
        // Preseason: Early August to Early September
        if ((month == Month.AUGUST && day > 31) || 
            (month == Month.SEPTEMBER && day <= 10)) {
            return SeasonStatus.PRESEASON;
        }
        
        // Current season: September to Mid February
        return SeasonStatus.CURRENT_SEASON;
    }
    
    /**
     * Get the appropriate season year based on current date and status
     */
    private int getRelevantSeason() {
        LocalDate now = LocalDate.now();
        SeasonStatus status = getCurrentSeasonStatus();
        
        if (status == SeasonStatus.OFFSEASON || status == SeasonStatus.PRESEASON) {
            // During offseason, show previous season data
            return now.getMonthValue() <= 2 ? now.getYear() - 1 : now.getYear() - 1;
        } else {
            // During current season
            return now.getMonthValue() <= 2 ? now.getYear() - 1 : now.getYear();
        }
    }
    
    /**
     * Get comprehensive analytics for a specific player
     */
    public PlayerAnalyticsDTO getPlayerAnalytics(String espnId, int season) {
        Optional<Player> playerOpt = playerRepository.findByEspnId(espnId);
        if (playerOpt.isEmpty()) {
            logger.warn("Player not found for ESPN ID: {}", espnId);
            return null;
        }
        
        Player player = playerOpt.get();
        SeasonStatus seasonStatus = getCurrentSeasonStatus();
        int relevantSeason = season != 0 ? season : getRelevantSeason();
        
        logger.info("Getting analytics for player {} for season {} (status: {})", 
                   player.getName(), relevantSeason, seasonStatus);
        
        // Get all games for the season (not just recent)
        List<GameStatistics> allGames = gameStatisticsRepository
            .findByPlayerAndSeasonOrderByWeekDesc(player, relevantSeason);
        
        // Get recent game statistics (last 5 games)  
        List<GameStatistics> recentGames = allGames.stream()
            .limit(5)
            .collect(Collectors.toList());
        
        // Get ELO history for the season
        List<PlayerEloHistory> eloHistory = eloHistoryRepository
            .findByPlayerAndSeasonOrderByWeekAsc(player, relevantSeason);
        
        // Calculate analytics
        PlayerAnalyticsDTO analytics = new PlayerAnalyticsDTO();
        analytics.setPlayerId(player.getId());
        analytics.setEspnId(espnId);
        analytics.setPlayerName(player.getName());
        analytics.setPosition(player.getPosition().toString());
        analytics.setCurrentElo(player.getCurrentEloRating());
        analytics.setPeakElo(player.getPeakEloRating());
        analytics.setSeasonStatus(seasonStatus);
        analytics.setSeason(relevantSeason);
        
        // Set which tabs should be visible based on season status
        setVisibleTabs(analytics, seasonStatus, !allGames.isEmpty());
        
        // Recent games with real data
        analytics.setRecentGames(buildRecentGamesData(recentGames, eloHistory));
        
        // Season overview with calculated metrics (use all games, not just recent)
        analytics.setSeasonOverview(calculateSeasonOverview(player, allGames, relevantSeason));
        
        // ELO progression over time - compiled for entire season
        analytics.setEloProgression(buildEloProgression(eloHistory));
        
        // Upcoming matchups only if in current season and has games played
        if (seasonStatus == SeasonStatus.CURRENT_SEASON && !allGames.isEmpty()) {
            analytics.setUpcomingMatchups(buildUpcomingMatchups(player));
        } else {
            analytics.setUpcomingMatchups(Collections.emptyList());
        }
        
        return analytics;
    }
    
    /**
     * Set which tabs should be visible based on season status and data availability
     */
    private void setVisibleTabs(PlayerAnalyticsDTO analytics, SeasonStatus seasonStatus, boolean hasGameData) {
        switch (seasonStatus) {
            case OFFSEASON:
                // During offseason, show only performance and ELO factors for previous season
                analytics.setShowPerformanceTab(hasGameData);
                analytics.setShowMatchupsTab(false);
                analytics.setShowEloFactorsTab(hasGameData);
                analytics.setShowProjectionsTab(false);
                break;
                
            case PRESEASON:
                // During preseason, show projections but no performance/matchups yet
                analytics.setShowPerformanceTab(hasGameData);
                analytics.setShowMatchupsTab(false);
                analytics.setShowEloFactorsTab(hasGameData);
                analytics.setShowProjectionsTab(true);
                break;
                
            case CURRENT_SEASON:
                // During current season, show all tabs if games have been played
                analytics.setShowPerformanceTab(true);
                analytics.setShowMatchupsTab(hasGameData);
                analytics.setShowEloFactorsTab(true);
                analytics.setShowProjectionsTab(true);
                break;
        }
    }
    
    /**
     * Build recent games data with real fantasy points and calculated ELO changes
     */
    private List<RecentGameDTO> buildRecentGamesData(List<GameStatistics> games, List<PlayerEloHistory> eloHistory) {
        Map<Integer, BigDecimal> weekToEloMap = eloHistory.stream()
            .collect(Collectors.toMap(PlayerEloHistory::getWeek, PlayerEloHistory::getEloRating));
        
        List<RecentGameDTO> recentGames = new ArrayList<>();
        
        for (int i = 0; i < games.size(); i++) {
            GameStatistics game = games.get(i);
            RecentGameDTO gameDto = new RecentGameDTO();
            
            gameDto.setWeek(game.getWeek());
            gameDto.setOpponent("vs TBD"); // TODO: Get from opponent team data
            gameDto.setFantasyPoints(game.getFantasyPoints().doubleValue());
            
            // Calculate ELO change
            BigDecimal currentElo = weekToEloMap.get(game.getWeek());
            BigDecimal previousElo = weekToEloMap.get(game.getWeek() - 1);
            if (currentElo != null && previousElo != null) {
                int eloChange = currentElo.subtract(previousElo).intValue();
                gameDto.setEloChange(eloChange);
            }
            
            // Determine performance level based on fantasy points
            gameDto.setPerformance(determinePerformanceLevel(game.getFantasyPoints().doubleValue()));
            
            recentGames.add(gameDto);
        }
        
        return recentGames;
    }
    
    /**
     * Calculate comprehensive season overview metrics
     */
    private SeasonOverviewDTO calculateSeasonOverview(Player player, List<GameStatistics> allGames, int season) {
        SeasonOverviewDTO overview = new SeasonOverviewDTO();
        
        if (allGames.isEmpty()) {
            // Use default values if no game data available
            overview.setGamesPlayed(0);
            overview.setAverageFantasyPoints(15.0); // Default projection
            overview.setConsistency(50); // Default consistency
            overview.setExplosiveGames(0);
            overview.setDudGames(0);
            return overview;
        }
        
        overview.setGamesPlayed(allGames.size());
        
        // Calculate average fantasy points
        double avgPoints = allGames.stream()
            .mapToDouble(g -> g.getFantasyPoints().doubleValue())
            .average()
            .orElse(0.0);
        overview.setAverageFantasyPoints(avgPoints);
        
        // Count explosive games (20+ points)
        long explosiveGames = allGames.stream()
            .mapToDouble(g -> g.getFantasyPoints().doubleValue())
            .filter(points -> points >= 20.0)
            .count();
        overview.setExplosiveGames((int) explosiveGames);
        
        // Count dud games (<10 points)
        long dudGames = allGames.stream()
            .mapToDouble(g -> g.getFantasyPoints().doubleValue())
            .filter(points -> points < 10.0)
            .count();
        overview.setDudGames((int) dudGames);
        
        // Calculate consistency (coefficient of variation)
        double[] points = allGames.stream()
            .mapToDouble(g -> g.getFantasyPoints().doubleValue())
            .toArray();
        
        if (points.length > 1) {
            double variance = Arrays.stream(points)
                .map(p -> Math.pow(p - avgPoints, 2))
                .average()
                .orElse(0.0);
            double stdDev = Math.sqrt(variance);
            double consistency = avgPoints > 0 ? Math.max(0, 100 - (stdDev / avgPoints * 100)) : 0;
            overview.setConsistency((int) Math.round(consistency));
        } else {
            overview.setConsistency(50); // Default consistency if no variance calculation
        }
        
        return overview;
    }
    
    /**
     * Build ELO progression data for charting
     */
    private List<EloProgressionDTO> buildEloProgression(List<PlayerEloHistory> eloHistory) {
        return eloHistory.stream()
            .map(history -> {
                EloProgressionDTO progression = new EloProgressionDTO();
                progression.setWeek(history.getWeek());
                progression.setEloRating(history.getEloRating().intValue());
                progression.setGameDate(history.getGameDate());
                return progression;
            })
            .collect(Collectors.toList());
    }
    
    /**
     * Build upcoming matchups (mock data for now - can be enhanced with ESPN schedule API)
     */
    private List<UpcomingMatchupDTO> buildUpcomingMatchups(Player player) {
        List<UpcomingMatchupDTO> matchups = new ArrayList<>();
        
        // Create 3 upcoming games with varying difficulty
        String[] opponents = {"@ MIA", "vs TB", "@ ATL"};
        String[] difficulties = {"Hard", "Average", "Easy"};
        double baseProjection = 15.0; // Default weekly projection
        
        for (int i = 0; i < 3; i++) {
            UpcomingMatchupDTO matchup = new UpcomingMatchupDTO();
            matchup.setWeek(9 + i); // Assuming current week is 8
            matchup.setOpponent(opponents[i]);
            matchup.setDifficulty(difficulties[i]);
            
            // Adjust projection based on difficulty
            double multiplier = difficulties[i].equals("Hard") ? 0.8 : 
                               difficulties[i].equals("Easy") ? 1.2 : 1.0;
            matchup.setProjectedPoints(baseProjection * multiplier);
            
            matchups.add(matchup);
        }
        
        return matchups;
    }
    
    /**
     * Determine performance level based on fantasy points
     */
    private String determinePerformanceLevel(double fantasyPoints) {
        if (fantasyPoints >= 25) return "excellent";
        if (fantasyPoints >= 18) return "good";
        if (fantasyPoints >= 12) return "average";
        return "poor";
    }
    
    // DTO Classes
    public static class PlayerAnalyticsDTO {
        private Long playerId;
        private String espnId;
        private String playerName;
        private String position;
        private BigDecimal currentElo;
        private BigDecimal peakElo;
        private SeasonStatus seasonStatus;
        private Integer season;
        private boolean showPerformanceTab;
        private boolean showMatchupsTab;
        private boolean showEloFactorsTab;
        private boolean showProjectionsTab;
        private List<RecentGameDTO> recentGames;
        private SeasonOverviewDTO seasonOverview;
        private List<EloProgressionDTO> eloProgression;
        private List<UpcomingMatchupDTO> upcomingMatchups;
        
        // Getters and setters
        public Long getPlayerId() { return playerId; }
        public void setPlayerId(Long playerId) { this.playerId = playerId; }
        
        public String getEspnId() { return espnId; }
        public void setEspnId(String espnId) { this.espnId = espnId; }
        
        public String getPlayerName() { return playerName; }
        public void setPlayerName(String playerName) { this.playerName = playerName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public BigDecimal getCurrentElo() { return currentElo; }
        public void setCurrentElo(BigDecimal currentElo) { this.currentElo = currentElo; }
        
        public BigDecimal getPeakElo() { return peakElo; }
        public void setPeakElo(BigDecimal peakElo) { this.peakElo = peakElo; }
        
        public SeasonStatus getSeasonStatus() { return seasonStatus; }
        public void setSeasonStatus(SeasonStatus seasonStatus) { this.seasonStatus = seasonStatus; }
        
        public Integer getSeason() { return season; }
        public void setSeason(Integer season) { this.season = season; }
        
        public boolean isShowPerformanceTab() { return showPerformanceTab; }
        public void setShowPerformanceTab(boolean showPerformanceTab) { this.showPerformanceTab = showPerformanceTab; }
        
        public boolean isShowMatchupsTab() { return showMatchupsTab; }
        public void setShowMatchupsTab(boolean showMatchupsTab) { this.showMatchupsTab = showMatchupsTab; }
        
        public boolean isShowEloFactorsTab() { return showEloFactorsTab; }
        public void setShowEloFactorsTab(boolean showEloFactorsTab) { this.showEloFactorsTab = showEloFactorsTab; }
        
        public boolean isShowProjectionsTab() { return showProjectionsTab; }
        public void setShowProjectionsTab(boolean showProjectionsTab) { this.showProjectionsTab = showProjectionsTab; }
        
        public List<RecentGameDTO> getRecentGames() { return recentGames; }
        public void setRecentGames(List<RecentGameDTO> recentGames) { this.recentGames = recentGames; }
        
        public SeasonOverviewDTO getSeasonOverview() { return seasonOverview; }
        public void setSeasonOverview(SeasonOverviewDTO seasonOverview) { this.seasonOverview = seasonOverview; }
        
        public List<EloProgressionDTO> getEloProgression() { return eloProgression; }
        public void setEloProgression(List<EloProgressionDTO> eloProgression) { this.eloProgression = eloProgression; }
        
        public List<UpcomingMatchupDTO> getUpcomingMatchups() { return upcomingMatchups; }
        public void setUpcomingMatchups(List<UpcomingMatchupDTO> upcomingMatchups) { this.upcomingMatchups = upcomingMatchups; }
    }
    
    public static class RecentGameDTO {
        private Integer week;
        private String opponent;
        private Double fantasyPoints;
        private Integer eloChange;
        private String performance;
        
        // Getters and setters
        public Integer getWeek() { return week; }
        public void setWeek(Integer week) { this.week = week; }
        
        public String getOpponent() { return opponent; }
        public void setOpponent(String opponent) { this.opponent = opponent; }
        
        public Double getFantasyPoints() { return fantasyPoints; }
        public void setFantasyPoints(Double fantasyPoints) { this.fantasyPoints = fantasyPoints; }
        
        public Integer getEloChange() { return eloChange; }
        public void setEloChange(Integer eloChange) { this.eloChange = eloChange; }
        
        public String getPerformance() { return performance; }
        public void setPerformance(String performance) { this.performance = performance; }
    }
    
    public static class SeasonOverviewDTO {
        private Integer gamesPlayed;
        private Double averageFantasyPoints;
        private Integer consistency;
        private Integer explosiveGames;
        private Integer dudGames;
        
        // Getters and setters
        public Integer getGamesPlayed() { return gamesPlayed; }
        public void setGamesPlayed(Integer gamesPlayed) { this.gamesPlayed = gamesPlayed; }
        
        public Double getAverageFantasyPoints() { return averageFantasyPoints; }
        public void setAverageFantasyPoints(Double averageFantasyPoints) { this.averageFantasyPoints = averageFantasyPoints; }
        
        public Integer getConsistency() { return consistency; }
        public void setConsistency(Integer consistency) { this.consistency = consistency; }
        
        public Integer getExplosiveGames() { return explosiveGames; }
        public void setExplosiveGames(Integer explosiveGames) { this.explosiveGames = explosiveGames; }
        
        public Integer getDudGames() { return dudGames; }
        public void setDudGames(Integer dudGames) { this.dudGames = dudGames; }
    }
    
    public static class EloProgressionDTO {
        private Integer week;
        private Integer eloRating;
        private LocalDate gameDate;
        
        // Getters and setters
        public Integer getWeek() { return week; }
        public void setWeek(Integer week) { this.week = week; }
        
        public Integer getEloRating() { return eloRating; }
        public void setEloRating(Integer eloRating) { this.eloRating = eloRating; }
        
        public LocalDate getGameDate() { return gameDate; }
        public void setGameDate(LocalDate gameDate) { this.gameDate = gameDate; }
    }
    
    public static class UpcomingMatchupDTO {
        private Integer week;
        private String opponent;
        private String difficulty;
        private Double projectedPoints;
        
        // Getters and setters
        public Integer getWeek() { return week; }
        public void setWeek(Integer week) { this.week = week; }
        
        public String getOpponent() { return opponent; }
        public void setOpponent(String opponent) { this.opponent = opponent; }
        
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        
        public Double getProjectedPoints() { return projectedPoints; }
        public void setProjectedPoints(Double projectedPoints) { this.projectedPoints = projectedPoints; }
    }
}