package com.ffelo.api.repository;

import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerPosition;
import com.ffelo.api.model.Team;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {
    
    Optional<Player> findByEspnId(String espnId);
    
    List<Player> findByPosition(PlayerPosition position);
    
    List<Player> findByTeam(Team team);
    
    @Query("SELECT p FROM Player p WHERE " +
           "(:position IS NULL OR p.position = :position) AND " +
           "(:teamId IS NULL OR p.team.id = :teamId) AND " +
           "(:minElo IS NULL OR p.currentEloRating >= :minElo) AND " +
           "(:maxElo IS NULL OR p.currentEloRating <= :maxElo) AND " +
           "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))")
    Page<Player> findPlayersWithFilters(
        @Param("position") PlayerPosition position,
        @Param("teamId") Long teamId,
        @Param("minElo") BigDecimal minElo,
        @Param("maxElo") BigDecimal maxElo,
        @Param("name") String name,
        Pageable pageable
    );
    
    @Query("SELECT p FROM Player p ORDER BY p.currentEloRating DESC")
    List<Player> findTopPlayersByElo(Pageable pageable);
    
    @Query("SELECT p FROM Player p WHERE p.position = :position ORDER BY p.currentEloRating DESC")
    List<Player> findTopPlayersByPosition(@Param("position") PlayerPosition position, Pageable pageable);
    
    @Query("SELECT COUNT(p) FROM Player p WHERE p.currentEloRating > :rating")
    long countPlayersAboveRating(@Param("rating") BigDecimal rating);
    
    @Query("SELECT AVG(p.currentEloRating) FROM Player p WHERE p.position = :position")
    BigDecimal getAverageEloByPosition(@Param("position") PlayerPosition position);
    
    List<Player> findTop10ByOrderByCurrentEloRatingDesc();
    
    Optional<Player> findByName(String name);
    
    @Query("SELECT DISTINCT p FROM Player p " +
           "LEFT JOIN PlayerEloHistory peh ON p.id = peh.player.id " +
           "WHERE (:position IS NULL OR p.position = :position) AND " +
           "(:teamId IS NULL OR p.team.id = :teamId) AND " +
           "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:season = 'alltime' OR :season = 'current' OR " +
           " (:season = '2023' AND peh.season = 2023)) " +
           "GROUP BY p.id")
    Page<Player> findPlayersWithSeasonalFilters(
        @Param("position") PlayerPosition position,
        @Param("teamId") Long teamId,
        @Param("name") String name,
        @Param("season") String season,
        Pageable pageable
    );
}