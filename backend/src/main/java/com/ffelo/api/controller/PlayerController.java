package com.ffelo.api.controller;

import com.ffelo.api.dto.*;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.service.PlayerService;
import com.ffelo.api.service.PlayerAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/players")
@Tag(name = "Players", description = "Player management and analytics endpoints")
@CrossOrigin(origins = {"http://localhost:3000"}) // Allow frontend access
public class PlayerController {
    
    @Autowired
    private PlayerService playerService;
    
    @Autowired
    private PlayerAnalyticsService playerAnalyticsService;
    
    @GetMapping
    @Operation(summary = "Get players with filtering and pagination")
    public ResponseEntity<Page<PlayerDTO>> getPlayers(
            @Parameter(description = "Page number (0-based)") 
            @RequestParam(defaultValue = "0") int page,
            
            @Parameter(description = "Page size") 
            @RequestParam(defaultValue = "20") int size,
            
            @Parameter(description = "Player position filter") 
            @RequestParam(required = false) PlayerPosition position,
            
            @Parameter(description = "Team ID filter") 
            @RequestParam(required = false) Long teamId,
            
            @Parameter(description = "Minimum ELO rating") 
            @RequestParam(required = false) BigDecimal minElo,
            
            @Parameter(description = "Maximum ELO rating") 
            @RequestParam(required = false) BigDecimal maxElo,
            
            @Parameter(description = "Player name search") 
            @RequestParam(required = false) String name,
            
            @Parameter(description = "Season filter (current, 2023, or alltime)") 
            @RequestParam(defaultValue = "current") String season,
            
            @Parameter(description = "Sort field") 
            @RequestParam(defaultValue = "currentEloRating") String sortBy,
            
            @Parameter(description = "Sort direction") 
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? 
            Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        
        Page<PlayerDTO> players = playerService.getPlayers(
            position, teamId, minElo, maxElo, name, season, pageable);
            
        return ResponseEntity.ok(players);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get detailed player information")
    public ResponseEntity<PlayerDetailDTO> getPlayerDetail(
            @Parameter(description = "Player ID") 
            @PathVariable Long id) {
        
        return playerService.getPlayerDetail(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/{id}/elo-history")
    @Operation(summary = "Get player's ELO rating history")
    public ResponseEntity<List<EloHistoryDTO>> getPlayerEloHistory(
            @Parameter(description = "Player ID") 
            @PathVariable Long id) {
        
        List<EloHistoryDTO> history = playerService.getPlayerEloHistory(id);
        return ResponseEntity.ok(history);
    }
    
    @GetMapping("/{id}/projections")
    @Operation(summary = "Get player's fantasy projections")
    public ResponseEntity<PlayerProjectionDTO> getPlayerProjections(
            @Parameter(description = "Player ID") 
            @PathVariable Long id) {
        
        return playerService.getPlayerProjections(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/top")
    @Operation(summary = "Get top players by ELO rating")
    public ResponseEntity<List<PlayerDTO>> getTopPlayersByElo(
            @Parameter(description = "Number of players to return") 
            @RequestParam(defaultValue = "50") int limit) {
        
        List<PlayerDTO> topPlayers = playerService.getTopPlayersByElo(limit);
        return ResponseEntity.ok(topPlayers);
    }
    
    @GetMapping("/top/{position}")
    @Operation(summary = "Get top players by position")
    public ResponseEntity<List<PlayerDTO>> getTopPlayersByPosition(
            @Parameter(description = "Player position") 
            @PathVariable PlayerPosition position,
            
            @Parameter(description = "Number of players to return") 
            @RequestParam(defaultValue = "20") int limit) {
        
        List<PlayerDTO> topPlayers = playerService.getTopPlayersByPosition(position, limit);
        return ResponseEntity.ok(topPlayers);
    }
    
    @GetMapping("/analytics/{espnId}")
    @Operation(summary = "Get comprehensive player analytics data")
    public ResponseEntity<PlayerAnalyticsService.PlayerAnalyticsDTO> getPlayerAnalytics(
            @Parameter(description = "Player ESPN ID") 
            @PathVariable String espnId,
            
            @Parameter(description = "Season year") 
            @RequestParam(defaultValue = "2024") int season) {
        
        PlayerAnalyticsService.PlayerAnalyticsDTO analytics = playerAnalyticsService.getPlayerAnalytics(espnId, season);
        
        if (analytics == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(analytics);
    }
}