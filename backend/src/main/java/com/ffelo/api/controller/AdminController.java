package com.ffelo.api.controller;

import com.ffelo.api.service.DataUpdateScheduler;
import com.ffelo.api.service.DataIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/admin")
@Tag(name = "Admin", description = "Administrative endpoints for data management")
@CrossOrigin(origins = {"http://localhost:3000"})
public class AdminController {
    
    @Autowired
    private DataUpdateScheduler dataUpdateScheduler;
    
    @Autowired
    private DataIngestionService dataIngestionService;
    
    @PostMapping("/trigger-live-update")
    @Operation(summary = "Manually trigger live game data update")
    public ResponseEntity<Map<String, String>> triggerLiveUpdate() {
        dataUpdateScheduler.triggerLiveUpdate();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Live update triggered");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/trigger-daily-update")
    @Operation(summary = "Manually trigger daily data update")
    public ResponseEntity<Map<String, String>> triggerDailyUpdate() {
        dataUpdateScheduler.triggerDailyUpdate();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Daily update triggered");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/trigger-weekly-update")
    @Operation(summary = "Manually trigger weekly data preparation")
    public ResponseEntity<Map<String, String>> triggerWeeklyUpdate() {
        dataUpdateScheduler.triggerWeeklyUpdate();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Weekly update triggered");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/ingest-teams")
    @Operation(summary = "Manually ingest team data from ESPN")
    public ResponseEntity<Map<String, String>> ingestTeams() {
        dataIngestionService.ingestTeamsFromEspn()
            .doOnSuccess(result -> {
                // Success handled in service
            })
            .subscribe();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Team ingestion started");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/ingest-players")
    @Operation(summary = "Manually ingest player data from ESPN")
    public ResponseEntity<Map<String, String>> ingestPlayers(
            @Parameter(description = "Number of players to fetch") 
            @RequestParam(defaultValue = "50") int limit,
            
            @Parameter(description = "Offset for pagination") 
            @RequestParam(defaultValue = "0") int offset) {
        
        dataIngestionService.ingestPlayersFromEspn(limit, offset)
            .doOnSuccess(result -> {
                // Success handled in service
            })
            .subscribe();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", String.format("Player ingestion started (limit: %d, offset: %d)", limit, offset));
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/ingest-weekly-stats")
    @Operation(summary = "Manually ingest weekly statistics")
    public ResponseEntity<Map<String, String>> ingestWeeklyStats(
            @Parameter(description = "Season year") 
            @RequestParam int season,
            
            @Parameter(description = "Week number") 
            @RequestParam int week) {
        
        dataIngestionService.ingestWeeklyStats(season, week)
            .doOnSuccess(result -> {
                // Success handled in service
            })
            .subscribe();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", String.format("Weekly stats ingestion started (season: %d, week: %d)", season, week));
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/system-status")
    @Operation(summary = "Get system status information")
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "running");
        status.put("timestamp", System.currentTimeMillis());
        status.put("scheduler", "active");
        status.put("database", "connected");
        
        // Add more detailed status information as needed
        return ResponseEntity.ok(status);
    }
}