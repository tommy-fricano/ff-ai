package com.ffelo.api.controller;

import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.repository.PlayerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;

/**
 * Development controller for enhancing player data with realistic ELO ratings
 * Only available in dev and test profiles
 */
@RestController
@RequestMapping("/dev/enhance")
@Profile({"dev", "test"})
public class DataEnhancementController {
    
    @Autowired
    private PlayerRepository playerRepository;
    
    // Known star players for realistic high ratings
    private static final Set<String> ELITE_QBS = new HashSet<>(Arrays.asList(
        "Josh Allen", "Lamar Jackson", "Dak Prescott", "Russell Wilson", 
        "Aaron Rodgers", "Patrick Mahomes", "Joe Burrow", "Justin Herbert"
    ));
    
    private static final Set<String> ELITE_RBS = new HashSet<>(Arrays.asList(
        "Christian McCaffrey", "Derrick Henry", "Dalvin Cook", "Alvin Kamara",
        "Ezekiel Elliott", "Nick Chubb", "Jonathan Taylor", "Austin Ekeler"
    ));
    
    private static final Set<String> ELITE_WRS = new HashSet<>(Arrays.asList(
        "Davante Adams", "Tyreek Hill", "Cooper Kupp", "Stefon Diggs",
        "DeAndre Hopkins", "Mike Evans", "Keenan Allen", "DK Metcalf",
        "CeeDee Lamb", "A.J. Brown", "Ja'Marr Chase", "Justin Jefferson"
    ));
    
    private static final Set<String> ELITE_TES = new HashSet<>(Arrays.asList(
        "Travis Kelce", "Mark Andrews", "George Kittle", "Darren Waller",
        "Kyle Pitts", "T.J. Hockenson", "Dallas Goedert", "Pat Freiermuth"
    ));
    
    @PostMapping("/realistic-elos")
    public ResponseEntity<String> enhancePlayerElos() {
        List<Player> players = playerRepository.findAll();
        Random random = new Random(42); // Fixed seed for consistent results
        
        int enhanced = 0;
        
        for (Player player : players) {
            BigDecimal newElo = calculateRealisticElo(player, random);
            if (newElo.compareTo(player.getCurrentEloRating()) != 0) {
                player.setCurrentEloRating(newElo);
                // Set peak slightly higher for variety
                BigDecimal peak = newElo.add(new BigDecimal(random.nextInt(100) + 50));
                player.setPeakEloRating(peak);
                playerRepository.save(player);
                enhanced++;
            }
        }
        
        return ResponseEntity.ok(String.format("Enhanced %d players with realistic ELO ratings", enhanced));
    }
    
    private BigDecimal calculateRealisticElo(Player player, Random random) {
        PlayerPosition position = player.getPosition();
        String playerName = player.getName();
        
        // Base rating by position
        BigDecimal baseRating;
        switch (position) {
            case QB:
                baseRating = new BigDecimal("1450");
                if (ELITE_QBS.contains(playerName)) {
                    return new BigDecimal(1650 + random.nextInt(100)); // 1650-1750
                }
                break;
            case RB:
                baseRating = new BigDecimal("1480");
                if (ELITE_RBS.contains(playerName)) {
                    return new BigDecimal(1630 + random.nextInt(120)); // 1630-1750
                }
                break;
            case WR:
                baseRating = new BigDecimal("1500");
                if (ELITE_WRS.contains(playerName)) {
                    return new BigDecimal(1620 + random.nextInt(130)); // 1620-1750
                }
                break;
            case TE:
                baseRating = new BigDecimal("1420");
                if (ELITE_TES.contains(playerName)) {
                    return new BigDecimal(1600 + random.nextInt(100)); // 1600-1700
                }
                break;
            case K:
                baseRating = new BigDecimal("1350");
                break;
            case DST:
                baseRating = new BigDecimal("1380");
                break;
            default:
                baseRating = new BigDecimal("1400");
        }
        
        // Add variation based on experience and other factors
        int experienceBonus = Math.min(player.getExperience() * 15, 75); // Max 75 points for experience
        int variation = random.nextInt(200) - 100; // -100 to +100 random variation
        
        // Name-based adjustments for known good/bad players
        int nameAdjustment = getNameBasedAdjustment(playerName, position, random);
        
        BigDecimal finalRating = baseRating
            .add(new BigDecimal(experienceBonus))
            .add(new BigDecimal(variation))
            .add(new BigDecimal(nameAdjustment));
        
        // Ensure minimum and maximum bounds
        if (finalRating.compareTo(new BigDecimal("1200")) < 0) {
            finalRating = new BigDecimal("1200");
        }
        if (finalRating.compareTo(new BigDecimal("1800")) > 0) {
            finalRating = new BigDecimal("1800");
        }
        
        return finalRating;
    }
    
