package com.ffelo.api.repository;

import com.ffelo.api.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    
    Optional<Team> findByAbbreviation(String abbreviation);
    
    Optional<Team> findByNameIgnoreCase(String name);
}