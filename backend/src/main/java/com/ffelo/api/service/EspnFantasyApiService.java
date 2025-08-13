package com.ffelo.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.time.LocalDateTime;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Service for accessing ESPN Fantasy Football API endpoints
 * Used to fetch fantasy projections, rankings, and scoring data
 */
@Service
public class EspnFantasyApiService {
    
    private static final Logger logger = LoggerFactory.getLogger(EspnFantasyApiService.class);
    
    private static final String ESPN_FANTASY_BASE_URL = "https://lm-api-reads.fantasy.espn.com/apis/v3/games/ffl";
    private static final int DEFAULT_TIMEOUT = 10000; // 10 seconds for fantasy API
    private static final int DEFAULT_RATE_LIMIT = 50; // More conservative rate limit
    
    private final WebClient webClient;
    private final Map<String, AtomicInteger> rateLimitCounter = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> rateLimitWindow = new ConcurrentHashMap<>();
    private final ReentrantLock rateLimitLock = new ReentrantLock();
    
    public EspnFantasyApiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024 * 20)) // 20MB for fantasy data
            .build();
    }
    
    /**
     * Get fantasy players for a specific season with projections
     * Uses the public fantasy API that doesn't require authentication
     */
    public Mono<JsonNode> getFantasyPlayers(int season, int limit) {
        String endpoint = String.format("/seasons/%d/segments/0/leaguedefaults/1", season);
        
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "kona_player_info",
            "X-Fantasy-Filter", String.format("{\"players\":{\"limit\":%d,\"sortPercOwned\":{\"sortAsc\":false,\"sortPriority\":1}}}", limit)
        ));
    }
    
    /**
     * Get fantasy player projections for a specific season
     * PPR (Points Per Reception) scoring format
     */
    public Mono<JsonNode> getFantasyProjections(int season, int limit) {
        String endpoint = String.format("/seasons/%d/segments/0/leaguedefaults/1", season);
        
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "players_wl",
            "X-Fantasy-Filter", String.format("{\"players\":{\"limit\":%d,\"sortPercOwned\":{\"sortAsc\":false,\"sortPriority\":1}}}", limit)
        ));
    }
    
    /**
     * Get fantasy rankings and projections using different scoring formats
     * @param season The NFL season year
     * @param scoringPeriodId Current scoring period (week)
     * @param limit Number of players to return
     * @param pprFormat 1=Standard, 3=PPR, 4=Half-PPR
     */
    public Mono<JsonNode> getFantasyRankings(int season, int scoringPeriodId, int limit, int pprFormat) {
        String endpoint = String.format("/seasons/%d/segments/0/leaguedefaults/%d", season, pprFormat);
        
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "kona_player_info",
            "scoringPeriodId", String.valueOf(scoringPeriodId),
            "X-Fantasy-Filter", String.format("{\"players\":{\"limit\":%d,\"sortPercOwned\":{\"sortAsc\":false,\"sortPriority\":1}}}", limit)
        ));
    }
    
    /**
     * Get detailed player information including projections and ownership
     */
    public Mono<JsonNode> getDetailedPlayerInfo(int season, List<String> playerIds) {
        String endpoint = String.format("/seasons/%d/segments/0/leaguedefaults/1", season);
        
        String playerFilter = String.join(",", playerIds);
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "players_wl",
            "X-Fantasy-Filter", String.format("{\"players\":{\"filterIds\":{\"value\":[%s]}}}", playerFilter)
        ));
    }
    
    /**
     * Get fantasy football news and player updates
     */
    public Mono<JsonNode> getFantasyNews(int season, int limit) {
        String endpoint = String.format("/seasons/%d/segments/0/leaguedefaults/1", season);
        
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "player_news",
            "X-Fantasy-Filter", String.format("{\"players\":{\"limit\":%d}}", limit)
        ));
    }
    
    /**
     * Get platform settings which include scoring configurations
     */
    public Mono<JsonNode> getPlatformSettings(int season) {
        String endpoint = String.format("/seasons/%d", season);
        
        return makeFantasyApiCall(endpoint, Map.of(
            "view", "chui_default_platformsettings"
        ));
    }
    
    private Mono<JsonNode> makeFantasyApiCall(String endpoint, Map<String, String> params) {
        return checkRateLimit()
            .then(Mono.fromCallable(() -> {
                WebClient.RequestHeadersSpec<?> request = webClient.get()
                    .uri(ESPN_FANTASY_BASE_URL + endpoint + "?" + 
                        params.entrySet().stream()
                            .filter(entry -> !entry.getKey().startsWith("X-"))
                            .map(entry -> entry.getKey() + "=" + entry.getValue())
                            .reduce((a, b) -> a + "&" + b)
                            .orElse(""));
                
                // Add custom headers
                params.entrySet().stream()
                    .filter(entry -> entry.getKey().startsWith("X-"))
                    .forEach(entry -> request.header(entry.getKey(), entry.getValue()));
                
                return request;
            }))
            .flatMap(request -> request.retrieve()
                .bodyToMono(JsonNode.class)
                .timeout(Duration.ofMillis(DEFAULT_TIMEOUT))
                .doOnNext(response -> {
                    incrementRequestCount();
                    logger.debug("ESPN Fantasy API call successful: {}", endpoint);
                })
                .doOnError(error -> logger.error("ESPN Fantasy API call failed for {}: {}", endpoint, error.getMessage()))
                .onErrorResume(WebClientResponseException.class, ex -> {
                    logger.error("ESPN Fantasy API HTTP error for {}: {} - {}", endpoint, ex.getStatusCode(), ex.getMessage());
                    switch (ex.getStatusCode().value()) {
                        case 404:
                            return Mono.empty(); // Return empty for not found
                        case 429:
                            return Mono.error(new RuntimeException("Fantasy API rate limit exceeded"));
                        case 403:
                            return Mono.error(new RuntimeException("Fantasy API access forbidden - may require authentication"));
                        case 503:
                            return Mono.error(new RuntimeException("Fantasy API unavailable"));
                        default:
                            return Mono.error(new RuntimeException("Fantasy API error: " + ex.getMessage()));
                    }
                })
            );
    }
    
    private Mono<Void> checkRateLimit() {
        return Mono.fromRunnable(() -> {
            rateLimitLock.lock();
            try {
                String currentMinute = getCurrentMinuteKey();
                AtomicInteger counter = rateLimitCounter.computeIfAbsent(currentMinute, k -> new AtomicInteger(0));
                LocalDateTime window = rateLimitWindow.get(currentMinute);
                
                if (window == null || window.isBefore(LocalDateTime.now().minusMinutes(1))) {
                    // Reset counter for new window
                    counter.set(0);
                    rateLimitWindow.put(currentMinute, LocalDateTime.now());
                }
                
                if (counter.get() >= DEFAULT_RATE_LIMIT) {
                    throw new RuntimeException("Fantasy API rate limit exceeded. Please wait before making more requests.");
                }
            } finally {
                rateLimitLock.unlock();
            }
        });
    }
    
    private void incrementRequestCount() {
        rateLimitLock.lock();
        try {
            String currentMinute = getCurrentMinuteKey();
            rateLimitCounter.computeIfAbsent(currentMinute, k -> new AtomicInteger(0)).incrementAndGet();
        } finally {
            rateLimitLock.unlock();
        }
    }
    
    private String getCurrentMinuteKey() {
        LocalDateTime now = LocalDateTime.now();
        return String.format("%04d-%02d-%02d-%02d-%02d", 
            now.getYear(), now.getMonthValue(), now.getDayOfMonth(), 
            now.getHour(), now.getMinute());
    }
    
    /**
     * Data classes for ESPN Fantasy API responses
     */
    public static class FantasyPlayerData {
        private String id;
        private String fullName;
        private String position;
        private String proTeamId;
        private Double projectedPoints;
        private Double averageProjectedPoints;
        private Integer ownership;
        private Integer ranking;
        private Map<String, Object> stats;
        
        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public String getProTeamId() { return proTeamId; }
        public void setProTeamId(String proTeamId) { this.proTeamId = proTeamId; }
        
        public Double getProjectedPoints() { return projectedPoints; }
        public void setProjectedPoints(Double projectedPoints) { this.projectedPoints = projectedPoints; }
        
        public Double getAverageProjectedPoints() { return averageProjectedPoints; }
        public void setAverageProjectedPoints(Double averageProjectedPoints) { this.averageProjectedPoints = averageProjectedPoints; }
        
        public Integer getOwnership() { return ownership; }
        public void setOwnership(Integer ownership) { this.ownership = ownership; }
        
        public Integer getRanking() { return ranking; }
        public void setRanking(Integer ranking) { this.ranking = ranking; }
        
        public Map<String, Object> getStats() { return stats; }
        public void setStats(Map<String, Object> stats) { this.stats = stats; }
    }
    
    public static class FantasyProjection {
        private String playerId;
        private String position;
        private Double projectedPoints;
        private Double projectedPointsStdDev;
        private Integer projectedRanking;
        private String tier;
        private Double consistency;
        
        // Getters and setters
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public Double getProjectedPoints() { return projectedPoints; }
        public void setProjectedPoints(Double projectedPoints) { this.projectedPoints = projectedPoints; }
        
        public Double getProjectedPointsStdDev() { return projectedPointsStdDev; }
        public void setProjectedPointsStdDev(Double projectedPointsStdDev) { this.projectedPointsStdDev = projectedPointsStdDev; }
        
        public Integer getProjectedRanking() { return projectedRanking; }
        public void setProjectedRanking(Integer projectedRanking) { this.projectedRanking = projectedRanking; }
        
        public String getTier() { return tier; }
        public void setTier(String tier) { this.tier = tier; }
        
        public Double getConsistency() { return consistency; }
        public void setConsistency(Double consistency) { this.consistency = consistency; }
    }
}