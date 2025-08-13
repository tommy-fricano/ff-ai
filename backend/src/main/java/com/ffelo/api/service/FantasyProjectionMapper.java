package com.ffelo.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service that maps ESPN fantasy projections and rankings to ELO ratings
 * Provides dynamic ELO calculation based on real fantasy football data
 */
@Service
public class FantasyProjectionMapper {
    
    private static final Logger logger = LoggerFactory.getLogger(FantasyProjectionMapper.class);
    
    // ELO rating ranges by position based on fantasy performance tiers
    private static final Map<PlayerPosition, EloRange> POSITION_ELO_RANGES = Map.of(
        PlayerPosition.QB, new EloRange(1300, 1900),
        PlayerPosition.RB, new EloRange(1250, 1950),
        PlayerPosition.WR, new EloRange(1200, 1900),
        PlayerPosition.TE, new EloRange(1200, 1750)
    );
    
    // Fantasy points thresholds for tier classification
    private static final Map<PlayerPosition, List<Double>> TIER_THRESHOLDS = Map.of(
        PlayerPosition.QB, Arrays.asList(25.0, 22.0, 19.0, 16.0, 13.0), // Elite, Tier1, Tier2, Tier3, Tier4
        PlayerPosition.RB, Arrays.asList(20.0, 17.0, 14.0, 11.0, 8.0),
        PlayerPosition.WR, Arrays.asList(18.0, 15.0, 12.0, 9.0, 6.0),
        PlayerPosition.TE, Arrays.asList(15.0, 12.0, 9.0, 6.0, 3.0)
    );
    
    /**
     * Maps ESPN fantasy projections to ELO ratings for a list of players
     */
    public Map<String, BigDecimal> mapProjectionsToElo(JsonNode fantasyData, List<Player> existingPlayers) {
        Map<String, BigDecimal> eloMappings = new HashMap<>();
        
        if (fantasyData == null || !fantasyData.has("players")) {
            logger.warn("No fantasy player data found in ESPN response");
            return eloMappings;
        }
        
        try {
            // Group existing players by ESPN ID for quick lookup
            Map<String, Player> playerLookup = existingPlayers.stream()
                .filter(p -> p.getEspnId() != null)
                .collect(Collectors.toMap(Player::getEspnId, p -> p));
            
            JsonNode players = fantasyData.get("players");
            Map<PlayerPosition, List<FantasyPlayerRanking>> positionRankings = new HashMap<>();
            
            // First pass: collect and rank players by position
            for (JsonNode playerNode : players) {
                try {
                    FantasyPlayerRanking ranking = parseFantasyPlayer(playerNode);
                    if (ranking != null && playerLookup.containsKey(ranking.getEspnId())) {
                        Player player = playerLookup.get(ranking.getEspnId());
                        ranking.setPosition(player.getPosition());
                        
                        positionRankings.computeIfAbsent(player.getPosition(), k -> new ArrayList<>())
                            .add(ranking);
                    }
                } catch (Exception e) {
                    logger.debug("Error parsing fantasy player: {}", e.getMessage());
                }
            }
            
            // Second pass: calculate ELO ratings based on rankings within each position
            for (Map.Entry<PlayerPosition, List<FantasyPlayerRanking>> entry : positionRankings.entrySet()) {
                PlayerPosition position = entry.getKey();
                List<FantasyPlayerRanking> rankings = entry.getValue();
                
                // Sort by projected points (descending)
                rankings.sort((a, b) -> Double.compare(b.getProjectedPoints(), a.getProjectedPoints()));
                
                // Calculate ELO ratings based on ranking within position
                Map<String, BigDecimal> positionElos = calculatePositionEloRatings(position, rankings);
                eloMappings.putAll(positionElos);
            }
            
            logger.info("Successfully mapped {} players to ELO ratings", eloMappings.size());
            
        } catch (Exception e) {
            logger.error("Error mapping fantasy projections to ELO: {}", e.getMessage());
        }
        
        return eloMappings;
    }
    
    /**
     * Calculates ELO ratings for players within a specific position based on their fantasy rankings
     */
    private Map<String, BigDecimal> calculatePositionEloRatings(PlayerPosition position, List<FantasyPlayerRanking> rankings) {
        Map<String, BigDecimal> eloMappings = new HashMap<>();
        
        if (rankings.isEmpty()) {
            return eloMappings;
        }
        
        EloRange range = POSITION_ELO_RANGES.get(position);
        if (range == null) {
            logger.warn("No ELO range defined for position: {}", position);
            return eloMappings;
        }
        
        int totalPlayers = rankings.size();
        
        for (int i = 0; i < totalPlayers; i++) {
            FantasyPlayerRanking ranking = rankings.get(i);
            
            // Calculate ELO based on multiple factors
            BigDecimal baseElo = calculateBaseEloFromRanking(i, totalPlayers, range);
            BigDecimal projectionBonus = calculateProjectionBonus(ranking, position);
            BigDecimal consistencyBonus = calculateConsistencyBonus(ranking);
            BigDecimal tierBonus = calculateTierBonus(ranking, position);
            
            BigDecimal finalElo = baseElo
                .add(projectionBonus)
                .add(consistencyBonus)
                .add(tierBonus)
                .setScale(0, RoundingMode.HALF_UP);
            
            // Ensure ELO stays within position range
            finalElo = finalElo.max(BigDecimal.valueOf(range.getMin()))
                             .min(BigDecimal.valueOf(range.getMax()));
            
            eloMappings.put(ranking.getEspnId(), finalElo);
            
            logger.debug("Mapped {} ({}) to ELO {}: rank {}/{}, proj {}, tier {}", 
                ranking.getName(), position, finalElo, i+1, totalPlayers, 
                ranking.getProjectedPoints(), ranking.getTier());
        }
        
        return eloMappings;
    }
    
