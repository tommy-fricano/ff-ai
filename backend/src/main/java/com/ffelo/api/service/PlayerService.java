package com.ffelo.api.service;

import com.ffelo.api.dto.*;
import com.ffelo.api.model.*;
import com.ffelo.api.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.ArrayList;

@Service
public class PlayerService {
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private PlayerEloHistoryRepository eloHistoryRepository;
    
    @Autowired
    private GameStatisticsRepository gameStatisticsRepository;
    
    @Autowired
    private TeamRepository teamRepository;
    
    public Page<PlayerDTO> getPlayers(PlayerPosition position, Long teamId, 
                                     BigDecimal minElo, BigDecimal maxElo, 
                                     String name, String season, Pageable pageable) {
        
        // Use new seasonal filtering method
        Page<Player> playersPage = playerRepository.findPlayersWithSeasonalFilters(
            position, teamId, name, season, pageable);
        
        List<PlayerDTO> playerDTOs = playersPage.getContent().stream()
            .map(player -> convertToDTOWithSeason(player, season))
            .collect(Collectors.toList());
        
        // Apply ELO filtering after conversion since seasonal ELO might be different
        if (minElo != null || maxElo != null) {
            playerDTOs = playerDTOs.stream()
                .filter(player -> {
                    BigDecimal playerElo = player.getCurrentEloRating();
                    boolean passesMin = minElo == null || playerElo.compareTo(minElo) >= 0;
                    boolean passesMax = maxElo == null || playerElo.compareTo(maxElo) <= 0;
                    return passesMin && passesMax;
                })
                .collect(Collectors.toList());
        }
        
        return new PageImpl<>(playerDTOs, pageable, playersPage.getTotalElements());
    }
    
    @Cacheable(value = "playerData", key = "'detail:' + #playerId")
    public Optional<PlayerDetailDTO> getPlayerDetail(Long playerId) {
        return playerRepository.findById(playerId)
            .map(this::convertToDetailDTO);
    }
    
    @Cacheable(value = "historicalData", key = "'elo-history:' + #playerId")
    public List<EloHistoryDTO> getPlayerEloHistory(Long playerId) {
        return playerRepository.findById(playerId)
            .map(player -> eloHistoryRepository.findByPlayerOrderBySeasonDescWeekDesc(player))
            .orElse(new ArrayList<>())
            .stream()
            .map(this::convertToEloHistoryDTO)
            .collect(Collectors.toList());
    }
    
    @Cacheable(value = "projections", key = "'projection:' + #playerId")
    public Optional<PlayerProjectionDTO> getPlayerProjections(Long playerId) {
        return playerRepository.findById(playerId)
            .map(this::calculateProjections);
    }
    
