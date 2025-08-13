package com.ffelo.api.controller;

import com.ffelo.api.dto.TeamDTO;
import com.ffelo.api.model.Team;
import com.ffelo.api.repository.TeamRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/teams")
@Tag(name = "Teams", description = "NFL team information endpoints")
@CrossOrigin(origins = {"http://localhost:3000"})
public class TeamController {
    
    @Autowired
    private TeamRepository teamRepository;
    
    @GetMapping
    @Operation(summary = "Get all NFL teams")
    public ResponseEntity<List<TeamDTO>> getAllTeams() {
        List<Team> teams = teamRepository.findAll();
        
        List<TeamDTO> teamDTOs = teams.stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
            
        return ResponseEntity.ok(teamDTOs);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get team by ID")
    public ResponseEntity<TeamDTO> getTeamById(@PathVariable Long id) {
        return teamRepository.findById(id)
            .map(this::convertToDTO)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/abbreviation/{abbreviation}")
    @Operation(summary = "Get team by abbreviation")
    public ResponseEntity<TeamDTO> getTeamByAbbreviation(@PathVariable String abbreviation) {
        return teamRepository.findByAbbreviation(abbreviation)
            .map(this::convertToDTO)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    private TeamDTO convertToDTO(Team team) {
        TeamDTO dto = new TeamDTO();
        dto.setId(team.getId());
        dto.setName(team.getName());
        dto.setAbbreviation(team.getAbbreviation());
        dto.setCity(team.getCity());
        dto.setPrimaryColor(team.getPrimaryColor());
        dto.setSecondaryColor(team.getSecondaryColor());
        dto.setLogoUrl(team.getLogoUrl());
        return dto;
    }
}