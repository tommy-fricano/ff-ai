package com.ffelo.api.service;

import com.ffelo.api.dto.PlayerDTO;
import com.ffelo.api.dto.PlayerDetailDTO;
import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.model.Team;
import com.ffelo.api.repository.PlayerRepository;
import com.ffelo.api.repository.PlayerEloHistoryRepository;
import com.ffelo.api.repository.GameStatisticsRepository;
import com.ffelo.api.repository.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerServiceTest {
    
    @Mock
    private PlayerRepository playerRepository;
    
    @Mock
    private PlayerEloHistoryRepository eloHistoryRepository;
    
    @Mock
    private GameStatisticsRepository gameStatisticsRepository;
    
    @Mock
    private TeamRepository teamRepository;
    
    @InjectMocks
    private PlayerService playerService;
    
    private Player testPlayer;
    private Team testTeam;
    
    @BeforeEach
    void setUp() {
        testTeam = new Team();
        testTeam.setId(1L);
        testTeam.setName("Test Team");
        testTeam.setAbbreviation("TT");
        testTeam.setCity("Test City");
        
        testPlayer = new Player();
        testPlayer.setId(1L);
        testPlayer.setName("Test Player");
        testPlayer.setPosition(PlayerPosition.QB);
        testPlayer.setTeam(testTeam);
        testPlayer.setCurrentEloRating(new BigDecimal("1550"));
        testPlayer.setPeakEloRating(new BigDecimal("1580"));
        testPlayer.setExperience(3);
    }
    
    @Test
    @DisplayName("Get players with filters - should return filtered results")
    void testGetPlayers() {
        List<Player> players = Arrays.asList(testPlayer);
        Page<Player> playerPage = new PageImpl<>(players, PageRequest.of(0, 20), 1);
        
        when(playerRepository.findPlayersWithFilters(any(), any(), any(), any(), any(), any()))
            .thenReturn(playerPage);
        
        Page<PlayerDTO> result = playerService.getPlayers(
            PlayerPosition.QB, 1L, new BigDecimal("1500"), new BigDecimal("1600"), 
            "Test", PageRequest.of(0, 20)
        );
        
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Test Player", result.getContent().get(0).getName());
        assertEquals(PlayerPosition.QB, result.getContent().get(0).getPosition());
    }
    
    @Test
    @DisplayName("Get player detail - should return detailed player info")
    void testGetPlayerDetail() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(testPlayer));
        when(eloHistoryRepository.findByPlayerOrderBySeasonDescWeekDesc(any())).thenReturn(Arrays.asList());
        when(gameStatisticsRepository.findRecentStatsByPlayer(any())).thenReturn(Arrays.asList());
        
        Optional<PlayerDetailDTO> result = playerService.getPlayerDetail(1L);
        
        assertTrue(result.isPresent());
        assertEquals("Test Player", result.get().getName());
        assertEquals(PlayerPosition.QB, result.get().getPosition());
        assertNotNull(result.get().getProjections());
    }
    
    @Test
    @DisplayName("Get player detail - should return empty for non-existent player")
    void testGetPlayerDetail_NotFound() {
        when(playerRepository.findById(999L)).thenReturn(Optional.empty());
        
        Optional<PlayerDetailDTO> result = playerService.getPlayerDetail(999L);
        
        assertFalse(result.isPresent());
    }
    
    @Test
    @DisplayName("Get top players by ELO - should return sorted list")
    void testGetTopPlayersByElo() {
        List<Player> players = Arrays.asList(testPlayer);
        
        when(playerRepository.findTopPlayersByElo(any(Pageable.class))).thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByElo(50);
        
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Test Player", result.get(0).getName());
    }
    
    @Test
    @DisplayName("Get top players by position - should return position-filtered results")
    void testGetTopPlayersByPosition() {
        List<Player> players = Arrays.asList(testPlayer);
        
        when(playerRepository.findTopPlayersByPosition(eq(PlayerPosition.QB), any(Pageable.class)))
            .thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByPosition(PlayerPosition.QB, 20);
        
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(PlayerPosition.QB, result.get(0).getPosition());
    }
    
    @Test
    @DisplayName("Convert to DTO - should map all fields correctly")
    void testConvertToDTO() {
        // Use reflection or make convertToDTO public for testing
        // For now, test through public methods
        List<Player> players = Arrays.asList(testPlayer);
        when(playerRepository.findTopPlayersByElo(any(Pageable.class))).thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByElo(1);
        PlayerDTO dto = result.get(0);
        
        assertEquals(testPlayer.getId(), dto.getId());
        assertEquals(testPlayer.getName(), dto.getName());
        assertEquals(testPlayer.getPosition(), dto.getPosition());
        assertEquals(testPlayer.getCurrentEloRating(), dto.getCurrentEloRating());
        assertEquals(testPlayer.getPeakEloRating(), dto.getPeakEloRating());
        assertEquals(testPlayer.getExperience(), dto.getExperience());
        
        // Test team mapping
        assertNotNull(dto.getTeam());
        assertEquals(testTeam.getName(), dto.getTeam().getName());
        assertEquals(testTeam.getAbbreviation(), dto.getTeam().getAbbreviation());
    }
    
    @Test
    @DisplayName("Calculate weekly projection - should return reasonable projection")
    void testWeeklyProjectionCalculation() {
        List<Player> players = Arrays.asList(testPlayer);
        when(playerRepository.findTopPlayersByElo(any(Pageable.class))).thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByElo(1);
        PlayerDTO dto = result.get(0);
        
        assertNotNull(dto.getWeeklyProjection());
        assertTrue(dto.getWeeklyProjection().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(dto.getWeeklyProjection().compareTo(new BigDecimal("50")) < 0); // Reasonable upper bound
    }
    
    @Test
    @DisplayName("Calculate season projection - should be multiple of weekly")
    void testSeasonProjectionCalculation() {
        List<Player> players = Arrays.asList(testPlayer);
        when(playerRepository.findTopPlayersByElo(any(Pageable.class))).thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByElo(1);
        PlayerDTO dto = result.get(0);
        
        assertNotNull(dto.getSeasonProjection());
        assertNotNull(dto.getWeeklyProjection());
        
        // Season projection should be roughly 17x weekly projection
        BigDecimal expectedSeason = dto.getWeeklyProjection().multiply(new BigDecimal("17"));
        assertEquals(0, expectedSeason.compareTo(dto.getSeasonProjection()));
    }
    
    @Test
    @DisplayName("Calculate consistency - should return percentage")
    void testConsistencyCalculation() {
        when(eloHistoryRepository.findRecentHistoryByPlayer(testPlayer)).thenReturn(Arrays.asList());
        
        List<Player> players = Arrays.asList(testPlayer);
        when(playerRepository.findTopPlayersByElo(any(Pageable.class))).thenReturn(players);
        
        List<PlayerDTO> result = playerService.getTopPlayersByElo(1);
        PlayerDTO dto = result.get(0);
        
        assertNotNull(dto.getConsistency());
        assertTrue(dto.getConsistency().compareTo(BigDecimal.ZERO) >= 0);
        assertTrue(dto.getConsistency().compareTo(new BigDecimal("100")) <= 0);
    }
}