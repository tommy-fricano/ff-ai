package com.ffelo.api.service;

import com.ffelo.api.dto.*;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Arrays;

@Service
public class AnalyticsService {
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private PlayerService playerService;
    
    @Cacheable(value = "analytics", key = "'elo-distribution'")
    public EloDistributionDTO getEloDistribution() {
        EloDistributionDTO distribution = new EloDistributionDTO();
        
        // Calculate overall stats
        long totalPlayers = playerRepository.count();
        distribution.setTotalPlayers(totalPlayers);
        
        // Calculate by position
        Map<PlayerPosition, EloStatsDTO> positionStats = new HashMap<>();
        
        for (PlayerPosition position : PlayerPosition.values()) {
            BigDecimal avgElo = playerRepository.getAverageEloByPosition(position);
            if (avgElo == null) avgElo = position.getDefaultEloRating();
            
            EloStatsDTO stats = new EloStatsDTO();
            stats.setPosition(position.name());
            stats.setAverageElo(avgElo);
            stats.setPlayerCount(playerRepository.findByPosition(position).size());
            
            // Calculate percentiles (simplified mock calculation)
            stats.setPercentile25(avgElo.subtract(new BigDecimal("75")));
            stats.setPercentile50(avgElo);
            stats.setPercentile75(avgElo.add(new BigDecimal("75")));
            
            positionStats.put(position, stats);
        }
        
        distribution.setPositionStats(positionStats);
        
        // Calculate distribution buckets
        List<EloBucketDTO> buckets = calculateEloBuckets();
        distribution.setBuckets(buckets);
        
        return distribution;
    }
    
    @Cacheable(value = "analytics", key = "'trending-players'")
    public List<TrendingPlayerDTO> getTrendingPlayers() {
        List<TrendingPlayerDTO> trending = new ArrayList<>();
        
        // Get players with significant ELO changes
        List<PlayerDTO> allPlayers = playerService.getTopPlayersByElo(200);
        
        return allPlayers.stream()
            .filter(player -> "UP".equals(player.getTrend()) || "DOWN".equals(player.getTrend()))
            .map(this::convertToTrendingPlayer)
            .sorted((a, b) -> b.getEloChange().compareTo(a.getEloChange()))
            .limit(20)
            .collect(Collectors.toList());
    }
    
    public MatchupAnalysisDTO getMatchupAnalysis(Long playerId) {
        return playerService.getPlayerDetail(playerId)
            .map(PlayerDetailDTO::getMatchupAnalysis)
            .orElse(null);
    }
    
    public List<ConsistencyRankingDTO> getConsistencyRankings() {
        List<PlayerDTO> players = playerService.getTopPlayersByElo(100);
        
        return players.stream()
            .map(this::convertToConsistencyRanking)
            .sorted((a, b) -> b.getConsistencyScore().compareTo(a.getConsistencyScore()))
            .collect(Collectors.toList());
    }
    
    public List<PositionAnalysisDTO> getPositionAnalysis() {
        List<PositionAnalysisDTO> analysis = new ArrayList<>();
        
        for (PlayerPosition position : PlayerPosition.values()) {
            PositionAnalysisDTO posAnalysis = new PositionAnalysisDTO();
            posAnalysis.setPosition(position.name());
            
            List<PlayerDTO> topPlayers = playerService.getTopPlayersByPosition(position, 20);
            
            if (!topPlayers.isEmpty()) {
                BigDecimal avgElo = topPlayers.stream()
                    .map(PlayerDTO::getCurrentEloRating)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(new BigDecimal(topPlayers.size()), 2, RoundingMode.HALF_UP);
                
                posAnalysis.setAverageTopElo(avgElo);
                posAnalysis.setTopPlayerName(topPlayers.get(0).getName());
                posAnalysis.setTopPlayerElo(topPlayers.get(0).getCurrentEloRating());
                posAnalysis.setDepthScore(calculatePositionDepth(topPlayers));
                posAnalysis.setVolatilityScore(calculatePositionVolatility(topPlayers));
            }
            
            analysis.add(posAnalysis);
        }
        
        return analysis;
    }
    
