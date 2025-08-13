package com.ffelo.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class EloHistoryDTO {
    private Long id;
    private Integer week;
    private Integer season;
    private BigDecimal eloRating;
    private BigDecimal performanceScore;
    private TeamDTO opponentTeam;
    private LocalDate gameDate;
    
    public EloHistoryDTO() {}
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Integer getWeek() { return week; }
    public void setWeek(Integer week) { this.week = week; }
    
    public Integer getSeason() { return season; }
    public void setSeason(Integer season) { this.season = season; }
    
    public BigDecimal getEloRating() { return eloRating; }
    public void setEloRating(BigDecimal eloRating) { this.eloRating = eloRating; }
    
    public BigDecimal getPerformanceScore() { return performanceScore; }
    public void setPerformanceScore(BigDecimal performanceScore) { this.performanceScore = performanceScore; }
    
    public TeamDTO getOpponentTeam() { return opponentTeam; }
    public void setOpponentTeam(TeamDTO opponentTeam) { this.opponentTeam = opponentTeam; }
    
    public LocalDate getGameDate() { return gameDate; }
    public void setGameDate(LocalDate gameDate) { this.gameDate = gameDate; }
}