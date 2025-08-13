package com.ffelo.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "game_statistics")
public class GameStatistics {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;
    
    @Column(name = "game_id", length = 50)
    private String gameId;
    
    @Column(name = "week")
    private Integer week;
    
    @Column(name = "season")
    private Integer season;
    
    // Universal stats
    @Column(name = "snaps_played")
    private Integer snapsPlayed = 0;
    
    @Column(name = "fantasy_points", precision = 5, scale = 2)
    private BigDecimal fantasyPoints = BigDecimal.ZERO;
    
    // QB Stats
    @Column(name = "passing_attempts")
    private Integer passingAttempts = 0;
    
    @Column(name = "passing_completions")
    private Integer passingCompletions = 0;
    
    @Column(name = "passing_yards")
    private Integer passingYards = 0;
    
    @Column(name = "passing_touchdowns")
    private Integer passingTouchdowns = 0;
    
    @Column(name = "interceptions")
    private Integer interceptions = 0;
    
    @Column(name = "passer_rating", precision = 5, scale = 2)
    private BigDecimal passerRating;
    
    @Column(name = "air_yards")
    private Integer airYards = 0;
    
    // Rushing Stats (QB, RB, WR, TE)
    @Column(name = "rushing_attempts")
    private Integer rushingAttempts = 0;
    
    @Column(name = "rushing_yards")
    private Integer rushingYards = 0;
    
    @Column(name = "rushing_touchdowns")
    private Integer rushingTouchdowns = 0;
    
    @Column(name = "goal_line_carries")
    private Integer goalLineCarries = 0;
    
    // Receiving Stats (WR, TE, RB)
    @Column(name = "targets")
    private Integer targets = 0;
    
    @Column(name = "receptions")
    private Integer receptions = 0;
    
    @Column(name = "receiving_yards")
    private Integer receivingYards = 0;
    
    @Column(name = "receiving_touchdowns")
    private Integer receivingTouchdowns = 0;
    
    @Column(name = "yards_after_catch")
    private Integer yardsAfterCatch = 0;
    
    @Column(name = "red_zone_targets")
    private Integer redZoneTargets = 0;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    public GameStatistics() {
        this.createdAt = LocalDateTime.now();
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    
    public String getGameId() { return gameId; }
    public void setGameId(String gameId) { this.gameId = gameId; }
    
    public Integer getWeek() { return week; }
    public void setWeek(Integer week) { this.week = week; }
    
    public Integer getSeason() { return season; }
    public void setSeason(Integer season) { this.season = season; }
    
    public Integer getSnapsPlayed() { return snapsPlayed; }
    public void setSnapsPlayed(Integer snapsPlayed) { this.snapsPlayed = snapsPlayed; }
    
    public BigDecimal getFantasyPoints() { return fantasyPoints; }
    public void setFantasyPoints(BigDecimal fantasyPoints) { this.fantasyPoints = fantasyPoints; }
    
    public Integer getPassingAttempts() { return passingAttempts; }
    public void setPassingAttempts(Integer passingAttempts) { this.passingAttempts = passingAttempts; }
    
    public Integer getPassingCompletions() { return passingCompletions; }
    public void setPassingCompletions(Integer passingCompletions) { this.passingCompletions = passingCompletions; }
    
    public Integer getPassingYards() { return passingYards; }
    public void setPassingYards(Integer passingYards) { this.passingYards = passingYards; }
    
    public Integer getPassingTouchdowns() { return passingTouchdowns; }
    public void setPassingTouchdowns(Integer passingTouchdowns) { this.passingTouchdowns = passingTouchdowns; }
    
    public Integer getInterceptions() { return interceptions; }
    public void setInterceptions(Integer interceptions) { this.interceptions = interceptions; }
    
    public BigDecimal getPasserRating() { return passerRating; }
    public void setPasserRating(BigDecimal passerRating) { this.passerRating = passerRating; }
    
    public Integer getAirYards() { return airYards; }
    public void setAirYards(Integer airYards) { this.airYards = airYards; }
    
    public Integer getRushingAttempts() { return rushingAttempts; }
    public void setRushingAttempts(Integer rushingAttempts) { this.rushingAttempts = rushingAttempts; }
    
    public Integer getRushingYards() { return rushingYards; }
    public void setRushingYards(Integer rushingYards) { this.rushingYards = rushingYards; }
    
    public Integer getRushingTouchdowns() { return rushingTouchdowns; }
    public void setRushingTouchdowns(Integer rushingTouchdowns) { this.rushingTouchdowns = rushingTouchdowns; }
    
    public Integer getGoalLineCarries() { return goalLineCarries; }
    public void setGoalLineCarries(Integer goalLineCarries) { this.goalLineCarries = goalLineCarries; }
    
    public Integer getTargets() { return targets; }
    public void setTargets(Integer targets) { this.targets = targets; }
    
    public Integer getReceptions() { return receptions; }
    public void setReceptions(Integer receptions) { this.receptions = receptions; }
    
    public Integer getReceivingYards() { return receivingYards; }
    public void setReceivingYards(Integer receivingYards) { this.receivingYards = receivingYards; }
    
    public Integer getReceivingTouchdowns() { return receivingTouchdowns; }
    public void setReceivingTouchdowns(Integer receivingTouchdowns) { this.receivingTouchdowns = receivingTouchdowns; }
    
    public Integer getYardsAfterCatch() { return yardsAfterCatch; }
    public void setYardsAfterCatch(Integer yardsAfterCatch) { this.yardsAfterCatch = yardsAfterCatch; }
    
    public Integer getRedZoneTargets() { return redZoneTargets; }
    public void setRedZoneTargets(Integer redZoneTargets) { this.redZoneTargets = redZoneTargets; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}