    private List<EloBucketDTO> calculateEloBuckets() {
        List<EloBucketDTO> buckets = new ArrayList<>();
        
        int[] ranges = {1200, 1300, 1400, 1500, 1600, 1700, 1800};
        
        for (int i = 0; i < ranges.length - 1; i++) {
            EloBucketDTO bucket = new EloBucketDTO();
            bucket.setMinElo(new BigDecimal(ranges[i]));
            bucket.setMaxElo(new BigDecimal(ranges[i + 1]));
            
            // Mock player count
            long count = playerRepository.countPlayersAboveRating(bucket.getMinElo()) - 
                        playerRepository.countPlayersAboveRating(bucket.getMaxElo());
            bucket.setPlayerCount(count);
            
            buckets.add(bucket);
        }
        
        return buckets;
    }
    
    private TrendingPlayerDTO convertToTrendingPlayer(PlayerDTO player) {
        TrendingPlayerDTO trending = new TrendingPlayerDTO();
        trending.setPlayerId(player.getId());
        trending.setPlayerName(player.getName());
        trending.setPosition(player.getPosition().name());
        trending.setTeam(player.getTeam());
        trending.setCurrentElo(player.getCurrentEloRating());
        trending.setTrend(player.getTrend());
        
        // Mock ELO change calculation
        BigDecimal eloChange = new BigDecimal(Math.random() * 100 - 50); // -50 to +50
        trending.setEloChange(eloChange);
        trending.setWeeksInTrend(4);
        
        return trending;
    }
    
    private ConsistencyRankingDTO convertToConsistencyRanking(PlayerDTO player) {
        ConsistencyRankingDTO ranking = new ConsistencyRankingDTO();
        ranking.setPlayerId(player.getId());
        ranking.setPlayerName(player.getName());
        ranking.setPosition(player.getPosition().name());
        ranking.setTeam(player.getTeam());
        ranking.setConsistencyScore(player.getConsistency());
        ranking.setAverageElo(player.getCurrentEloRating());
        ranking.setEloStandardDeviation(calculateMockStdDev(player.getCurrentEloRating()));
        
        return ranking;
    }
    
    private BigDecimal calculatePositionDepth(List<PlayerDTO> players) {
        if (players.size() < 10) return new BigDecimal("50");
        
        // Calculate how many "startable" players there are
        long startablePlayers = players.stream()
            .mapToLong(p -> p.getCurrentEloRating().compareTo(new BigDecimal("1450")) > 0 ? 1 : 0)
            .sum();
            
        return new BigDecimal(startablePlayers * 5); // Convert to 0-100 scale
    }
    
    private BigDecimal calculatePositionVolatility(List<PlayerDTO> players) {
        if (players.isEmpty()) return BigDecimal.ZERO;
        
        BigDecimal avgConsistency = players.stream()
            .map(PlayerDTO::getConsistency)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(new BigDecimal(players.size()), 2, RoundingMode.HALF_UP);
            
        return new BigDecimal("100").subtract(avgConsistency); // Inverse of consistency
    }
    
    private BigDecimal calculateMockStdDev(BigDecimal currentElo) {
        // Mock standard deviation based on ELO
        return currentElo.multiply(new BigDecimal("0.05"))
            .setScale(2, RoundingMode.HALF_UP);
    }
    
    // DTO classes for analytics
    public static class EloDistributionDTO {
        private Long totalPlayers;
        private Map<PlayerPosition, EloStatsDTO> positionStats;
        private List<EloBucketDTO> buckets;
        
        // Getters and setters
        public Long getTotalPlayers() { return totalPlayers; }
        public void setTotalPlayers(Long totalPlayers) { this.totalPlayers = totalPlayers; }
        
        public Map<PlayerPosition, EloStatsDTO> getPositionStats() { return positionStats; }
        public void setPositionStats(Map<PlayerPosition, EloStatsDTO> positionStats) { this.positionStats = positionStats; }
        
        public List<EloBucketDTO> getBuckets() { return buckets; }
        public void setBuckets(List<EloBucketDTO> buckets) { this.buckets = buckets; }
    }
    
    public static class EloStatsDTO {
        private String position;
        private BigDecimal averageElo;
        private Integer playerCount;
        private BigDecimal percentile25;
        private BigDecimal percentile50;
        private BigDecimal percentile75;
        
        // Getters and setters
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public BigDecimal getAverageElo() { return averageElo; }
        public void setAverageElo(BigDecimal averageElo) { this.averageElo = averageElo; }
        
        public Integer getPlayerCount() { return playerCount; }
        public void setPlayerCount(Integer playerCount) { this.playerCount = playerCount; }
        
        public BigDecimal getPercentile25() { return percentile25; }
        public void setPercentile25(BigDecimal percentile25) { this.percentile25 = percentile25; }
        