    /**
     * Calculate base ELO from ranking within position (70% of final rating)
     */
    private BigDecimal calculateBaseEloFromRanking(int rank, int totalPlayers, EloRange range) {
        // Use exponential decay for ranking - top players get disproportionally higher ratings
        double rankPercentile = 1.0 - (double) rank / totalPlayers;
        double exponentialPercentile = Math.pow(rankPercentile, 0.7); // Favor top players
        
        double eloRange = range.getMax() - range.getMin();
        double baseElo = range.getMin() + (eloRange * exponentialPercentile);
        
        return BigDecimal.valueOf(baseElo).setScale(0, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate bonus based on projected points relative to position average (15% of final rating)
     */
    private BigDecimal calculateProjectionBonus(FantasyPlayerRanking ranking, PlayerPosition position) {
        double projectedPoints = ranking.getProjectedPoints();
        
        // Get position-specific point thresholds
        List<Double> thresholds = TIER_THRESHOLDS.get(position);
        if (thresholds == null || thresholds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        
        double averagePoints = thresholds.get(2); // Tier 2 as average
        double pointsDifference = projectedPoints - averagePoints;
        
        // Scale the bonus: +/-50 ELO for significant differences
        double bonus = (pointsDifference / averagePoints) * 50;
        bonus = Math.max(-50, Math.min(50, bonus)); // Cap bonus at ±50
        
        return BigDecimal.valueOf(bonus).setScale(0, RoundingMode.HALF_UP);
    }
    
    /**
     * Calculate bonus based on consistency/ownership (10% of final rating)
     */
    private BigDecimal calculateConsistencyBonus(FantasyPlayerRanking ranking) {
        // Higher ownership typically indicates more consistent/reliable players
        double ownership = ranking.getOwnership();
        
        if (ownership > 80) return BigDecimal.valueOf(25); // High ownership
        if (ownership > 60) return BigDecimal.valueOf(15); // Medium-high ownership
        if (ownership > 40) return BigDecimal.valueOf(5);  // Medium ownership
        if (ownership > 20) return BigDecimal.valueOf(-5); // Low ownership
        return BigDecimal.valueOf(-15); // Very low ownership
    }
    
    /**
     * Calculate bonus based on tier classification (5% of final rating)
     */
    private BigDecimal calculateTierBonus(FantasyPlayerRanking ranking, PlayerPosition position) {
        String tier = ranking.getTier();
        
        if ("ELITE".equalsIgnoreCase(tier)) return BigDecimal.valueOf(30);
        if ("TIER1".equalsIgnoreCase(tier)) return BigDecimal.valueOf(20);
        if ("TIER2".equalsIgnoreCase(tier)) return BigDecimal.valueOf(10);
        if ("TIER3".equalsIgnoreCase(tier)) return BigDecimal.valueOf(0);
        if ("TIER4".equalsIgnoreCase(tier)) return BigDecimal.valueOf(-10);
        return BigDecimal.valueOf(-20); // Lower tiers
    }
    
    /**
     * Parse ESPN fantasy player data from JSON
     */
    private FantasyPlayerRanking parseFantasyPlayer(JsonNode playerNode) {
        try {
            FantasyPlayerRanking ranking = new FantasyPlayerRanking();
            
            // ESPN data structure: playerNode contains a 'player' object with the actual data
            JsonNode player = playerNode.path("player");
            if (player.isMissingNode()) {
                logger.debug("No player object found in node");
                return null;
            }
            
            // Basic player info
            ranking.setEspnId(player.get("id").asText());
            ranking.setName(player.path("fullName").asText());
            
            // Get the highest season stats for fantasy points calculation
            JsonNode stats = playerNode.path("player").path("stats");
            double projectedPoints = 0.0;
            
            if (stats.isArray() && stats.size() > 0) {
                // Find the season total stats (statSplitTypeId = 0, seasonId = 2024)
                for (JsonNode statEntry : stats) {
                    if (statEntry.path("seasonId").asInt() == 2024 && 
                        statEntry.path("statSplitTypeId").asInt() == 0) {
                        
                        JsonNode statValues = statEntry.path("stats");
                        if (!statValues.isMissingNode()) {
                            projectedPoints = calculateFantasyPointsFromEspnStats(statValues);
                            break;
                        }
                    }
                }
            }
            
            ranking.setProjectedPoints(projectedPoints);
            
            // Ownership data
            JsonNode ownership = player.path("ownership");
            if (!ownership.isMissingNode()) {
                ranking.setOwnership((int) ownership.path("percentOwned").asDouble(0));
            }
            
            // Get draft ranking for tier determination
            JsonNode rankings = player.path("draftRanksByRankType").path("PPR");
            if (!rankings.isMissingNode()) {
                int rank = rankings.path("rank").asInt(999);
                ranking.setTier(determineTierFromRank(rank));
            } else {
                ranking.setTier(determineTier(projectedPoints));
            }
            
            return ranking;
            
        } catch (Exception e) {
            logger.debug("Error parsing fantasy player: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * Calculate fantasy points from ESPN stats using their stat IDs and standard PPR scoring
     */
    private double calculateFantasyPointsFromEspnStats(JsonNode stats) {
        double points = 0.0;
        
        // ESPN stat IDs for fantasy scoring:
        // 0: Passing Attempts, 1: Passing Completions, 3: Passing Yards, 4: Passing TDs, 20: Interceptions
        // 23: Rushing Attempts, 24: Rushing Yards, 25: Rushing TDs
        // 42: Receptions, 43: Receiving Yards, 44: Receiving TDs
        
        // Passing stats (QBs)
        points += stats.path("3").asDouble(0) * 0.04;   // Passing yards (0.04 per yard)
        points += stats.path("4").asDouble(0) * 4.0;    // Passing TDs (4 pts each)
        points += stats.path("20").asDouble(0) * -2.0;  // Interceptions (-2 pts each)
        
        // Rushing stats (RBs, QBs)
        points += stats.path("24").asDouble(0) * 0.1;   // Rushing yards (0.1 per yard)
        points += stats.path("25").asDouble(0) * 6.0;   // Rushing TDs (6 pts each)
        
        // Receiving stats (WRs, TEs, RBs) - PPR scoring
        points += stats.path("42").asDouble(0) * 1.0;   // Receptions (1 pt each - PPR)
        points += stats.path("43").asDouble(0) * 0.1;   // Receiving yards (0.1 per yard)  
        points += stats.path("44").asDouble(0) * 6.0;   // Receiving TDs (6 pts each)
        
        return points;
    }
    
    /**
     * Calculate fantasy points from raw stats using standard PPR scoring (fallback method)
     */
    private double calculateFantasyPoints(JsonNode stats) {
        double points = 0.0;
        
        // Passing stats
        points += stats.path("passing_yards").asDouble(0) * 0.04;
        points += stats.path("passing_touchdowns").asDouble(0) * 4.0;
        points += stats.path("interceptions").asDouble(0) * -2.0;
        
        // Rushing stats
        points += stats.path("rushing_yards").asDouble(0) * 0.1;
        points += stats.path("rushing_touchdowns").asDouble(0) * 6.0;
        
        // Receiving stats (PPR)
        points += stats.path("receptions").asDouble(0) * 1.0; // PPR
        points += stats.path("receiving_yards").asDouble(0) * 0.1;
        points += stats.path("receiving_touchdowns").asDouble(0) * 6.0;
        
        return points;
    }
    
    /**
     * Determine tier classification from ESPN draft rank
     */
    private String determineTierFromRank(int rank) {
        if (rank <= 12) return "ELITE";        // Top 12 picks (likely first round)
        if (rank <= 36) return "TIER1";        // Rounds 2-3 (picks 13-36)
        if (rank <= 72) return "TIER2";        // Rounds 4-6 (picks 37-72)
        if (rank <= 120) return "TIER3";       // Rounds 7-10 (picks 73-120)
        if (rank <= 180) return "TIER4";       // Rounds 11-15 (picks 121-180)
        return "TIER5";                        // Later picks
    }
    
    /**
     * Determine tier classification based on projected points
     */
    private String determineTier(double projectedPoints) {
        if (projectedPoints >= 20) return "ELITE";
        if (projectedPoints >= 15) return "TIER1";
        if (projectedPoints >= 12) return "TIER2";
        if (projectedPoints >= 9) return "TIER3";
        if (projectedPoints >= 6) return "TIER4";
        return "TIER5";
    }
    
    /**
     * Data classes
     */
    private static class EloRange {
        private final int min;
        private final int max;
        
        public EloRange(int min, int max) {
            this.min = min;
            this.max = max;
        }
        
        public int getMin() { return min; }
        public int getMax() { return max; }
    }
    
    private static class FantasyPlayerRanking {
        private String espnId;
        private String name;
        private PlayerPosition position;
        private double projectedPoints;
        private int ownership;
        private String tier;
        
        // Getters and setters
        public String getEspnId() { return espnId; }
        public void setEspnId(String espnId) { this.espnId = espnId; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public PlayerPosition getPosition() { return position; }
        public void setPosition(PlayerPosition position) { this.position = position; }
        
        public double getProjectedPoints() { return projectedPoints; }
        public void setProjectedPoints(double projectedPoints) { this.projectedPoints = projectedPoints; }
        
        public int getOwnership() { return ownership; }
        public void setOwnership(int ownership) { this.ownership = ownership; }
        
        public String getTier() { return tier; }
        public void setTier(String tier) { this.tier = tier; }
    }
}