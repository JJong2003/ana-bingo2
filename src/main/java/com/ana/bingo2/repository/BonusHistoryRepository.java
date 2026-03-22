package com.ana.bingo2.repository;

import com.ana.bingo2.entity.BonusHistory;
import com.ana.bingo2.entity.Mission;
import com.ana.bingo2.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BonusHistoryRepository extends JpaRepository<BonusHistory, Long> {

    // 특정 조가 특정 돌발 미션을 이미 클리어했는지 확인하는 검사기
    boolean existsByTeamAndMission(Team team, Mission mission);

    // 돌발 미션 내역 가져오기
    List<BonusHistory> findByMission(Mission mission);

    // 점수 취소하기 위해 만듦
    // 특정 조 + 특정 미션의 기록 찾기
    Optional<BonusHistory> findByTeamAndMission(Team team, Mission mission);

    // 특정 조의 돌발 미션으로 얻은 점수 내역 불러오기용
    List<BonusHistory> findByTeam(Team team);
}