        public BigDecimal getPercentile50() { return percentile50; }
        public void setPercentile50(BigDecimal percentile50) { this.percentile50 = percentile50; }
        
        public BigDecimal getPercentile75() { return percentile75; }
        public void setPercentile75(BigDecimal percentile75) { this.percentile75 = percentile75; }
    }
    
    public static class EloBucketDTO {
        private BigDecimal minElo;
        private BigDecimal maxElo;
        private Long playerCount;
        
        // Getters and setters
        public BigDecimal getMinElo() { return minElo; }
        public void setMinElo(BigDecimal minElo) { this.minElo = minElo; }
        
        public BigDecimal getMaxElo() { return maxElo; }
        public void setMaxElo(BigDecimal maxElo) { this.maxElo = maxElo; }
        
        public Long getPlayerCount() { return playerCount; }
        public void setPlayerCount(Long playerCount) { this.playerCount = playerCount; }
    }
    
    public static class TrendingPlayerDTO {
        private Long playerId;
        private String playerName;
        private String position;
        private TeamDTO team;
        private BigDecimal currentElo;
        private String trend;
        private BigDecimal eloChange;
        private Integer weeksInTrend;
        
        // Getters and setters
        public Long getPlayerId() { return playerId; }
        public void setPlayerId(Long playerId) { this.playerId = playerId; }
        
        public String getPlayerName() { return playerName; }
        public void setPlayerName(String playerName) { this.playerName = playerName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public TeamDTO getTeam() { return team; }
        public void setTeam(TeamDTO team) { this.team = team; }
        
        public BigDecimal getCurrentElo() { return currentElo; }
        public void setCurrentElo(BigDecimal currentElo) { this.currentElo = currentElo; }
        
        public String getTrend() { return trend; }
        public void setTrend(String trend) { this.trend = trend; }
        
        public BigDecimal getEloChange() { return eloChange; }
        public void setEloChange(BigDecimal eloChange) { this.eloChange = eloChange; }
        
        public Integer getWeeksInTrend() { return weeksInTrend; }
        public void setWeeksInTrend(Integer weeksInTrend) { this.weeksInTrend = weeksInTrend; }
    }
    
    public static class ConsistencyRankingDTO {
        private Long playerId;
        private String playerName;
        private String position;
        private TeamDTO team;
        private BigDecimal consistencyScore;
        private BigDecimal averageElo;
        private BigDecimal eloStandardDeviation;
        
        // Getters and setters
        public Long getPlayerId() { return playerId; }
        public void setPlayerId(Long playerId) { this.playerId = playerId; }
        
        public String getPlayerName() { return playerName; }
        public void setPlayerName(String playerName) { this.playerName = playerName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public TeamDTO getTeam() { return team; }
        public void setTeam(TeamDTO team) { this.team = team; }
        
        public BigDecimal getConsistencyScore() { return consistencyScore; }
        public void setConsistencyScore(BigDecimal consistencyScore) { this.consistencyScore = consistencyScore; }
        
        public BigDecimal getAverageElo() { return averageElo; }
        public void setAverageElo(BigDecimal averageElo) { this.averageElo = averageElo; }
        
        public BigDecimal getEloStandardDeviation() { return eloStandardDeviation; }
        public void setEloStandardDeviation(BigDecimal eloStandardDeviation) { this.eloStandardDeviation = eloStandardDeviation; }
    }
    
    public static class PositionAnalysisDTO {
        private String position;
        private BigDecimal averageTopElo;
        private String topPlayerName;
        private BigDecimal topPlayerElo;
        private BigDecimal depthScore;
        private BigDecimal volatilityScore;
        
        // Getters and setters
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public BigDecimal getAverageTopElo() { return averageTopElo; }
        public void setAverageTopElo(BigDecimal averageTopElo) { this.averageTopElo = averageTopElo; }
        
        public String getTopPlayerName() { return topPlayerName; }
        public void setTopPlayerName(String topPlayerName) { this.topPlayerName = topPlayerName; }
        
        public BigDecimal getTopPlayerElo() { return topPlayerElo; }
        public void setTopPlayerElo(BigDecimal topPlayerElo) { this.topPlayerElo = topPlayerElo; }
        
        public BigDecimal getDepthScore() { return depthScore; }
        public void setDepthScore(BigDecimal depthScore) { this.depthScore = depthScore; }
        
        public BigDecimal getVolatilityScore() { return volatilityScore; }
        public void setVolatilityScore(BigDecimal volatilityScore) { this.volatilityScore = volatilityScore; }
    }
}