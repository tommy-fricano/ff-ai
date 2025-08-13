package com.ffelo.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ffelo.api.model.PlayerPosition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter service to handle ESPN API's reference-based responses
 */
@Service
public class EspnDataAdapter {
    
    private static final Logger logger = LoggerFactory.getLogger(EspnDataAdapter.class);
    
    @Autowired
    private EspnApiService espnApiService;
    
    /**
     * Process teams from ESPN API list response
     * Handles both direct data and reference resolution
     */
    public Flux<SimpleTeamData> processTeamsFromList(JsonNode teamsResponse) {
        if (!teamsResponse.has("items")) {
            return Flux.empty();
        }
        
        return Flux.fromIterable(teamsResponse.get("items"))
            .cast(JsonNode.class)
            .flatMap(this::resolveTeamData)
            .onErrorContinue((throwable, o) -> 
                logger.warn("Failed to process team: {}", throwable.getMessage()));
    }
    
    /**
     * Process players from ESPN API list response
     * Handles both direct data and reference resolution
     */
    public Flux<SimplePlayerData> processPlayersFromList(JsonNode playersResponse) {
        if (!playersResponse.has("items")) {
            return Flux.empty();
        }
        
        return Flux.fromIterable(playersResponse.get("items"))
            .cast(JsonNode.class)
            .flatMap(this::resolvePlayerData)
            .onErrorContinue((throwable, o) -> 
                logger.warn("Failed to process player: {}", throwable.getMessage()));
    }
    
    private Mono<SimpleTeamData> resolveTeamData(JsonNode teamNode) {
        if (teamNode.has("$ref")) {
            // Extract team ID from reference URL and fetch full data
            String ref = teamNode.get("$ref").asText();
            String teamId = extractTeamIdFromRef(ref);
            if (teamId != null) {
                return espnApiService.getTeamById(teamId)
                    .map(this::parseTeamData)
                    .onErrorReturn(new SimpleTeamData()); // Return empty on error
            }
        }
        
        // Try to parse as direct data
        return Mono.just(parseTeamData(teamNode));
    }
    
    private Mono<SimplePlayerData> resolvePlayerData(JsonNode playerNode) {
        if (playerNode.has("$ref")) {
            // Extract player ID from reference URL and fetch full data
            String ref = playerNode.get("$ref").asText();
            String playerId = extractPlayerIdFromRef(ref);
            if (playerId != null) {
                return espnApiService.getPlayerById(playerId)
                    .map(this::parsePlayerData)
                    .onErrorReturn(new SimplePlayerData()); // Return empty on error
            }
        }
        
        // Try to parse as direct data
        return Mono.just(parsePlayerData(playerNode));
    }
    
    private SimpleTeamData parseTeamData(JsonNode teamNode) {
        SimpleTeamData team = new SimpleTeamData();
        
        try {
            if (teamNode.has("id")) team.setEspnId(teamNode.get("id").asText());
            if (teamNode.has("displayName")) team.setDisplayName(teamNode.get("displayName").asText());
            if (teamNode.has("name")) team.setName(teamNode.get("name").asText());
            if (teamNode.has("abbreviation")) team.setAbbreviation(teamNode.get("abbreviation").asText());
            if (teamNode.has("location")) team.setLocation(teamNode.get("location").asText());
            if (teamNode.has("color")) team.setColor(teamNode.get("color").asText());
            if (teamNode.has("alternateColor")) team.setAlternateColor(teamNode.get("alternateColor").asText());
            
            // Extract logo URL if available
            if (teamNode.has("logos") && teamNode.get("logos").isArray() && teamNode.get("logos").size() > 0) {
                JsonNode logo = teamNode.get("logos").get(0);
                if (logo.has("href")) {
                    team.setLogoUrl(logo.get("href").asText());
                }
            }
        } catch (Exception e) {
            logger.warn("Error parsing team data: {}", e.getMessage());
        }
        
        return team;
    }
    
