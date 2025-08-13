package com.ffelo.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ffelo.api.dto.PlayerDTO;
import com.ffelo.api.dto.PlayerDetailDTO;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.service.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PlayerController.class)
class PlayerControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private PlayerService playerService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private PlayerDTO testPlayer;
    private PlayerDetailDTO testPlayerDetail;
    
    @BeforeEach
    void setUp() {
        testPlayer = new PlayerDTO();
        testPlayer.setId(1L);
        testPlayer.setName("Test Player");
        testPlayer.setPosition(PlayerPosition.QB);
        testPlayer.setCurrentEloRating(new BigDecimal("1550"));
        testPlayer.setWeeklyProjection(new BigDecimal("22.5"));
        
        testPlayerDetail = new PlayerDetailDTO();
        testPlayerDetail.setId(1L);
        testPlayerDetail.setName("Test Player");
        testPlayerDetail.setPosition(PlayerPosition.QB);
        testPlayerDetail.setCurrentEloRating(new BigDecimal("1550"));
    }
    
    @Test
    @DisplayName("GET /players - should return paginated players")
    void testGetPlayers() throws Exception {
        List<PlayerDTO> players = Arrays.asList(testPlayer);
        Page<PlayerDTO> playerPage = new PageImpl<>(players, PageRequest.of(0, 20), 1);
        
        when(playerService.getPlayers(any(), any(), any(), any(), any(), any()))
            .thenReturn(playerPage);
        
        mockMvc.perform(get("/players"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content[0].name").value("Test Player"))
            .andExpect(jsonPath("$.content[0].position").value("QB"));
    }
    
    @Test
    @DisplayName("GET /players with filters - should apply filters")
    void testGetPlayersWithFilters() throws Exception {
        List<PlayerDTO> players = Arrays.asList(testPlayer);
        Page<PlayerDTO> playerPage = new PageImpl<>(players, PageRequest.of(0, 20), 1);
        
        when(playerService.getPlayers(eq(PlayerPosition.QB), any(), any(), any(), any(), any()))
            .thenReturn(playerPage);
        
        mockMvc.perform(get("/players")
                .param("position", "QB")
                .param("minElo", "1500"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content[0].position").value("QB"));
    }
    
    @Test
    @DisplayName("GET /players/{id} - should return player detail")
    void testGetPlayerDetail() throws Exception {
        when(playerService.getPlayerDetail(1L)).thenReturn(Optional.of(testPlayerDetail));
        
        mockMvc.perform(get("/players/1"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Test Player"));
    }
    
    @Test
    @DisplayName("GET /players/{id} - should return 404 for non-existent player")
    void testGetPlayerDetail_NotFound() throws Exception {
        when(playerService.getPlayerDetail(999L)).thenReturn(Optional.empty());
        
        mockMvc.perform(get("/players/999"))
            .andExpect(status().isNotFound());
    }
    
    @Test
    @DisplayName("GET /players/top - should return top players")
    void testGetTopPlayers() throws Exception {
        List<PlayerDTO> topPlayers = Arrays.asList(testPlayer);
        
        when(playerService.getTopPlayersByElo(50)).thenReturn(topPlayers);
        
        mockMvc.perform(get("/players/top"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$[0].name").value("Test Player"));
    }
    
    @Test
    @DisplayName("GET /players/top/{position} - should return top players by position")
    void testGetTopPlayersByPosition() throws Exception {
        List<PlayerDTO> topPlayers = Arrays.asList(testPlayer);
        
        when(playerService.getTopPlayersByPosition(PlayerPosition.QB, 20)).thenReturn(topPlayers);
        
        mockMvc.perform(get("/players/top/QB"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$[0].position").value("QB"));
    }
    
    @Test
    @DisplayName("GET /players with pagination - should respect pagination parameters")
    void testGetPlayersWithPagination() throws Exception {
        List<PlayerDTO> players = Arrays.asList(testPlayer);
        Page<PlayerDTO> playerPage = new PageImpl<>(players, PageRequest.of(1, 10), 50);
        
        when(playerService.getPlayers(any(), any(), any(), any(), any(), any()))
            .thenReturn(playerPage);
        
        mockMvc.perform(get("/players")
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.number").value(1))
            .andExpect(jsonPath("$.size").value(10))
            .andExpect(jsonPath("$.totalElements").value(50));
    }
    
    @Test
    @DisplayName("GET /players with sorting - should apply sorting")
    void testGetPlayersWithSorting() throws Exception {
        List<PlayerDTO> players = Arrays.asList(testPlayer);
        Page<PlayerDTO> playerPage = new PageImpl<>(players, PageRequest.of(0, 20), 1);
        
        when(playerService.getPlayers(any(), any(), any(), any(), any(), any()))
            .thenReturn(playerPage);
        
        mockMvc.perform(get("/players")
                .param("sortBy", "name")
                .param("sortDir", "asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }
}