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

@Service
public class EspnApiService {
    
    @Value("${app.external.espn.base-url}")
    private String espnBaseUrl;
    
    @Value("${app.external.espn.timeout:5000}")
    private int timeout;
    
    @Value("${app.external.espn.rate-limit:100}")
    private int rateLimit; // requests per minute
    
    private final WebClient webClient;
    private final Map<String, AtomicInteger> rateLimitCounter = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> rateLimitWindow = new ConcurrentHashMap<>();
    private final ReentrantLock rateLimitLock = new ReentrantLock();
    
    public EspnApiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
            .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024 * 10)) // 10MB
            .build();
    }
    
    public Mono<JsonNode> getPlayers(int limit, int offset) {
        String endpoint = String.format("/seasons/2024/athletes?active=true&limit=%d&offset=%d", limit, offset);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getActivePlayers(int season, int limit, int offset) {
        String endpoint = String.format("/seasons/%d/athletes?active=true&limit=%d&offset=%d", season, limit, offset);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getPlayerById(String playerId) {
        String endpoint = String.format("/athletes/%s", playerId);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getTeams() {
        String endpoint = "/teams";
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getTeamById(String teamId) {
        String endpoint = String.format("/teams/%s", teamId);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getSeasonStats(int season) {
        String endpoint = String.format("/seasons/%d/types/2", season); // Regular season
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getWeeklyStats(int season, int week) {
        String endpoint = String.format("/seasons/%d/types/2/weeks/%d", season, week);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getPlayerStats(String playerId, int season) {
        String endpoint = String.format("/athletes/%s/statistics/%d", playerId, season);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getGames(int season, int week) {
        String endpoint = String.format("/seasons/%d/types/2/weeks/%d/events", season, week);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getGameById(String gameId) {
        String endpoint = String.format("/events/%s", gameId);
        return makeApiCall(endpoint);
    }
    
    public Mono<JsonNode> getGameStatistics(String gameId) {
        String endpoint = String.format("/events/%s/competitions/0/competitors", gameId);
        return makeApiCall(endpoint);
    }
    
    private Mono<JsonNode> makeApiCall(String endpoint) {
        return checkRateLimit()
            .then(webClient.get()
                .uri(espnBaseUrl + endpoint)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .timeout(Duration.ofMillis(timeout))
                .doOnNext(response -> incrementRequestCount())
                .onErrorResume(WebClientResponseException.class, ex -> {
                    // Handle different HTTP error codes
                    switch (ex.getStatusCode().value()) {
                        case 404:
                            return Mono.empty(); // Return empty for not found
                        case 429:
                            // Rate limit exceeded - could implement retry logic
                            return Mono.error(new RuntimeException("Rate limit exceeded"));
                        case 503:
                            return Mono.error(new RuntimeException("ESPN API unavailable"));
                        default:
                            return Mono.error(new RuntimeException("ESPN API error: " + ex.getMessage()));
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
                
                if (counter.get() >= rateLimit) {
                    throw new RuntimeException("Rate limit exceeded. Please wait before making more requests.");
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
    
    // Helper methods for parsing ESPN API responses
    public static class EspnPlayerData {
        private String id;
        private String displayName;
        private String position;
        private String teamId;
        private Integer jersey;
        private Double height;
        private Integer weight;
        private Integer experience;
        
        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        
        public String getPosition() { return position; }
        public void setPosition(String position) { this.position = position; }
        
        public String getTeamId() { return teamId; }
        public void setTeamId(String teamId) { this.teamId = teamId; }
        
        public Integer getJersey() { return jersey; }
        public void setJersey(Integer jersey) { this.jersey = jersey; }
        
        public Double getHeight() { return height; }
        public void setHeight(Double height) { this.height = height; }
        
        public Integer getWeight() { return weight; }
        public void setWeight(Integer weight) { this.weight = weight; }
        
        public Integer getExperience() { return experience; }
        public void setExperience(Integer experience) { this.experience = experience; }
    }
    
    public static class EspnTeamData {
        private String id;
        private String name;
        private String abbreviation;
        private String location;
        private String color;
        private String alternateColor;
        
        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getAbbreviation() { return abbreviation; }
        public void setAbbreviation(String abbreviation) { this.abbreviation = abbreviation; }
        
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
        
        public String getAlternateColor() { return alternateColor; }
        public void setAlternateColor(String alternateColor) { this.alternateColor = alternateColor; }
    }
    
    public static class EspnGameStats {
        private String playerId;
        private String gameId;
        private Integer week;
        private Integer season;
        private Map<String, Object> statistics;
        
        // Getters and setters
        public String getPlayerId() { return playerId; }
        public void setPlayerId(String playerId) { this.playerId = playerId; }
        
        public String getGameId() { return gameId; }
        public void setGameId(String gameId) { this.gameId = gameId; }
        
        public Integer getWeek() { return week; }
        public void setWeek(Integer week) { this.week = week; }
        
        public Integer getSeason() { return season; }
        public void setSeason(Integer season) { this.season = season; }
        
        public Map<String, Object> getStatistics() { return statistics; }
        public void setStatistics(Map<String, Object> statistics) { this.statistics = statistics; }
    }
}