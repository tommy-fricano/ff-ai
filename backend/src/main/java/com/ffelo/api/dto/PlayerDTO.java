package com.ffelo.api.dto;

import com.ffelo.api.model.PlayerPosition;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PlayerDTO {
    private Long id;
    private String espnId;
    private String name;
    private PlayerPosition position;
    private TeamDTO team;
    private Integer jerseyNumber;
    private Integer heightInches;
    private Integer weightLbs;
    private Integer experience;
    private BigDecimal currentEloRating;
    private BigDecimal peakEloRating;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Additional calculated fields
    private BigDecimal weeklyProjection;
    private BigDecimal seasonProjection;
    private BigDecimal consistency;
    private String trend; // UP, DOWN, STABLE
    
    public PlayerDTO() {}
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getEspnId() { return espnId; }
    public void setEspnId(String espnId) { this.espnId = espnId; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public PlayerPosition getPosition() { return position; }
    public void setPosition(PlayerPosition position) { this.position = position; }
    
    public TeamDTO getTeam() { return team; }
    public void setTeam(TeamDTO team) { this.team = team; }
    
    public Integer getJerseyNumber() { return jerseyNumber; }
    public void setJerseyNumber(Integer jerseyNumber) { this.jerseyNumber = jerseyNumber; }
    
    public Integer getHeightInches() { return heightInches; }
    public void setHeightInches(Integer heightInches) { this.heightInches = heightInches; }
    
    public Integer getWeightLbs() { return weightLbs; }
    public void setWeightLbs(Integer weightLbs) { this.weightLbs = weightLbs; }
    
    public Integer getExperience() { return experience; }
    public void setExperience(Integer experience) { this.experience = experience; }
    
    public BigDecimal getCurrentEloRating() { return currentEloRating; }
    public void setCurrentEloRating(BigDecimal currentEloRating) { this.currentEloRating = currentEloRating; }
    
    public BigDecimal getPeakEloRating() { return peakEloRating; }
    public void setPeakEloRating(BigDecimal peakEloRating) { this.peakEloRating = peakEloRating; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public BigDecimal getWeeklyProjection() { return weeklyProjection; }
    public void setWeeklyProjection(BigDecimal weeklyProjection) { this.weeklyProjection = weeklyProjection; }
    
    public BigDecimal getSeasonProjection() { return seasonProjection; }
    public void setSeasonProjection(BigDecimal seasonProjection) { this.seasonProjection = seasonProjection; }
    
    public BigDecimal getConsistency() { return consistency; }
    public void setConsistency(BigDecimal consistency) { this.consistency = consistency; }
    
    public String getTrend() { return trend; }
    public void setTrend(String trend) { this.trend = trend; }
}