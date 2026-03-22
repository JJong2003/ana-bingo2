package com.ana.bingo2.controller;

import com.ana.bingo2.dto.CellDto;
import com.ana.bingo2.dto.TeamDto;
import com.ana.bingo2.entity.Mission;
import com.ana.bingo2.entity.MissionType;
import com.ana.bingo2.entity.Team;
import com.ana.bingo2.repository.BonusHistoryRepository;
import com.ana.bingo2.repository.MissionRepository;
import com.ana.bingo2.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BingoController {

    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;
    private final BonusHistoryRepository bonusHistoryRepository;

    // 일반 유저용 조 전체 조회 (미공개 미션은 '?' 처리됨)
    @GetMapping("/teams")
    public ResponseEntity<?> getAllTeams() {
        List<Team> teams = teamRepository.findAll();
        List<java.util.Map<String, Object>> result = new java.util.ArrayList<>();

        for (Team team : teams) {
            java.util.Map<String, Object> tMap = new java.util.HashMap<>();
            tMap.put("id", team.getId());
            tMap.put("name", team.getName());
            tMap.put("bingoCount", team.getBingoCount());
            tMap.put("progressRate", team.getProgressRate());

            // 핵심: 돌발 점수와 빙고 점수 분리 계산
            int suddenScore = bonusHistoryRepository.findByTeam(team).stream()
                    .mapToInt(com.ana.bingo2.entity.BonusHistory::getScore).sum();
            int totalScore = team.getTotalScore();
            int bingoScore = totalScore - suddenScore; // 총점 - 돌발점수 = 순수 빙고점수

            tMap.put("totalScore", totalScore);
            tMap.put("bingoScore", bingoScore);
            tMap.put("suddenScore", suddenScore);

            List<java.util.Map<String, Object>> cells = new java.util.ArrayList<>();
            for (com.ana.bingo2.entity.BoardCell cell : team.getCells()) {
                java.util.Map<String, Object> cMap = new java.util.HashMap<>();
                cMap.put("id", cell.getId());
                cMap.put("positionIndex", cell.getPositionIndex());
                cMap.put("completed", cell.isCompleted());

                if (cell.getMission().isRevealed()) {
                    cMap.put("missionContent", cell.getMission().getContent());
                } else {
                    cMap.put("missionContent", "🔒 미공개");
                }
                cells.add(cMap);
            }
            tMap.put("cells", cells);
            result.add(tMap);
        }

        return ResponseEntity.ok(result);
    }

    // 일반 유저용 활성화된 돌발 미션 조회
    @GetMapping("/sudden-missions")
    public ResponseEntity<?> getPublicSuddenMissions() {
        LocalDateTime now = LocalDateTime.now();

        // 삭제(비활성화)되지 않은 돌발 미션들만 가져옴
        List<Mission> missions = missionRepository.findByType(MissionType.SUDDEN)
                .stream().filter(Mission::isActive).toList();

        List<java.util.Map<String, Object>> result = new java.util.ArrayList<>();

        for (Mission m : missions) {
            // 핵심: 현재 시간이 오픈 시간과 마감 시간 사이에 있을 때만 보여줌! (타임어택)
            if (m.getOpenDateTime() != null && m.getCloseDateTime() != null) {
                if (now.isBefore(m.getOpenDateTime())) {
                    continue; // 시간이 안 맞으면 스킵!
                }
            }

            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", m.getId());
            map.put("content", m.getContent());
            map.put("score", m.getScore());
            map.put("adminComment", m.getAdminComment());
            map.put("closeDateTime", m.getCloseDateTime()); // 마감 시간 타이머용

            // 이 미션을 클리어한 조 이름 목록만 뽑아서 전달
            List<String> clearedTeams = bonusHistoryRepository.findByMission(m)
                    .stream().map(h -> h.getTeam().getName()).toList();
            map.put("clearedTeams", clearedTeams);

            result.add(map);
        }

        return ResponseEntity.ok(result);
    }
}