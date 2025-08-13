package com.ffelo.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "player_elo_history")
public class PlayerEloHistory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;
    
    @Column(name = "week", nullable = false)
    private Integer week;
    
    @Column(name = "season", nullable = false)
    private Integer season;
    
    @Column(name = "elo_rating", nullable = false, precision = 8, scale = 2)
    private BigDecimal eloRating;
    
    @Column(name = "performance_score", precision = 5, scale = 3)
    private BigDecimal performanceScore;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opponent_team_id")
    private Team opponentTeam;
    
    @Column(name = "game_date")
    private LocalDate gameDate;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    public PlayerEloHistory() {
        this.createdAt = LocalDateTime.now();
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    
    public Integer getWeek() { return week; }
    public void setWeek(Integer week) { this.week = week; }
    
    public Integer getSeason() { return season; }
    public void setSeason(Integer season) { this.season = season; }
    
    public BigDecimal getEloRating() { return eloRating; }
    public void setEloRating(BigDecimal eloRating) { this.eloRating = eloRating; }
    
    public BigDecimal getPerformanceScore() { return performanceScore; }
    public void setPerformanceScore(BigDecimal performanceScore) { this.performanceScore = performanceScore; }
    
    public Team getOpponentTeam() { return opponentTeam; }
    public void setOpponentTeam(Team opponentTeam) { this.opponentTeam = opponentTeam; }
    
    public LocalDate getGameDate() { return gameDate; }
    public void setGameDate(LocalDate gameDate) { this.gameDate = gameDate; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}