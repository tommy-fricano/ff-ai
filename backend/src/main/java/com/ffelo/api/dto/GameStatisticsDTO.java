package com.ffelo.api.dto;

import java.math.BigDecimal;

public class GameStatisticsDTO {
    private Long id;
    private String gameId;
    private Integer week;
    private Integer season;
    private Integer snapsPlayed;
    private BigDecimal fantasyPoints;
    
    // QB Stats
    private Integer passingAttempts;
    private Integer passingCompletions;
    private Integer passingYards;
    private Integer passingTouchdowns;
    private Integer interceptions;
    private BigDecimal passerRating;
    private Integer airYards;
    
    // Rushing Stats
    private Integer rushingAttempts;
    private Integer rushingYards;
    private Integer rushingTouchdowns;
    private Integer goalLineCarries;
    
    // Receiving Stats
    private Integer targets;
    private Integer receptions;
    private Integer receivingYards;
    private Integer receivingTouchdowns;
    private Integer yardsAfterCatch;
    private Integer redZoneTargets;
    
    public GameStatisticsDTO() {}
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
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
}