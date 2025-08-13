package com.ffelo.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ffelo.api.model.Player;
import com.ffelo.api.repository.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service that orchestrates fetching ESPN fantasy data and calculating ELO ratings
 * Provides the main interface for updating player ELO ratings based on fantasy projections
 */
@Service
public class FantasyEloService {
    
    private static final Logger logger = LoggerFactory.getLogger(FantasyEloService.class);
    
    @Autowired
    private EspnFantasyApiService espnFantasyApiService;
    
    @Autowired
    private FantasyProjectionMapper projectionMapper;
    
    @Autowired
    private PlayerRepository playerRepository;
    
    /**
     * Updates ELO ratings for all players based on current ESPN fantasy projections
     * This is the main method for synchronizing ELO ratings with real fantasy data
     */
    @Transactional
    public Mono<FantasyEloUpdateResult> updateAllPlayerEloFromFantasy(int season) {
        logger.info("Starting fantasy ELO update for season {}", season);
        
        return fetchFantasyProjections(season)
            .flatMap(fantasyData -> {
                try {
                    List<Player> allPlayers = playerRepository.findAll();
                    
                    if (allPlayers.isEmpty()) {
                        logger.warn("No players found in database for ELO update");
                        return Mono.just(new FantasyEloUpdateResult(0, 0, "No players found"));
                    }
                    
                    // Map fantasy projections to ELO ratings
                    Map<String, BigDecimal> eloMappings = projectionMapper.mapProjectionsToElo(fantasyData, allPlayers);
                    
                    if (eloMappings.isEmpty()) {
                        logger.warn("No ELO mappings generated from fantasy data");
                        return Mono.just(new FantasyEloUpdateResult(0, allPlayers.size(), "No fantasy data mappings"));
                    }
                    
                    // Update player ELO ratings
                    int updatedCount = updatePlayerEloRatings(eloMappings);
                    
                    String message = String.format("Updated ELO for %d/%d players", updatedCount, allPlayers.size());
                    logger.info(message);
                    
                    return Mono.just(new FantasyEloUpdateResult(updatedCount, allPlayers.size(), message));
                    
                } catch (Exception e) {
                    logger.error("Error processing fantasy ELO update: {}", e.getMessage());
                    return Mono.just(new FantasyEloUpdateResult(0, 0, "Error: " + e.getMessage()));
                }
            })
            .onErrorResume(error -> {
                logger.error("Fantasy ELO update failed: {}", error.getMessage());
                return Mono.just(new FantasyEloUpdateResult(0, 0, "Failed: " + error.getMessage()));
            });
    }
    
    /**
     * Updates ELO rating for a specific player based on fantasy projections
     */
    @Transactional
    public Mono<BigDecimal> updatePlayerEloFromFantasy(String espnId, int season) {
        return espnFantasyApiService.getDetailedPlayerInfo(season, List.of(espnId))
            .flatMap(fantasyData -> {
                try {
                    Optional<Player> playerOpt = playerRepository.findByEspnId(espnId);
                    if (playerOpt.isEmpty()) {
                        logger.warn("Player not found for ESPN ID: {}", espnId);
                        return Mono.just(BigDecimal.ZERO);
                    }
                    
                    Player player = playerOpt.get();
                    List<Player> singlePlayerList = List.of(player);
                    
                    Map<String, BigDecimal> eloMappings = projectionMapper.mapProjectionsToElo(fantasyData, singlePlayerList);
                    
                    if (eloMappings.containsKey(espnId)) {
                        BigDecimal newElo = eloMappings.get(espnId);
                        updatePlayerElo(player, newElo);
                        logger.info("Updated ELO for player {} to {}", player.getName(), newElo);
                        return Mono.just(newElo);
                    } else {
                        logger.warn("No ELO mapping found for player: {}", espnId);
                        return Mono.just(player.getCurrentEloRating());
                    }
                    
                } catch (Exception e) {
                    logger.error("Error updating ELO for player {}: {}", espnId, e.getMessage());
                    return Mono.error(e);
                }
            });
    }
    
    /**
     * Fetches fantasy projections from ESPN API
     * Tries multiple endpoints to get the most comprehensive data
     */
    private Mono<JsonNode> fetchFantasyProjections(int season) {
        // Try to get fantasy projections (PPR format)
        return espnFantasyApiService.getFantasyProjections(season, 500)
            .switchIfEmpty(
                // Fallback to general fantasy rankings
                espnFantasyApiService.getFantasyRankings(season, getCurrentScoringPeriod(), 500, 3)
            )
            .switchIfEmpty(
                // Final fallback to basic player info
                espnFantasyApiService.getFantasyPlayers(season, 500)
            )
            .doOnNext(data -> logger.debug("Successfully fetched fantasy data for {} players", 
                data.path("players").size()))
            .doOnError(error -> logger.error("Failed to fetch fantasy projections: {}", error.getMessage()));
    }
    
    /**
     * Updates ELO ratings for multiple players
     */
    private int updatePlayerEloRatings(Map<String, BigDecimal> eloMappings) {
        int updatedCount = 0;
        
        for (Map.Entry<String, BigDecimal> entry : eloMappings.entrySet()) {
            String espnId = entry.getKey();
            BigDecimal newElo = entry.getValue();
            
            Optional<Player> playerOpt = playerRepository.findByEspnId(espnId);
            if (playerOpt.isPresent()) {
                Player player = playerOpt.get();
                
                // Only update if the new ELO is significantly different (>10 points)
                BigDecimal currentElo = player.getCurrentEloRating();
                if (currentElo == null || newElo.subtract(currentElo).abs().compareTo(BigDecimal.valueOf(10)) > 0) {
                    updatePlayerElo(player, newElo);
                    updatedCount++;
                    
                    logger.debug("Updated {} ELO: {} -> {}", player.getName(), currentElo, newElo);
                }
            } else {
                logger.debug("Player not found for ESPN ID: {}", espnId);
            }
        }
        
        return updatedCount;
    }
    
    /**
     * Updates a single player's ELO rating
     */
    private void updatePlayerElo(Player player, BigDecimal newElo) {
        BigDecimal oldElo = player.getCurrentEloRating();
        
        // Update current ELO
        player.setCurrentEloRating(newElo);
        
        // Update peak ELO if necessary
        if (player.getPeakEloRating() == null || newElo.compareTo(player.getPeakEloRating()) > 0) {
            player.setPeakEloRating(newElo);
        }
        
        playerRepository.save(player);
        
        logger.debug("Player {} ELO updated from {} to {}", player.getName(), oldElo, newElo);
    }
    
    /**
     * Gets the current NFL scoring period (week)
     * For now, returns a default value - could be enhanced to calculate actual current week
     */
    private int getCurrentScoringPeriod() {
        // This could be enhanced to calculate the actual current NFL week
        // For now, return week 1 as default
        return 1;
    }
    
    /**
     * Result object for ELO update operations
     */
    public static class FantasyEloUpdateResult {
        private final int updatedCount;
        private final int totalCount;
        private final String message;
        
        public FantasyEloUpdateResult(int updatedCount, int totalCount, String message) {
            this.updatedCount = updatedCount;
            this.totalCount = totalCount;
            this.message = message;
        }
        
        public int getUpdatedCount() { return updatedCount; }
        public int getTotalCount() { return totalCount; }
        public String getMessage() { return message; }
        
        @Override
        public String toString() {
            return String.format("FantasyEloUpdateResult{updated=%d, total=%d, message='%s'}", 
                updatedCount, totalCount, message);
        }
    }
}