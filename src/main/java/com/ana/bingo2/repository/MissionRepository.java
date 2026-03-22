package com.ana.bingo2.repository;

import com.ana.bingo2.entity.Mission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface MissionRepository extends JpaRepository<Mission, Long> {

    @Modifying
    @Query("UPDATE Mission m SET m.isRevealed = true WHERE m.isRevealed = false AND m.revealDate <= :today")
    int updateRevealedMissions(@Param("today") LocalDate today);
    List<Mission> findByType(com.ana.bingo2.entity.MissionType type);
}