    @Cacheable(value = "analytics", key = "'top-players:' + #limit")
    public List<PlayerDTO> getTopPlayersByElo(int limit) {
        return playerRepository.findTopPlayersByElo(
            Pageable.ofSize(limit))
            .stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    @Cacheable(value = "analytics", key = "'top-players-position:' + #position + ':' + #limit")
    public List<PlayerDTO> getTopPlayersByPosition(PlayerPosition position, int limit) {
        return playerRepository.findTopPlayersByPosition(position, Pageable.ofSize(limit))
            .stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
    }
    
    private PlayerDTO convertToDTO(Player player) {
        PlayerDTO dto = new PlayerDTO();
        dto.setId(player.getId());
        dto.setEspnId(player.getEspnId());
        dto.setName(player.getName());
        dto.setPosition(player.getPosition());
        dto.setJerseyNumber(player.getJerseyNumber());
        dto.setHeightInches(player.getHeightInches());
        dto.setWeightLbs(player.getWeightLbs());
        dto.setExperience(player.getExperience());
        dto.setCurrentEloRating(player.getCurrentEloRating());
        dto.setPeakEloRating(player.getPeakEloRating());
        dto.setCreatedAt(player.getCreatedAt());
        dto.setUpdatedAt(player.getUpdatedAt());
        
        if (player.getTeam() != null) {
            dto.setTeam(convertToTeamDTO(player.getTeam()));
        }
        
        // Calculate additional fields
        dto.setWeeklyProjection(calculateWeeklyProjection(player));
        dto.setSeasonProjection(calculateSeasonProjection(player));
        dto.setConsistency(calculateConsistency(player));
        dto.setTrend(calculateTrend(player));
        
        return dto;
    }
    
    private PlayerDTO convertToDTOWithSeason(Player player, String season) {
        PlayerDTO dto = new PlayerDTO();
        dto.setId(player.getId());
        dto.setEspnId(player.getEspnId());
        dto.setName(player.getName());
        dto.setPosition(player.getPosition());
        dto.setJerseyNumber(player.getJerseyNumber());
        dto.setHeightInches(player.getHeightInches());
        dto.setWeightLbs(player.getWeightLbs());
        dto.setExperience(player.getExperience());
        dto.setCreatedAt(player.getCreatedAt());
        dto.setUpdatedAt(player.getUpdatedAt());
        
        if (player.getTeam() != null) {
            dto.setTeam(convertToTeamDTO(player.getTeam()));
        }
        
        // Set ELO ratings based on season
        BigDecimal seasonalElo = getSeasonalEloRating(player, season);
        dto.setCurrentEloRating(seasonalElo);
        
        // Set peak ELO based on season context
        if ("alltime".equals(season)) {
            dto.setPeakEloRating(player.getPeakEloRating());
        } else if ("2023".equals(season)) {
            dto.setPeakEloRating(getMaxSeasonalElo(player, 2023));
        } else {
            dto.setPeakEloRating(player.getCurrentEloRating()); // Current season
        }
        
        // Calculate projections based on seasonal ELO
        dto.setWeeklyProjection(calculateWeeklyProjectionFromElo(seasonalElo));
        dto.setSeasonProjection(calculateSeasonProjectionFromElo(seasonalElo));
        dto.setConsistency(calculateConsistency(player));
        dto.setTrend(calculateTrend(player));
        
        return dto;
    }
    
    private BigDecimal getSeasonalEloRating(Player player, String season) {
        switch (season) {
            case "alltime":
                return player.getPeakEloRating();
            case "2023":
                return getMaxSeasonalElo(player, 2023);
            case "current":
            default:
                return player.getCurrentEloRating();
        }
    }
    
    private BigDecimal getMaxSeasonalElo(Player player, int seasonYear) {
        List<PlayerEloHistory> seasonHistory = eloHistoryRepository.findByPlayerAndSeason(player, seasonYear);
        return seasonHistory.stream()
            .map(PlayerEloHistory::getEloRating)
            .max(BigDecimal::compareTo)
            .orElse(player.getCurrentEloRating()); // Fallback to current if no season data
    }
    
    private BigDecimal calculateWeeklyProjectionFromElo(BigDecimal elo) {
        if (elo == null) return BigDecimal.ZERO;
        return elo.multiply(new BigDecimal("0.015")).setScale(1, RoundingMode.HALF_UP);
    }
    
    private BigDecimal calculateSeasonProjectionFromElo(BigDecimal elo) {
        BigDecimal weeklyProjection = calculateWeeklyProjectionFromElo(elo);
        return weeklyProjection.multiply(new BigDecimal("17")).setScale(1, RoundingMode.HALF_UP);
    }
    
    private PlayerDetailDTO convertToDetailDTO(Player player) {
        PlayerDetailDTO dto = new PlayerDetailDTO();
        
        // Copy basic fields
        PlayerDTO basicDto = convertToDTO(player);
        dto.setId(basicDto.getId());
        dto.setEspnId(basicDto.getEspnId());
        dto.setName(basicDto.getName());
        dto.setPosition(basicDto.getPosition());
        dto.setTeam(basicDto.getTeam());
        dto.setJerseyNumber(basicDto.getJerseyNumber());
        dto.setHeightInches(basicDto.getHeightInches());
        dto.setWeightLbs(basicDto.getWeightLbs());
        dto.setExperience(basicDto.getExperience());
        dto.setCurrentEloRating(basicDto.getCurrentEloRating());
        dto.setPeakEloRating(basicDto.getPeakEloRating());
        dto.setCreatedAt(basicDto.getCreatedAt());
        dto.setUpdatedAt(basicDto.getUpdatedAt());
        dto.setWeeklyProjection(basicDto.getWeeklyProjection());
        dto.setSeasonProjection(basicDto.getSeasonProjection());
        dto.setConsistency(basicDto.getConsistency());
        dto.setTrend(basicDto.getTrend());
        
        // Add detailed fields
        dto.setEloHistory(getPlayerEloHistory(player.getId()));
        dto.setRecentStats(getRecentGameStats(player));
        dto.setProjections(calculateProjections(player));
        dto.setMatchupAnalysis(calculateMatchupAnalysis(player));
        
        return dto;
    }
    
    private TeamDTO convertToTeamDTO(Team team) {
        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setName(team.getName());
        dto.setAbbreviation(team.getAbbreviation());
        dto.setCity(team.getCity());
        dto.setPrimaryColor(team.getPrimaryColor());
        dto.setSecondaryColor(team.getSecondaryColor());
        dto.setLogoUrl(team.getLogoUrl());
        return dto;
    }
    
    private EloHistoryDTO convertToEloHistoryDTO(PlayerEloHistory history) {
        EloHistoryDTO dto = new EloHistoryDTO();
        dto.setId(history.getId());
        dto.setWeek(history.getWeek());
        dto.setSeason(history.getSeason());
        dto.setEloRating(history.getEloRating());
        dto.setPerformanceScore(history.getPerformanceScore());
        dto.setGameDate(history.getGameDate());
        
        if (history.getOpponentTeam() != null) {
            dto.setOpponentTeam(convertToTeamDTO(history.getOpponentTeam()));
        }
        
        return dto;
    }
    
    private GameStatisticsDTO convertToGameStatsDTO(GameStatistics stats) {
        GameStatisticsDTO dto = new GameStatisticsDTO();
        dto.setId(stats.getId());
        dto.setGameId(stats.getGameId());
        dto.setWeek(stats.getWeek());
        dto.setSeason(stats.getSeason());
        dto.setSnapsPlayed(stats.getSnapsPlayed());
        dto.setFantasyPoints(stats.getFantasyPoints());
        
        // QB Stats
        dto.setPassingAttempts(stats.getPassingAttempts());
        dto.setPassingCompletions(stats.getPassingCompletions());
        dto.setPassingYards(stats.getPassingYards());
        dto.setPassingTouchdowns(stats.getPassingTouchdowns());
        dto.setInterceptions(stats.getInterceptions());
        dto.setPasserRating(stats.getPasserRating());
        dto.setAirYards(stats.getAirYards());
        
        // Rushing Stats
        dto.setRushingAttempts(stats.getRushingAttempts());
        dto.setRushingYards(stats.getRushingYards());
        dto.setRushingTouchdowns(stats.getRushingTouchdowns());
        dto.setGoalLineCarries(stats.getGoalLineCarries());
        
        // Receiving Stats
        dto.setTargets(stats.getTargets());
        dto.setReceptions(stats.getReceptions());
        dto.setReceivingYards(stats.getReceivingYards());
        dto.setReceivingTouchdowns(stats.getReceivingTouchdowns());
        dto.setYardsAfterCatch(stats.getYardsAfterCatch());
        dto.setRedZoneTargets(stats.getRedZoneTargets());
        
        return dto;
    }
    
    private List<GameStatisticsDTO> getRecentGameStats(Player player) {
        return gameStatisticsRepository.findRecentStatsByPlayer(player)
            .stream()
            .limit(5) // Last 5 games
            .map(this::convertToGameStatsDTO)
            .collect(Collectors.toList());
    }
    
    private BigDecimal calculateWeeklyProjection(Player player) {
        // Simple ELO-based projection (would be more sophisticated in production)
        if (player.getCurrentEloRating() == null) {
            return BigDecimal.ZERO;
        }
        
        return player.getCurrentEloRating()
            .multiply(new BigDecimal("0.015"))
            .setScale(1, RoundingMode.HALF_UP);
    }
    
    private BigDecimal calculateSeasonProjection(Player player) {
        BigDecimal weeklyProjection = calculateWeeklyProjection(player);
        return weeklyProjection.multiply(new BigDecimal("17")) // 17 game season
            .setScale(1, RoundingMode.HALF_UP);
    }
    
    private BigDecimal calculateConsistency(Player player) {
        // Mock consistency calculation based on ELO history variance
        List<PlayerEloHistory> history = eloHistoryRepository.findRecentHistoryByPlayer(player);
        
        if (history.size() < 3) {
            return new BigDecimal("50"); // Default middle consistency
        }
        
        // Calculate standard deviation of recent ELO ratings
        double mean = history.stream()
            .limit(8) // Last 8 games
            .mapToDouble(h -> h.getEloRating().doubleValue())
            .average()
            .orElse(1500.0);
            
        double variance = history.stream()
            .limit(8)
            .mapToDouble(h -> Math.pow(h.getEloRating().doubleValue() - mean, 2))
            .average()
            .orElse(0.0);
            
        double stdDev = Math.sqrt(variance);
        
        // Convert to consistency percentage (lower stdDev = higher consistency)
        double consistencyScore = Math.max(0, 100 - (stdDev / 2));
        return new BigDecimal(consistencyScore).setScale(0, RoundingMode.HALF_UP);
    }
    
    private String calculateTrend(Player player) {
        List<PlayerEloHistory> history = eloHistoryRepository.findRecentHistoryByPlayer(player);
        
        if (history.size() < 4) {
            return "STABLE";
        }
        
        // Compare recent 4 weeks average vs previous 4 weeks
        List<PlayerEloHistory> recent4 = history.subList(0, Math.min(4, history.size()));
        List<PlayerEloHistory> previous4 = history.subList(
            Math.min(4, history.size()), 
            Math.min(8, history.size())
        );
        
        if (previous4.isEmpty()) {
            return "STABLE";
        }
        
        double recentAvg = recent4.stream()
            .mapToDouble(h -> h.getEloRating().doubleValue())
            .average().orElse(0.0);
            
        double previousAvg = previous4.stream()
            .mapToDouble(h -> h.getEloRating().doubleValue())
            .average().orElse(0.0);
        
        double diff = recentAvg - previousAvg;
        
        if (diff > 15) return "UP";
        if (diff < -15) return "DOWN";
        return "STABLE";
    }
    
    private PlayerProjectionDTO calculateProjections(Player player) {
        PlayerProjectionDTO projection = new PlayerProjectionDTO();
        projection.setWeeklyProjection(calculateWeeklyProjection(player));
        projection.setSeasonProjection(calculateSeasonProjection(player));
        projection.setConsistency(calculateConsistency(player));
        projection.setBreakoutPotential(calculateBreakoutPotential(player));
        projection.setProjectionBasis("ELO");
        projection.setConfidenceLevel(new BigDecimal("75")); // Mock confidence
        return projection;
    }
    
    private BigDecimal calculateBreakoutPotential(Player player) {
        // Young players with rising ELO have higher breakout potential
        int age = (player.getExperience() != null) ? player.getExperience() : 5;
        String trend = calculateTrend(player);
        
        BigDecimal basePotential = new BigDecimal("25"); // Base 25%
        
        if (age <= 3) basePotential = basePotential.add(new BigDecimal("20"));
        if (age <= 2) basePotential = basePotential.add(new BigDecimal("15"));
        
        if ("UP".equals(trend)) basePotential = basePotential.add(new BigDecimal("25"));
        
        return basePotential.min(new BigDecimal("85")); // Cap at 85%
    }
    
    private MatchupAnalysisDTO calculateMatchupAnalysis(Player player) {
        // Mock matchup analysis - would integrate with real opponent data
        MatchupAnalysisDTO analysis = new MatchupAnalysisDTO();
        analysis.setDifficulty("AVERAGE");
        analysis.setProjectedFantasyPoints(calculateWeeklyProjection(player));
        analysis.setConfidenceIntervalLow(analysis.getProjectedFantasyPoints().multiply(new BigDecimal("0.7")));
        analysis.setConfidenceIntervalHigh(analysis.getProjectedFantasyPoints().multiply(new BigDecimal("1.3")));
        
        List<String> factors = new ArrayList<>();
        factors.add("ELO-based projection");
        factors.add("Recent form trending " + calculateTrend(player).toLowerCase());
        factors.add("Average matchup difficulty");
        analysis.setKeyFactors(factors);
        
        return analysis;
    }
}