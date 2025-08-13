package com.ffelo.api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "players")
public class Player {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "espn_id", unique = true, length = 50)
    private String espnId;
    
    @Column(name = "name", nullable = false, length = 100)
    private String name;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "position", nullable = false, length = 5)
    private PlayerPosition position;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;
    
    @Column(name = "jersey_number")
    private Integer jerseyNumber;
    
    @Column(name = "height_inches")
    private Integer heightInches;
    
    @Column(name = "weight_lbs")
    private Integer weightLbs;
    
    @Column(name = "experience")
    private Integer experience;
    
    @Column(name = "current_elo_rating", precision = 8, scale = 2)
    private BigDecimal currentEloRating;
    
    @Column(name = "peak_elo_rating", precision = 8, scale = 2)
    private BigDecimal peakEloRating;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL)
    private List<PlayerEloHistory> eloHistory;
    
    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL)
    private List<GameStatistics> gameStatistics;
    
    public Player() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.currentEloRating = new BigDecimal("1500.00");
    }
    
    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getEspnId() { return espnId; }
    public void setEspnId(String espnId) { this.espnId = espnId; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public PlayerPosition getPosition() { return position; }
    public void setPosition(PlayerPosition position) { this.position = position; }
    
    public Team getTeam() { return team; }
    public void setTeam(Team team) { this.team = team; }
    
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
    
    public List<PlayerEloHistory> getEloHistory() { return eloHistory; }
    public void setEloHistory(List<PlayerEloHistory> eloHistory) { this.eloHistory = eloHistory; }
    
    public List<GameStatistics> getGameStatistics() { return gameStatistics; }
    public void setGameStatistics(List<GameStatistics> gameStatistics) { this.gameStatistics = gameStatistics; }
}