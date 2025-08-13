package com.ffelo.api.dto;

import java.util.List;

public class PlayerDetailDTO extends PlayerDTO {
    private List<EloHistoryDTO> eloHistory;
    private List<GameStatisticsDTO> recentStats;
    private PlayerProjectionDTO projections;
    private MatchupAnalysisDTO matchupAnalysis;
    
    public PlayerDetailDTO() {}
    
    // Getters and setters
    public List<EloHistoryDTO> getEloHistory() { return eloHistory; }
    public void setEloHistory(List<EloHistoryDTO> eloHistory) { this.eloHistory = eloHistory; }
    
    public List<GameStatisticsDTO> getRecentStats() { return recentStats; }
    public void setRecentStats(List<GameStatisticsDTO> recentStats) { this.recentStats = recentStats; }
    
    public PlayerProjectionDTO getProjections() { return projections; }
    public void setProjections(PlayerProjectionDTO projections) { this.projections = projections; }
    
    public MatchupAnalysisDTO getMatchupAnalysis() { return matchupAnalysis; }
    public void setMatchupAnalysis(MatchupAnalysisDTO matchupAnalysis) { this.matchupAnalysis = matchupAnalysis; }
}