    private SimplePlayerData parsePlayerData(JsonNode playerNode) {
        SimplePlayerData player = new SimplePlayerData();
        
        try {
            if (playerNode.has("id")) player.setEspnId(playerNode.get("id").asText());
            if (playerNode.has("displayName")) player.setDisplayName(playerNode.get("displayName").asText());
            if (playerNode.has("fullName")) player.setFullName(playerNode.get("fullName").asText());
            if (playerNode.has("jersey")) player.setJersey(playerNode.get("jersey").asText());
            
            // Parse position
            if (playerNode.has("position") && playerNode.get("position").has("abbreviation")) {
                String positionStr = playerNode.get("position").get("abbreviation").asText();
                try {
                    PlayerPosition position = PlayerPosition.valueOf(positionStr);
                    player.setPosition(position);
                } catch (IllegalArgumentException e) {
                    logger.debug("Unknown position: {}", positionStr);
                }
            }
            
            // Parse team reference
            if (playerNode.has("team") && playerNode.get("team").has("$ref")) {
                String teamRef = playerNode.get("team").get("$ref").asText();
                String teamId = extractTeamIdFromRef(teamRef);
                player.setTeamEspnId(teamId);
            }
            
            // Parse physical attributes
            if (playerNode.has("height")) {
                player.setHeight(playerNode.get("height").asDouble());
            }
            if (playerNode.has("weight")) {
                player.setWeight(playerNode.get("weight").asInt());
            }
            
            // Parse experience
            if (playerNode.has("experience") && playerNode.get("experience").has("years")) {
                player.setExperience(playerNode.get("experience").get("years").asInt());
            }
            
            // Check if player is active
            if (playerNode.has("status") && playerNode.get("status").has("type")) {
                String statusType = playerNode.get("status").get("type").asText();
                player.setActive(!"inactive".equalsIgnoreCase(statusType));
            } else {
                player.setActive(true); // Default to active
            }
            
        } catch (Exception e) {
            logger.warn("Error parsing player data: {}", e.getMessage());
        }
        
        return player;
    }
    
    private String extractTeamIdFromRef(String ref) {
        if (ref == null || ref.isEmpty()) return null;
        
        try {
            // Extract team ID from URL like: ".../teams/22?lang=..."
            String[] parts = ref.split("/teams/");
            if (parts.length > 1) {
                String idPart = parts[1].split("\\?")[0]; // Remove query parameters
                return idPart;
            }
        } catch (Exception e) {
            logger.warn("Failed to extract team ID from ref: {}", ref);
        }
        
        return null;
    }
    
    private String extractPlayerIdFromRef(String ref) {
        if (ref == null || ref.isEmpty()) return null;
        
        try {
            // Extract player ID from URL like: ".../athletes/4246273?lang=..."
            String[] parts = ref.split("/athletes/");
            if (parts.length > 1) {
                String idPart = parts[1].split("\\?")[0]; // Remove query parameters
                return idPart;
            }
        } catch (Exception e) {
            logger.warn("Failed to extract player ID from ref: {}", ref);
        }
        
        return null;
    }
    
    // Simple data classes for parsed ESPN data
    public static class SimpleTeamData {
        private String espnId;
        private String displayName;
        private String name;
        private String abbreviation;
        private String location;
        private String color;
        private String alternateColor;
        private String logoUrl;
        
        // Getters and setters
        public String getEspnId() { return espnId; }
        public void setEspnId(String espnId) { this.espnId = espnId; }
        
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        
        public String getAbbreviation() { return abbreviation; }
        public void setAbbreviation(String abbreviation) { this.abbreviation = abbreviation; }
        
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
        
        public String getAlternateColor() { return alternateColor; }
        public void setAlternateColor(String alternateColor) { this.alternateColor = alternateColor; }
        
        public String getLogoUrl() { return logoUrl; }
        public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
        
        public boolean hasValidData() {
            return abbreviation != null && !abbreviation.isEmpty() && 
                   displayName != null && !displayName.isEmpty();
        }
    }
    
    public static class SimplePlayerData {
        private String espnId;
        private String displayName;
        private String fullName;
        private String jersey;
        private PlayerPosition position;
        private String teamEspnId;
        private Double height;
        private Integer weight;
        private Integer experience;
        private Boolean active = true;
        
        // Getters and setters
        public String getEspnId() { return espnId; }
        public void setEspnId(String espnId) { this.espnId = espnId; }
        
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        
        public String getJersey() { return jersey; }
        public void setJersey(String jersey) { this.jersey = jersey; }
        
        public PlayerPosition getPosition() { return position; }
        public void setPosition(PlayerPosition position) { this.position = position; }
        
        public String getTeamEspnId() { return teamEspnId; }
        public void setTeamEspnId(String teamEspnId) { this.teamEspnId = teamEspnId; }
        
        public Double getHeight() { return height; }
        public void setHeight(Double height) { this.height = height; }
        
        public Integer getWeight() { return weight; }
        public void setWeight(Integer weight) { this.weight = weight; }
        
        public Integer getExperience() { return experience; }
        public void setExperience(Integer experience) { this.experience = experience; }
        
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
        
        public boolean hasValidData() {
            return espnId != null && !espnId.isEmpty() && 
                   displayName != null && !displayName.isEmpty() &&
                   position != null && active != null && active;
        }
    }
}