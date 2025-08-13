package com.ffelo.api.repository;

import com.ffelo.api.model.Player;
import com.ffelo.api.model.PlayerEloHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PlayerEloHistoryRepository extends JpaRepository<PlayerEloHistory, Long> {
    
    List<PlayerEloHistory> findByPlayerOrderBySeasonDescWeekDesc(Player player);
    
    List<PlayerEloHistory> findByPlayerAndSeasonOrderByWeekDesc(Player player, Integer season);
    
    List<PlayerEloHistory> findByPlayerAndSeasonOrderByWeekAsc(Player player, Integer season);
    
    List<PlayerEloHistory> findByPlayerAndSeason(Player player, Integer season);
    
    @Query("SELECT h FROM PlayerEloHistory h WHERE h.player = :player ORDER BY h.season DESC, h.week DESC")
    List<PlayerEloHistory> findRecentHistoryByPlayer(@Param("player") Player player);
    
    @Query("SELECT h FROM PlayerEloHistory h WHERE h.player = :player AND h.season = :season AND h.week >= :fromWeek ORDER BY h.week DESC")
    List<PlayerEloHistory> findPlayerHistoryFromWeek(@Param("player") Player player, 
                                                    @Param("season") Integer season, 
                                                    @Param("fromWeek") Integer fromWeek);
    
    @Query("SELECT h FROM PlayerEloHistory h WHERE h.season = :season AND h.week = :week")
    List<PlayerEloHistory> findBySeasonAndWeek(@Param("season") Integer season, @Param("week") Integer week);
}