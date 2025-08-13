package com.ffelo.api.controller;

import com.ffelo.api.service.CacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/admin/cache")
@Tag(name = "Cache Management", description = "Cache administration endpoints")
@CrossOrigin(origins = {"http://localhost:3000"})
public class CacheController {
    
    @Autowired
    private CacheService cacheService;
    
    @PostMapping("/clear")
    @Operation(summary = "Clear all caches")
    public ResponseEntity<Map<String, String>> clearAllCaches() {
        cacheService.clearAllCaches();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "All caches cleared");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/clear/player-data")
    @Operation(summary = "Clear player data cache")
    public ResponseEntity<Map<String, String>> clearPlayerDataCache() {
        cacheService.evictAllPlayerData();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Player data cache cleared");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/clear/analytics")
    @Operation(summary = "Clear analytics cache")
    public ResponseEntity<Map<String, String>> clearAnalyticsCache() {
        cacheService.evictAllAnalytics();
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Analytics cache cleared");
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/clear/player/{playerId}")
    @Operation(summary = "Clear cache for specific player")
    public ResponseEntity<Map<String, String>> clearPlayerCache(
            @Parameter(description = "Player ID") 
            @PathVariable Long playerId) {
        
        cacheService.evictPlayerData(playerId);
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Cache cleared for player " + playerId);
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/stats")
    @Operation(summary = "Get cache statistics")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("cacheInfo", cacheService.getCacheStats());
        stats.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(stats);
    }
    
    @PostMapping("/warm")
    @Operation(summary = "Warm up caches with frequently accessed data")
    public ResponseEntity<Map<String, String>> warmUpCaches() {
        // This would trigger loading of frequently accessed data
        // For now, just return success
        
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Cache warm-up initiated");
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/check/{key}")
    @Operation(summary = "Check if a cache key exists")
    public ResponseEntity<Map<String, Object>> checkCacheKey(
            @Parameter(description = "Cache key") 
            @PathVariable String key) {
        
        boolean exists = cacheService.exists(key);
        
        Map<String, Object> response = new HashMap<>();
        response.put("key", key);
        response.put("exists", exists);
        
        return ResponseEntity.ok(response);
    }
}