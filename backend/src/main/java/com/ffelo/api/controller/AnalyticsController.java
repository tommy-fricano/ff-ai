package com.ffelo.api.controller;

import com.ffelo.api.dto.MatchupAnalysisDTO;
import com.ffelo.api.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/analytics")
@Tag(name = "Analytics", description = "Advanced analytics and insights endpoints")
@CrossOrigin(origins = {"http://localhost:3000"})
public class AnalyticsController {
    
    @Autowired
    private AnalyticsService analyticsService;
    
    @GetMapping("/elo-distribution")
    @Operation(summary = "Get ELO rating distribution across all positions")
    public ResponseEntity<AnalyticsService.EloDistributionDTO> getEloDistribution() {
        AnalyticsService.EloDistributionDTO distribution = analyticsService.getEloDistribution();
        return ResponseEntity.ok(distribution);
    }
    
    @GetMapping("/trending-players")
    @Operation(summary = "Get players with significant ELO rating changes")
    public ResponseEntity<List<AnalyticsService.TrendingPlayerDTO>> getTrendingPlayers() {
        List<AnalyticsService.TrendingPlayerDTO> trending = analyticsService.getTrendingPlayers();
        return ResponseEntity.ok(trending);
    }
    
    @GetMapping("/matchup-analysis/{playerId}")
    @Operation(summary = "Get detailed matchup analysis for a specific player")
    public ResponseEntity<MatchupAnalysisDTO> getMatchupAnalysis(
            @Parameter(description = "Player ID") 
            @PathVariable Long playerId) {
        
        MatchupAnalysisDTO analysis = analyticsService.getMatchupAnalysis(playerId);
        
        if (analysis != null) {
            return ResponseEntity.ok(analysis);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/consistency-rankings")
    @Operation(summary = "Get players ranked by consistency score")
    public ResponseEntity<List<AnalyticsService.ConsistencyRankingDTO>> getConsistencyRankings() {
        List<AnalyticsService.ConsistencyRankingDTO> rankings = analyticsService.getConsistencyRankings();
        return ResponseEntity.ok(rankings);
    }
    
    @GetMapping("/position-analysis")
    @Operation(summary = "Get comprehensive analysis by position")
    public ResponseEntity<List<AnalyticsService.PositionAnalysisDTO>> getPositionAnalysis() {
        List<AnalyticsService.PositionAnalysisDTO> analysis = analyticsService.getPositionAnalysis();
        return ResponseEntity.ok(analysis);
    }
}