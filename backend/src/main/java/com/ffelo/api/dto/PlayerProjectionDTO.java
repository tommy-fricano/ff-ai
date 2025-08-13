package com.ffelo.api.dto;

import java.math.BigDecimal;

public class PlayerProjectionDTO {
    private BigDecimal weeklyProjection;
    private BigDecimal seasonProjection;
    private BigDecimal consistency;
    private BigDecimal breakoutPotential;
    private String projectionBasis; // "ELO", "TRENDING", "COMPOSITE"
    private BigDecimal confidenceLevel;
    
    public PlayerProjectionDTO() {}
    
    // Getters and setters
    public BigDecimal getWeeklyProjection() { return weeklyProjection; }
    public void setWeeklyProjection(BigDecimal weeklyProjection) { this.weeklyProjection = weeklyProjection; }
    
    public BigDecimal getSeasonProjection() { return seasonProjection; }
    public void setSeasonProjection(BigDecimal seasonProjection) { this.seasonProjection = seasonProjection; }
    
    public BigDecimal getConsistency() { return consistency; }
    public void setConsistency(BigDecimal consistency) { this.consistency = consistency; }
    
    public BigDecimal getBreakoutPotential() { return breakoutPotential; }
    public void setBreakoutPotential(BigDecimal breakoutPotential) { this.breakoutPotential = breakoutPotential; }
    
    public String getProjectionBasis() { return projectionBasis; }
    public void setProjectionBasis(String projectionBasis) { this.projectionBasis = projectionBasis; }
    
    public BigDecimal getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(BigDecimal confidenceLevel) { this.confidenceLevel = confidenceLevel; }
}