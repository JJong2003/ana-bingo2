package com.ana.bingo2.controller;

import com.ana.bingo2.dto.MissionRequestDto;
import com.ana.bingo2.entity.Mission;
import com.ana.bingo2.entity.MissionType;
import com.ana.bingo2.repository.BonusHistoryRepository;
import com.ana.bingo2.repository.MissionRepository;
import com.ana.bingo2.repository.TeamRepository;
import com.ana.bingo2.service.BingoService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final BingoService bingoService;
    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;
    private final BonusHistoryRepository bonusHistoryRepository;

    // application.yaml에 설정한 비밀번호를 불러옴
    @Value("${admin.password}")
    private String adminPassword;

    // 1. 어드민 로그인 API
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody Map<String, String> request, HttpSession session) {
        String password = request.get("password");

        if (adminPassword.equals(password)) {
            session.setAttribute("isAdmin", true); // 세션 발급
            return ResponseEntity.ok("로그인 성공");
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("비밀번호가 틀렸습니다.");
    }

    // 빙고 칸 완료/취소 토글 API
    @PostMapping("/cells/{cellId}/toggle")
    public ResponseEntity<String> toggleCellStatus(@PathVariable("cellId") Long cellId, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.toggleCellStatus(cellId);
            return ResponseEntity.ok("빙고 칸 상태가 변경되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 조 생성 API
    @PostMapping("/teams/add")
    public ResponseEntity<String> addTeams(@RequestBody Map<String, Integer> request, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        int count = request.getOrDefault("count", 0);
        if (count <= 0) return ResponseEntity.badRequest().body("생성할 조의 개수를 정확히 입력하세요.");

        bingoService.addTeams(count);
        return ResponseEntity.ok(count + "개의 조가 성공적으로 생성/추가되었습니다.");
    }

    // 조 삭제
    @DeleteMapping("/teams/{teamId}")
    public ResponseEntity<String> deleteTeam(@PathVariable("teamId") Long teamId, HttpSession session) {        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        bingoService.deleteTeam(teamId);
        return ResponseEntity.ok("조가 삭제되었습니다.");
    }

    // 빙고 미션 일괄 등록 API
    @PostMapping("/missions/bulk")
    public ResponseEntity<String> bulkAddMissions(@RequestBody List<MissionRequestDto> missions, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        // BingoController에도 쓰일 MissionRepository를 BingoService를 통해 저장
        bingoService.bulkInsertBingoMissions(missions);
        return ResponseEntity.ok(missions.size() + "개의 빙고 미션이 일괄 등록되었습니다.");
    }

    @PostMapping("/teams/{teamId}/shuffle")
    public ResponseEntity<String> shuffleTeamBoard(@PathVariable("teamId") Long teamId, HttpSession session) {        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.shuffleTeamBoard(teamId);
            return ResponseEntity.ok("해당 조의 빙고판이 새롭게 셔플 및 배포되었습니다! 🎲");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 어드민 전용: 모든 조의 빙고판 데이터를 원본 그대로 가져오는 API
    @GetMapping("/teams")
    public ResponseEntity<?> getAllTeamsForAdmin(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        List<com.ana.bingo2.entity.Team> teams = teamRepository.findAll();

        List<java.util.Map<String, Object>> result = new java.util.ArrayList<>();
        for (com.ana.bingo2.entity.Team t : teams) {
            java.util.Map<String, Object> tMap = new java.util.HashMap<>();
            tMap.put("id", t.getId());
            tMap.put("name", t.getName());
            tMap.put("bingoCount", t.getBingoCount());
            tMap.put("progressRate", t.getProgressRate());
            tMap.put("totalScore", t.getTotalScore());

            List<java.util.Map<String, Object>> cells = new java.util.ArrayList<>();
            for (com.ana.bingo2.entity.BoardCell c : t.getCells()) {
                java.util.Map<String, Object> cMap = new java.util.HashMap<>();
                cMap.put("id", c.getId());

                // 🔥 핵심 1: 어드민이니까 공개 여부 상관없이 무조건 원본 content를 꽂아줌!
                cMap.put("missionContent", c.getMission().getContent());
                cMap.put("completed", c.isCompleted());

                // 🔥 핵심 2: 프론트에서 해금 날짜를 표시할 수 있게 데이터 추가
                cMap.put("revealed", c.getMission().isRevealed());
                cMap.put("revealDate", c.getMission().getRevealDate());

                cells.add(cMap);
            }
            tMap.put("cells", cells);
            result.add(tMap);
        }

        return ResponseEntity.ok(result);
    }

    // 등록된 미션 목록 불러오기 API
    @GetMapping("/missions")
    public ResponseEntity<?> getBingoMissions(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        // BINGO 타입 미션만 가져옴
        List<Mission> missions = missionRepository.findByType(MissionType.BINGO);
        return ResponseEntity.ok(missions);
    }

    // 특정 미션 수정 API
    @PutMapping("/missions/{missionId}")
    public ResponseEntity<String> updateMission(@PathVariable("missionId") Long missionId, @RequestBody com.ana.bingo2.dto.MissionRequestDto dto, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.updateMission(missionId, dto);
            return ResponseEntity.ok("미션이 성공적으로 수정되었습니다! (모든 조의 빙고판에도 즉시 반영됨)");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // =======================================
    // 돌발 미션 관리 API
    // =======================================

    // 돌발 미션 전체 조회 (클리어한 조 목록 포함)
    @GetMapping("/sudden-missions")
    public ResponseEntity<?> getSuddenMissions(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        List<Mission> suddenMissions = missionRepository.findByType(MissionType.SUDDEN)
                .stream().filter(Mission::isActive).toList();

        List<java.util.Map<String, Object>> result = new java.util.ArrayList<>();
        for (Mission m : suddenMissions) {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", m.getId());
            map.put("content", m.getContent());
            map.put("score", m.getScore());
            map.put("openDateTime", m.getOpenDateTime());
            map.put("closeDateTime", m.getCloseDateTime());
            map.put("adminComment", m.getAdminComment());

            // 🔥 이 미션을 깬 조 목록을 장부에서 가져와서 첨부
            List<com.ana.bingo2.entity.BonusHistory> histories = bonusHistoryRepository.findByMission(m);
            List<java.util.Map<String, Object>> clearedTeams = new java.util.ArrayList<>();
            for (com.ana.bingo2.entity.BonusHistory h : histories) {
                java.util.Map<String, Object> tMap = new java.util.HashMap<>();
                tMap.put("teamId", h.getTeam().getId());
                tMap.put("teamName", h.getTeam().getName());
                clearedTeams.add(tMap);
            }
            map.put("clearedTeams", clearedTeams);
            result.add(map);
        }

        return ResponseEntity.ok(result);
    }

    @PostMapping("/sudden-missions")
    public ResponseEntity<String> addSuddenMission(@RequestBody MissionRequestDto dto, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.addSuddenMission(dto);
            return ResponseEntity.ok("돌발 미션이 등록되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/sudden-missions/{missionId}")
    public ResponseEntity<String> updateSuddenMission(@PathVariable("missionId") Long missionId, @RequestBody MissionRequestDto dto, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.updateSuddenMission(missionId, dto);
            return ResponseEntity.ok("돌발 미션이 수정되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/sudden-missions/{missionId}")
    public ResponseEntity<String> deleteSuddenMission(@PathVariable("missionId") Long missionId, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.deleteSuddenMission(missionId);
            return ResponseEntity.ok("돌발 미션이 삭제되었습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 돌발 미션 점수 부여 API
    @PostMapping("/sudden-missions/{missionId}/grant/{teamId}")
    public ResponseEntity<String> grantSuddenScore(@PathVariable("missionId") Long missionId, @PathVariable("teamId") Long teamId, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.grantSuddenMissionScore(missionId, teamId);
            return ResponseEntity.ok("해당 조에 보너스 점수가 성공적으로 부여되었습니다!");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }


    // 돌발 미션 점수 부여 취소 API (신규)
    @DeleteMapping("/sudden-missions/{missionId}/grant/{teamId}")
    public ResponseEntity<String> cancelSuddenScore(@PathVariable("missionId") Long missionId, @PathVariable("teamId") Long teamId, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");
        try {
            bingoService.cancelSuddenMissionScore(missionId, teamId);
            return ResponseEntity.ok("점수 부여가 성공적으로 취소(회수)되었습니다.");
        } catch (Exception e) { return ResponseEntity.badRequest().body(e.getMessage()); }
    }

    @PostMapping("/sudden-missions/{missionId}/close")
    public ResponseEntity<String> closeSuddenMissionEarly(@PathVariable("missionId") Long missionId, HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return ResponseEntity.status(HttpStatus.FORBIDDEN).body("권한 없음");

        try {
            bingoService.closeSuddenMissionEarly(missionId);
            return ResponseEntity.ok("미션이 즉시 마감 처리되어 참가자 화면에서 내려갔습니다.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}