    private int getNameBasedAdjustment(String name, PlayerPosition position, Random random) {
        // Simple heuristics based on name patterns (mock data approach)
        int adjustment = 0;
        
        // Players with certain name patterns tend to be starters vs backups
        if (name.contains("Jr.") || name.contains("II") || name.contains("III")) {
            adjustment += 25; // Generational names often indicate established families
        }
        
        // Shorter names often indicate established players vs unknown rookies
        if (name.length() < 12) {
            adjustment += 15;
        }
        
        // Add some position-specific logic
        switch (position) {
            case QB:
                if (name.contains("Jackson") || name.contains("Allen") || name.contains("Wilson")) {
                    adjustment += 50; // Common star QB names
                }
                break;
            case WR:
                if (name.contains("Johnson") || name.contains("Brown") || name.contains("Jones")) {
                    adjustment += 30; // Common productive WR names
                }
                break;
            case RB:
                if (name.contains("Williams") || name.contains("Davis") || name.contains("Smith")) {
                    adjustment += 25; // Common RB names
                }
                break;
        }
        
        return adjustment;
    }
    
    @GetMapping("/top-players")
    public ResponseEntity<String> showTopPlayers() {
        List<Player> topPlayers = playerRepository.findTop10ByOrderByCurrentEloRatingDesc();
        
        StringBuilder result = new StringBuilder("Top 10 ELO Players:\n");
        for (int i = 0; i < topPlayers.size(); i++) {
            Player player = topPlayers.get(i);
            result.append(String.format("%d. %s (%s) - %s ELO\n", 
                i + 1, 
                player.getName(), 
                player.getPosition().name(), 
                player.getCurrentEloRating().toString()
            ));
        }
        
        return ResponseEntity.ok(result.toString());
    }
    
    @PostMapping("/inject-elite-players")
    public ResponseEntity<String> injectEliteFantasyPlayers() {
        // 2024 Top Fantasy Football Players with realistic ELO rankings
        createOrUpdatePlayer("Christian McCaffrey", PlayerPosition.RB, 1850, "CMC1");
        createOrUpdatePlayer("Josh Allen", PlayerPosition.QB, 1820, "JA17");
        createOrUpdatePlayer("Tyreek Hill", PlayerPosition.WR, 1810, "TH10");
        createOrUpdatePlayer("Austin Ekeler", PlayerPosition.RB, 1800, "AE30");
        createOrUpdatePlayer("Cooper Kupp", PlayerPosition.WR, 1795, "CK10");
        createOrUpdatePlayer("Stefon Diggs", PlayerPosition.WR, 1790, "SD14");
        createOrUpdatePlayer("Travis Kelce", PlayerPosition.TE, 1785, "TK87");
        createOrUpdatePlayer("Derrick Henry", PlayerPosition.RB, 1780, "DH22");
        createOrUpdatePlayer("Lamar Jackson", PlayerPosition.QB, 1775, "LJ8");
        createOrUpdatePlayer("Justin Jefferson", PlayerPosition.WR, 1770, "JJ18");
        createOrUpdatePlayer("Ja'Marr Chase", PlayerPosition.WR, 1765, "JC1");
        createOrUpdatePlayer("Alvin Kamara", PlayerPosition.RB, 1760, "AK41");
        createOrUpdatePlayer("Jonathan Taylor", PlayerPosition.RB, 1755, "JT28");
        createOrUpdatePlayer("Dak Prescott", PlayerPosition.QB, 1750, "DP4");
        createOrUpdatePlayer("CeeDee Lamb", PlayerPosition.WR, 1745, "CL88");
        createOrUpdatePlayer("Mike Evans", PlayerPosition.WR, 1740, "ME13");
        createOrUpdatePlayer("Patrick Mahomes", PlayerPosition.QB, 1735, "PM15");
        createOrUpdatePlayer("A.J. Brown", PlayerPosition.WR, 1730, "AB11");
        createOrUpdatePlayer("Nick Chubb", PlayerPosition.RB, 1725, "NC24");
        createOrUpdatePlayer("DK Metcalf", PlayerPosition.WR, 1720, "DM14");
        createOrUpdatePlayer("Mark Andrews", PlayerPosition.TE, 1715, "MA89");
        createOrUpdatePlayer("Joe Burrow", PlayerPosition.QB, 1710, "JB9");
        createOrUpdatePlayer("George Kittle", PlayerPosition.TE, 1705, "GK85");
        createOrUpdatePlayer("Keenan Allen", PlayerPosition.WR, 1700, "KA13");
        createOrUpdatePlayer("Tua Tagovailoa", PlayerPosition.QB, 1695, "TT1");
        
        return ResponseEntity.ok("Injected 25 elite fantasy players with proper ELO rankings reflecting 2024 fantasy football rankings");
    }
    
    private void createOrUpdatePlayer(String name, PlayerPosition position, int eloRating, String espnId) {
        Player player = playerRepository.findByName(name).orElse(null);
        
        if (player == null) {
            // Create new player
            player = new Player();
            player.setName(name);
            player.setPosition(position);
            player.setEspnId(espnId);
            player.setExperience(5); // Default experience for established players
            player.setJerseyNumber(99); // Default jersey number
            player.setHeightInches(72); // Default height
            player.setWeightLbs(200); // Default weight
        }
        
        // Set ELO ratings
        BigDecimal elo = new BigDecimal(eloRating);
        player.setCurrentEloRating(elo);
        player.setPeakEloRating(elo.add(new BigDecimal(50))); // Peak slightly higher
        
        playerRepository.save(player);
    }
}