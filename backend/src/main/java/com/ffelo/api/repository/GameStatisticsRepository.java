package com.ffelo.api.repository;

import com.ffelo.api.model.GameStatistics;
import com.ffelo.api.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface GameStatisticsRepository extends JpaRepository<GameStatistics, Long> {
    
    List<GameStatistics> findByPlayerOrderBySeasonDescWeekDesc(Player player);
    
    List<GameStatistics> findByPlayerAndSeasonOrderByWeekDesc(Player player, Integer season);
    
    Optional<GameStatistics> findByPlayerAndSeasonAndWeek(Player player, Integer season, Integer week);
    
    @Query("SELECT g FROM GameStatistics g WHERE g.player = :player ORDER BY g.season DESC, g.week DESC")
    List<GameStatistics> findRecentStatsByPlayer(@Param("player") Player player);
    
    @Query("SELECT g FROM GameStatistics g WHERE g.season = :season AND g.week = :week")
    List<GameStatistics> findBySeasonAndWeek(@Param("season") Integer season, @Param("week") Integer week);
    
    @Query("SELECT g FROM GameStatistics g WHERE g.player = :player AND g.season = :season AND g.week >= :fromWeek ORDER BY g.week DESC")
    List<GameStatistics> findPlayerStatsFromWeek(@Param("player") Player player, 
                                               @Param("season") Integer season, 
                                               @Param("fromWeek") Integer fromWeek);
}