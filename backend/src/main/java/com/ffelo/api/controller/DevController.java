package com.ffelo.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.ffelo.api.model.GameStatistics;
import com.ffelo.api.model.PlayerEloHistory;
import com.ffelo.api.repository.GameStatisticsRepository;
import com.ffelo.api.repository.PlayerEloHistoryRepository;
import com.ffelo.api.repository.PlayerRepository;
import com.ffelo.api.service.EspnApiService;
import com.ffelo.api.service.DataIngestionService;
import com.ffelo.api.service.DataUpdateScheduler;
import com.ffelo.api.service.EspnFantasyApiService;
import com.ffelo.api.service.FantasyEloService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * Development controller for testing ESPN API integration
 * Only available in dev and test profiles
 */
@RestController
@RequestMapping("/dev")
@Profile({"dev", "test"})
public class DevController {
    
    private static final Logger logger = LoggerFactory.getLogger(DevController.class);
    
    @Autowired
    private EspnApiService espnApiService;
    
    @Autowired
    private DataIngestionService dataIngestionService;
    
    @Autowired
    private DataUpdateScheduler dataUpdateScheduler;
    
    @Autowired
    private EspnFantasyApiService espnFantasyApiService;
    
    @Autowired
    private FantasyEloService fantasyEloService;
    
    @Autowired
    private PlayerRepository playerRepository;
    
    @Autowired
    private GameStatisticsRepository gameStatisticsRepository;
    
    @Autowired
    private PlayerEloHistoryRepository playerEloHistoryRepository;
    
    @GetMapping("/test-espn")
    public ResponseEntity<String> testEspnConnection() {
        return ResponseEntity.ok("ESPN API service is available for testing. Use specific endpoints below.");
    }
    
    @GetMapping("/espn/teams")
    public Mono<ResponseEntity<JsonNode>> getTeamsFromEspn() {
        return espnApiService.getTeams()
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/teams/{teamId}")
    public Mono<ResponseEntity<JsonNode>> getTeamFromEspn(@PathVariable String teamId) {
        return espnApiService.getTeamById(teamId)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/players")
    public Mono<ResponseEntity<JsonNode>> getPlayersFromEspn(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        return espnApiService.getPlayers(limit, offset)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/players/active")
    public Mono<ResponseEntity<JsonNode>> getActivePlayersFromEspn(
            @RequestParam(defaultValue = "2024") int season,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        return espnApiService.getActivePlayers(season, limit, offset)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/players/{playerId}")
    public Mono<ResponseEntity<JsonNode>> getPlayerFromEspn(@PathVariable String playerId) {
        return espnApiService.getPlayerById(playerId)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/games/{season}/{week}")
    public Mono<ResponseEntity<JsonNode>> getGamesFromEspn(
            @PathVariable int season, 
            @PathVariable int week) {
        return espnApiService.getGames(season, week)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/espn/stats/{season}/{week}")
    public Mono<ResponseEntity<JsonNode>> getWeeklyStatsFromEspn(
            @PathVariable int season, 
            @PathVariable int week) {
        return espnApiService.getWeeklyStats(season, week)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @PostMapping("/ingest/teams")
    public Mono<ResponseEntity<String>> ingestTeams() {
        return dataIngestionService.ingestTeamsFromEspn()
            .then(Mono.just(ResponseEntity.ok("Team ingestion started")))
            .onErrorReturn(ResponseEntity.internalServerError().body("Team ingestion failed"));
    }
    
    @PostMapping("/ingest/players")
    public Mono<ResponseEntity<String>> ingestPlayers(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        return dataIngestionService.ingestPlayersFromEspn(limit, offset)
            .then(Mono.just(ResponseEntity.ok("Player ingestion started for limit=" + limit + ", offset=" + offset)))
            .onErrorReturn(ResponseEntity.internalServerError().body("Player ingestion failed"));
    }
    
    @PostMapping("/ingest/stats/{season}/{week}")
    public Mono<ResponseEntity<String>> ingestWeeklyStats(
            @PathVariable int season,
            @PathVariable int week) {
        return dataIngestionService.ingestWeeklyStats(season, week)
            .then(Mono.just(ResponseEntity.ok("Stats ingestion started for season=" + season + ", week=" + week)))
            .onErrorReturn(ResponseEntity.internalServerError().body("Stats ingestion failed"));
    }
    
    @PostMapping("/scheduler/trigger-live-update")
    public ResponseEntity<String> triggerLiveUpdate() {
        dataUpdateScheduler.triggerLiveUpdate();
        return ResponseEntity.ok("Live update triggered");
    }
    
    @PostMapping("/scheduler/trigger-daily-update")
    public ResponseEntity<String> triggerDailyUpdate() {
        dataUpdateScheduler.triggerDailyUpdate();
        return ResponseEntity.ok("Daily update triggered");
    }
    
    @PostMapping("/scheduler/trigger-weekly-update")
    public ResponseEntity<String> triggerWeeklyUpdate() {
        dataUpdateScheduler.triggerWeeklyUpdate();
        return ResponseEntity.ok("Weekly update triggered");
    }
    
    @PostMapping("/add-test-2023-data")
    public ResponseEntity<String> addTest2023Data() {
        try {
            dataIngestionService.addTestEloHistoryData();
            return ResponseEntity.ok("2023 test data added successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Failed to add test data: " + e.getMessage());
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Dev controller is running");
    }
    
    // Fantasy API endpoints
    @GetMapping("/fantasy/players/{season}")
    public Mono<ResponseEntity<JsonNode>> getFantasyPlayers(
            @PathVariable int season,
            @RequestParam(defaultValue = "50") int limit) {
        return espnFantasyApiService.getFantasyPlayers(season, limit)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/fantasy/projections/{season}")
    public Mono<ResponseEntity<JsonNode>> getFantasyProjections(
            @PathVariable int season,
            @RequestParam(defaultValue = "50") int limit) {
        return espnFantasyApiService.getFantasyProjections(season, limit)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @GetMapping("/fantasy/rankings/{season}")
    public Mono<ResponseEntity<JsonNode>> getFantasyRankings(
            @PathVariable int season,
            @RequestParam(defaultValue = "1") int scoringPeriodId,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "3") int pprFormat) {
        return espnFantasyApiService.getFantasyRankings(season, scoringPeriodId, limit, pprFormat)
            .map(ResponseEntity::ok)
            .onErrorReturn(ResponseEntity.internalServerError().build());
    }
    
    @PostMapping("/fantasy/update-elo/{season}")
    public Mono<ResponseEntity<String>> updateEloFromFantasy(@PathVariable int season) {
        return fantasyEloService.updateAllPlayerEloFromFantasy(season)
            .map(result -> ResponseEntity.ok("Fantasy ELO update completed: " + result.toString()))
            .onErrorReturn(ResponseEntity.internalServerError().body("Fantasy ELO update failed"));
    }
    
    @PostMapping("/fantasy/update-player-elo/{espnId}/{season}")
    public Mono<ResponseEntity<String>> updatePlayerEloFromFantasy(
            @PathVariable String espnId, 
            @PathVariable int season) {
        return fantasyEloService.updatePlayerEloFromFantasy(espnId, season)
            .map(newElo -> ResponseEntity.ok("Player ELO updated to: " + newElo))
            .onErrorReturn(ResponseEntity.internalServerError().body("Player ELO update failed"));
    }
}