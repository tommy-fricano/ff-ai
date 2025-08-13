package com.ffelo.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ffelo.api.model.*;
import com.ffelo.api.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class DataIngestionService {
    
    private static final Logger logger = LoggerFactory.getLogger(DataIngestionService.class);
    
    @Autowired
    private EspnApiService espnApiService;
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private TeamRepository teamRepository;
    
    @Autowired
    private GameStatisticsRepository gameStatisticsRepository;
    
    @Autowired
    private PlayerEloHistoryRepository eloHistoryRepository;
    
    @Autowired
    private EloRatingService eloRatingService;
    
    @Autowired
    private EspnDataAdapter espnDataAdapter;
    
    @Transactional
    public Mono<Void> ingestPlayersFromEspn(int limit, int offset) {
        return espnApiService.getPlayers(limit, offset)
            .flatMapMany(espnDataAdapter::processPlayersFromList)
            .filter(EspnDataAdapter.SimplePlayerData::hasValidData)
            .doOnNext(this::savePlayerData)
            .then();
    }
    
    @Transactional
    public Mono<Void> ingestTeamsFromEspn() {
        return espnApiService.getTeams()
            .flatMapMany(espnDataAdapter::processTeamsFromList)
            .filter(EspnDataAdapter.SimpleTeamData::hasValidData)
            .doOnNext(this::saveTeamData)
            .then();
    }
    
    @Transactional
    public Mono<Void> ingestWeeklyStats(int season, int week) {
        return espnApiService.getWeeklyStats(season, week)
            .doOnNext(response -> processWeeklyStatsResponse(response, season, week))
            .then();
    }
    
    @Transactional
    public Mono<Void> ingestPlayerStats(String espnPlayerId, int season) {
        return playerRepository.findByEspnId(espnPlayerId)
            .map(player -> espnApiService.getPlayerStats(espnPlayerId, season)
                .doOnNext(response -> processPlayerStatsResponse(response, player, season))
                .then())
            .orElse(Mono.empty());
    }
    
    private void processPlayersResponse(JsonNode response) {
        if (response.has("items")) {
            for (JsonNode playerNode : response.get("items")) {
                try {
                    processPlayerNode(playerNode);
                } catch (Exception e) {
                    logger.error("Error processing player node: {}", e.getMessage());
                }
            }
        }
    }
    
    private void processPlayerNode(JsonNode playerNode) {
        String espnId = playerNode.get("id").asText();
        
        // Check if player already exists
        Optional<Player> existingPlayer = playerRepository.findByEspnId(espnId);
        Player player = existingPlayer.orElse(new Player());
        
        // Update player information
        player.setEspnId(espnId);
        player.setName(playerNode.get("displayName").asText());
        
        // Parse position
        if (playerNode.has("position")) {
            String positionStr = playerNode.get("position").get("abbreviation").asText();
            try {
                PlayerPosition position = PlayerPosition.valueOf(positionStr);
                player.setPosition(position);
                
                // Initialize ELO if new player
                if (existingPlayer.isEmpty()) {
                    player.setCurrentEloRating(position.getDefaultEloRating());
                    player.setPeakEloRating(position.getDefaultEloRating());
                }
            } catch (IllegalArgumentException e) {
                logger.warn("Unknown position: {}", positionStr);
                return; // Skip this player
            }
        }
        
        // Parse team
        if (playerNode.has("team")) {
            String teamId = playerNode.get("team").get("id").asText();
            // This is a simplified lookup - in reality, you'd need to map ESPN team IDs
            Optional<Team> team = findTeamByEspnId(teamId);
            team.ifPresent(player::setTeam);
        }
        
        // Parse physical attributes
        if (playerNode.has("jersey")) {
            player.setJerseyNumber(playerNode.get("jersey").asInt());
        }
        
        if (playerNode.has("height")) {
            player.setHeightInches((int) (playerNode.get("height").asDouble() * 12)); // Convert feet to inches
        }
        
        if (playerNode.has("weight")) {
            player.setWeightLbs(playerNode.get("weight").asInt());
        }
        
        if (playerNode.has("experience") && playerNode.get("experience").has("years")) {
            player.setExperience(playerNode.get("experience").get("years").asInt());
        }
        
        playerRepository.save(player);
        logger.debug("Processed player: {} ({})", player.getName(), player.getEspnId());
    }
    
    private void processTeamsResponse(JsonNode response) {
        if (response.has("items")) {
            for (JsonNode teamNode : response.get("items")) {
                try {
                    processTeamNode(teamNode);
                } catch (Exception e) {
                    logger.error("Error processing team node: {}", e.getMessage());
                }
            }
        }
    }
    
    private void processTeamNode(JsonNode teamNode) {
        String abbreviation = teamNode.get("abbreviation").asText();
        
        Optional<Team> existingTeam = teamRepository.findByAbbreviation(abbreviation);
        Team team = existingTeam.orElse(new Team());
        
        team.setName(teamNode.get("displayName").asText());
        team.setAbbreviation(abbreviation);
        team.setCity(teamNode.get("location").asText());
        
        if (teamNode.has("color")) {
            team.setPrimaryColor("#" + teamNode.get("color").asText());
        }
        
        if (teamNode.has("alternateColor")) {
            team.setSecondaryColor("#" + teamNode.get("alternateColor").asText());
        }
        
        if (teamNode.has("logos") && teamNode.get("logos").isArray() && teamNode.get("logos").size() > 0) {
            team.setLogoUrl(teamNode.get("logos").get(0).get("href").asText());
        }
        
        teamRepository.save(team);
        logger.debug("Processed team: {} ({})", team.getName(), team.getAbbreviation());
    }
    
    private void processWeeklyStatsResponse(JsonNode response, int season, int week) {
        if (response.has("events")) {
            for (JsonNode eventNode : response.get("events")) {
                try {
                    processGameNode(eventNode, season, week);
                } catch (Exception e) {
                    logger.error("Error processing game node: {}", e.getMessage());
                }
            }
        }
    }
    
    private void processGameNode(JsonNode gameNode, int season, int week) {
        String gameId = gameNode.get("id").asText();
        
        // Process competitor statistics
        if (gameNode.has("competitions")) {
            for (JsonNode competitionNode : gameNode.get("competitions")) {
                if (competitionNode.has("competitors")) {
                    for (JsonNode competitorNode : competitionNode.get("competitors")) {
                        processCompetitorStats(competitorNode, gameId, season, week);
                    }
                }
            }
        }
    }
    
    private void processCompetitorStats(JsonNode competitorNode, String gameId, int season, int week) {
        if (competitorNode.has("statistics")) {
            for (JsonNode playerStatNode : competitorNode.get("statistics")) {
                try {
                    processPlayerGameStats(playerStatNode, gameId, season, week);
                } catch (Exception e) {
                    logger.error("Error processing player stats: {}", e.getMessage());
                }
            }
        }
    }
    
    private void processPlayerGameStats(JsonNode statsNode, String gameId, int season, int week) {
        if (!statsNode.has("athlete") || !statsNode.has("stats")) {
            return;
        }
        
        String espnPlayerId = statsNode.get("athlete").get("id").asText();
        Optional<Player> playerOpt = playerRepository.findByEspnId(espnPlayerId);
        
        if (playerOpt.isEmpty()) {
            logger.warn("Player not found for ESPN ID: {}", espnPlayerId);
            return;
        }
        
        Player player = playerOpt.get();
        
        // Check if stats already exist for this game
        Optional<GameStatistics> existingStats = gameStatisticsRepository
            .findByPlayerAndSeasonAndWeek(player, season, week);
        
        GameStatistics gameStats = existingStats.orElse(new GameStatistics());
        gameStats.setPlayer(player);
        gameStats.setGameId(gameId);
        gameStats.setSeason(season);
        gameStats.setWeek(week);
        
        // Parse statistics based on player position
        JsonNode stats = statsNode.get("stats");
        parseStatsByPosition(stats, gameStats, player.getPosition());
        
        gameStatisticsRepository.save(gameStats);
        
        // Update ELO rating if this is new game data
        if (existingStats.isEmpty()) {
            updatePlayerEloFromGameStats(player, gameStats, season, week);
        }
    }
    
    private void parseStatsByPosition(JsonNode stats, GameStatistics gameStats, PlayerPosition position) {
        // This is a simplified parser - ESPN API structure can be complex
        switch (position) {
            case QB:
                parseQBStats(stats, gameStats);
                break;
            case RB:
                parseRBStats(stats, gameStats);
                break;
            case WR:
            case TE:
                parseReceivingStats(stats, gameStats);
                break;
            default:
                break;
        }
        
        // Calculate fantasy points
        BigDecimal fantasyPoints = calculateFantasyPoints(gameStats, position);
        gameStats.setFantasyPoints(fantasyPoints);
    }
    
    private void parseQBStats(JsonNode stats, GameStatistics gameStats) {
        if (stats.has("passingYards")) gameStats.setPassingYards(stats.get("passingYards").asInt());
        if (stats.has("passingTouchdowns")) gameStats.setPassingTouchdowns(stats.get("passingTouchdowns").asInt());
        if (stats.has("passingAttempts")) gameStats.setPassingAttempts(stats.get("passingAttempts").asInt());
        if (stats.has("passingCompletions")) gameStats.setPassingCompletions(stats.get("passingCompletions").asInt());
        if (stats.has("interceptions")) gameStats.setInterceptions(stats.get("interceptions").asInt());
        if (stats.has("rushingYards")) gameStats.setRushingYards(stats.get("rushingYards").asInt());
        if (stats.has("rushingTouchdowns")) gameStats.setRushingTouchdowns(stats.get("rushingTouchdowns").asInt());
    }
    
    private void parseRBStats(JsonNode stats, GameStatistics gameStats) {
        if (stats.has("rushingYards")) gameStats.setRushingYards(stats.get("rushingYards").asInt());
        if (stats.has("rushingTouchdowns")) gameStats.setRushingTouchdowns(stats.get("rushingTouchdowns").asInt());
        if (stats.has("rushingAttempts")) gameStats.setRushingAttempts(stats.get("rushingAttempts").asInt());
        if (stats.has("receptions")) gameStats.setReceptions(stats.get("receptions").asInt());
        if (stats.has("receivingYards")) gameStats.setReceivingYards(stats.get("receivingYards").asInt());
        if (stats.has("receivingTouchdowns")) gameStats.setReceivingTouchdowns(stats.get("receivingTouchdowns").asInt());
        if (stats.has("targets")) gameStats.setTargets(stats.get("targets").asInt());
    }
    
    private void parseReceivingStats(JsonNode stats, GameStatistics gameStats) {
        if (stats.has("receptions")) gameStats.setReceptions(stats.get("receptions").asInt());
        if (stats.has("receivingYards")) gameStats.setReceivingYards(stats.get("receivingYards").asInt());
        if (stats.has("receivingTouchdowns")) gameStats.setReceivingTouchdowns(stats.get("receivingTouchdowns").asInt());
        if (stats.has("targets")) gameStats.setTargets(stats.get("targets").asInt());
        if (stats.has("yardsAfterCatch")) gameStats.setYardsAfterCatch(stats.get("yardsAfterCatch").asInt());
    }
    
    private BigDecimal calculateFantasyPoints(GameStatistics stats, PlayerPosition position) {
        BigDecimal points = BigDecimal.ZERO;
        
        // Standard fantasy scoring
        switch (position) {
            case QB:
                points = points.add(new BigDecimal(stats.getPassingYards()).multiply(new BigDecimal("0.04")));
                points = points.add(new BigDecimal(stats.getPassingTouchdowns()).multiply(new BigDecimal("4")));
                points = points.add(new BigDecimal(stats.getInterceptions()).multiply(new BigDecimal("-2")));
                points = points.add(new BigDecimal(stats.getRushingYards()).multiply(new BigDecimal("0.1")));
                points = points.add(new BigDecimal(stats.getRushingTouchdowns()).multiply(new BigDecimal("6")));
                break;
                
            case RB:
                points = points.add(new BigDecimal(stats.getRushingYards()).multiply(new BigDecimal("0.1")));
                points = points.add(new BigDecimal(stats.getRushingTouchdowns()).multiply(new BigDecimal("6")));
                points = points.add(new BigDecimal(stats.getReceptions())); // PPR
                points = points.add(new BigDecimal(stats.getReceivingYards()).multiply(new BigDecimal("0.1")));
                points = points.add(new BigDecimal(stats.getReceivingTouchdowns()).multiply(new BigDecimal("6")));
                break;
                
            case WR:
            case TE:
                points = points.add(new BigDecimal(stats.getReceptions())); // PPR
                points = points.add(new BigDecimal(stats.getReceivingYards()).multiply(new BigDecimal("0.1")));
                points = points.add(new BigDecimal(stats.getReceivingTouchdowns()).multiply(new BigDecimal("6")));
                break;
                
            default:
                break;
        }
        
        return points.setScale(2, RoundingMode.HALF_UP);
    }
    
    private void updatePlayerEloFromGameStats(Player player, GameStatistics gameStats, int season, int week) {
        try {
            // Create mock opponent team and context for ELO calculation
            Team opponent = getMockOpponent();
            
            EloRatingService.GamePerformance performance = new EloRatingService.GamePerformance();
            performance.setStats(gameStats);
            performance.setOpponent(opponent);
            performance.setSeason(season);
            performance.setWeek(week);
            performance.setGameDate(LocalDate.now()); // Simplified
            
            // Create mock context
            FantasyEloCalculator.PlayerContext context = new FantasyEloCalculator.PlayerContext();
            context.setExperienceLevel(player.getExperience() != null ? player.getExperience() : 3);
            context.setOpposingDefenseRanking(16); // Average ranking
            performance.setContext(context);
            
            eloRatingService.updatePlayerElo(player, performance);
            logger.debug("Updated ELO for player: {} to {}", player.getName(), player.getCurrentEloRating());
            
        } catch (Exception e) {
            logger.error("Error updating ELO for player {}: {}", player.getName(), e.getMessage());
        }
    }
    
    private Team getMockOpponent() {
        // Simplified - return first team as mock opponent
        return teamRepository.findAll().stream().findFirst().orElse(new Team());
    }
    
    private Optional<Team> findTeamByEspnId(String espnTeamId) {
        // This would need to be implemented with a mapping table
        // For now, return empty
        return Optional.empty();
    }
    
    private void processPlayerStatsResponse(JsonNode response, Player player, int season) {
        // Implementation for processing individual player season stats
        logger.debug("Processing season stats for player: {}", player.getName());
    }
    
    private void saveTeamData(EspnDataAdapter.SimpleTeamData teamData) {
        try {
            Optional<Team> existingTeam = teamRepository.findByAbbreviation(teamData.getAbbreviation());
            Team team = existingTeam.orElse(new Team());
            
            team.setName(teamData.getDisplayName() != null ? teamData.getDisplayName() : teamData.getName());
            team.setAbbreviation(teamData.getAbbreviation());
            team.setCity(teamData.getLocation());
            
            if (teamData.getColor() != null && !teamData.getColor().isEmpty()) {
                team.setPrimaryColor("#" + teamData.getColor());
            }
            
            if (teamData.getAlternateColor() != null && !teamData.getAlternateColor().isEmpty()) {
                team.setSecondaryColor("#" + teamData.getAlternateColor());
            }
            
            if (teamData.getLogoUrl() != null && !teamData.getLogoUrl().isEmpty()) {
                team.setLogoUrl(teamData.getLogoUrl());
            }
            
            teamRepository.save(team);
            logger.debug("Processed team: {} ({})", team.getName(), team.getAbbreviation());
            
        } catch (Exception e) {
            logger.error("Error saving team data: {}", e.getMessage());
        }
    }
    
    private void savePlayerData(EspnDataAdapter.SimplePlayerData playerData) {
        try {
            Optional<Player> existingPlayer = playerRepository.findByEspnId(playerData.getEspnId());
            Player player = existingPlayer.orElse(new Player());
            
            player.setEspnId(playerData.getEspnId());
            player.setName(playerData.getDisplayName() != null ? playerData.getDisplayName() : playerData.getFullName());
            player.setPosition(playerData.getPosition());
            
            // Parse jersey number
            if (playerData.getJersey() != null && !playerData.getJersey().isEmpty()) {
                try {
                    player.setJerseyNumber(Integer.parseInt(playerData.getJersey()));
                } catch (NumberFormatException e) {
                    logger.debug("Invalid jersey number: {}", playerData.getJersey());
                }
            }
            
            // Convert height from feet to inches (if provided)
            if (playerData.getHeight() != null) {
                player.setHeightInches((int) (playerData.getHeight() * 12));
            }
            
            if (playerData.getWeight() != null) {
                player.setWeightLbs(playerData.getWeight());
            }
            
            if (playerData.getExperience() != null) {
                player.setExperience(playerData.getExperience());
            }
            
            // Initialize ELO if new player
            if (existingPlayer.isEmpty()) {
                player.setCurrentEloRating(playerData.getPosition().getDefaultEloRating());
                player.setPeakEloRating(playerData.getPosition().getDefaultEloRating());
            }
            
            // Try to find and set team (optional - may not always be available)
            if (playerData.getTeamEspnId() != null) {
                // For now, skip team assignment as it requires additional lookup
                // This can be implemented later with team ID mapping
            }
            
            playerRepository.save(player);
            logger.debug("Processed player: {} ({}) - {}", player.getName(), player.getEspnId(), player.getPosition());
            
        } catch (Exception e) {
            logger.error("Error saving player data: {}", e.getMessage());
        }
    }
    
    @Transactional
    public void addTestEloHistoryData() {
        // Add some 2023 ELO history data for testing seasonal filtering
        List<Player> players = playerRepository.findAll();
        
        if (players.isEmpty()) {
            logger.warn("No players found, cannot add test ELO history data");
            return;
        }
        
        // Take first 5 players and add some 2023 ELO history
        players.stream().limit(5).forEach(player -> {
            // Add 2023 season data with different ELO ratings
            for (int week = 1; week <= 17; week++) {
                PlayerEloHistory history = new PlayerEloHistory();
                history.setPlayer(player);
                history.setSeason(2023);
                history.setWeek(week);
                history.setGameDate(LocalDate.of(2023, 9, 1).plusWeeks(week - 1));
                
                // Create slightly different ELO ratings for 2023 (lower than current)
                BigDecimal baseElo = player.getCurrentEloRating().subtract(new BigDecimal("50"));
                BigDecimal weeklyVariation = new BigDecimal(Math.random() * 40 - 20); // ±20
                BigDecimal weekElo = baseElo.add(weeklyVariation);
                
                history.setEloRating(weekElo);
                history.setPerformanceScore(new BigDecimal(Math.random() * 100));
                
                eloHistoryRepository.save(history);
            }
            
            logger.info("Added 2023 ELO history for player: {}", player.getName());
        });
        
        logger.info("Successfully added 2023 test ELO history data");
    }
}