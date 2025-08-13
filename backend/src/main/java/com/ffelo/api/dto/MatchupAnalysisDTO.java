package com.ffelo.api.dto;

import java.math.BigDecimal;
import java.util.List;

public class MatchupAnalysisDTO {
    private String difficulty; // "EASY", "AVERAGE", "HARD"
    private BigDecimal projectedFantasyPoints;
    private BigDecimal confidenceIntervalLow;
    private BigDecimal confidenceIntervalHigh;
    private List<String> keyFactors;
    private TeamDTO opponent;
    private String weatherCondition;
    private String venue;
    private Boolean isPrimeTime;
    
    public MatchupAnalysisDTO() {}
    
    // Getters and setters
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    
    public BigDecimal getProjectedFantasyPoints() { return projectedFantasyPoints; }
    public void setProjectedFantasyPoints(BigDecimal projectedFantasyPoints) { this.projectedFantasyPoints = projectedFantasyPoints; }
    
    public BigDecimal getConfidenceIntervalLow() { return confidenceIntervalLow; }
    public void setConfidenceIntervalLow(BigDecimal confidenceIntervalLow) { this.confidenceIntervalLow = confidenceIntervalLow; }
    
    public BigDecimal getConfidenceIntervalHigh() { return confidenceIntervalHigh; }
    public void setConfidenceIntervalHigh(BigDecimal confidenceIntervalHigh) { this.confidenceIntervalHigh = confidenceIntervalHigh; }
    
    public List<String> getKeyFactors() { return keyFactors; }
    public void setKeyFactors(List<String> keyFactors) { this.keyFactors = keyFactors; }
    
    public TeamDTO getOpponent() { return opponent; }
    public void setOpponent(TeamDTO opponent) { this.opponent = opponent; }
    
    public String getWeatherCondition() { return weatherCondition; }
    public void setWeatherCondition(String weatherCondition) { this.weatherCondition = weatherCondition; }
    
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    
    public Boolean getIsPrimeTime() { return isPrimeTime; }
    public void setIsPrimeTime(Boolean isPrimeTime) { this.isPrimeTime = isPrimeTime; }
}