package com.ana.bingo2.service;

import com.ana.bingo2.dto.MissionRequestDto;
import com.ana.bingo2.entity.*;
import com.ana.bingo2.repository.BoardCellRepository;
import com.ana.bingo2.repository.BonusHistoryRepository;
import com.ana.bingo2.repository.MissionRepository;
import com.ana.bingo2.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BingoService {

    private final BoardCellRepository boardCellRepository;
    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;
    private final BonusHistoryRepository bonusHistoryRepository;

    // 빙고 칸 상태 변경 (어드민이 클릭했을 때 호출됨)
    @Transactional
    public void toggleCellStatus(Long cellId) {
        // 1) 해당 칸을 DB에서 찾아옴
        BoardCell cell = boardCellRepository.findById(cellId)
                .orElseThrow(() -> new IllegalArgumentException("해당 빙고 칸이 존재하지 않습니다. ID: " + cellId));

        // 2) 상태 반전 (완료 ↔ 미완료)
        cell.setCompleted(!cell.isCompleted());

        // 3) 상태가 바뀌었으니, 이 조의 전체 빙고 개수와 진행률을 다시 계산함
        updateTeamBingoStatus(cell.getTeam());
    }

    // 조의 빙고 달성 줄 개수와 진행률(%), 합산점수를 계산해서 업데이트하는 로직
    private void updateTeamBingoStatus(Team team) {
        // 1) 이 조의 전체 25개 칸을 인덱스(0~24) 순서대로 정렬해서 가져옴
        List<BoardCell> cells = team.getCells();
        cells.sort(Comparator.comparingInt(BoardCell::getPositionIndex));

        // 계산을 편하게 하기 위해 boolean 배열로 변환
        boolean[] board = new boolean[25];
        int completedCount = 0;

        // 💡 변수명 변경: 빙고판 내에서 얻은 순수 점수
        int boardScore = 0;

        for (int i = 0; i < 25; i++) {
            board[i] = cells.get(i).isCompleted();
            if (board[i]) {
                completedCount++;
                boardScore += cells.get(i).getMission().getScore();
            }
        }

        // 2) 전체 진행률 계산 (완료한 칸 수 / 25 * 100)
        int progressRate = (int) Math.round((double) completedCount / 25.0 * 100);
        team.setProgressRate(progressRate);

        // 3) 12줄 빙고 완성 검사
        int bingoCount = 0;

        // 가로/세로 5줄 검사
        for (int i = 0; i < 5; i++) {
            // 가로
            if (board[i * 5] && board[i * 5 + 1] && board[i * 5 + 2] && board[i * 5 + 3] && board[i * 5 + 4]) {
                bingoCount++;
            }
            //세로
            if (board[i] && board[i + 5] && board[i + 10] && board[i + 15] && board[i + 20]) {
                bingoCount++;
            }
        }


        // 대각선 2줄 검사
        if (board[0] && board[6] && board[12] && board[18] && board[24]) {
            bingoCount++; // ↘ 방향
        }
        if (board[4] && board[8] && board[12] && board[16] && board[20]) {
            bingoCount++; // ↙ 방향
        }

        // 4) 계산된 빙고 줄 개수 업데이트
        team.setBingoCount(bingoCount);

        // 5) 빙고 보너스 점수 계산 (1빙고 20점, 3빙고 추가 30점)
        int bonusScore = 0;
        if (bingoCount >= 1) {bonusScore += 20;}
        if (bingoCount >= 3) {bonusScore += 30;}

        // 6) 장부에서 돌발 미션 점수 총합 긁어오기
        int suddenScore = 0;
        if (bonusHistoryRepository != null) {
            suddenScore = bonusHistoryRepository.findByTeam(team).stream()
                    .mapToInt(com.ana.bingo2.entity.BonusHistory::getScore).sum();
        }

        // 💡 최종 총점 업데이트: 빙고판 칸 점수 + 빙고 줄 보너스 + 돌발 미션 점수
        team.setTotalScore(boardScore + bonusScore + suddenScore);
    }

    // 조(Team) 동적 생성 로직 (원하는 개수만큼 이어서 생성)
    @Transactional
    public void addTeams(int count) {
        // 현재 DB에 몇 개의 조가 있는지 확인 (예: 8개면 다음은 9조부터 시작)
        long currentTeamCount = teamRepository.count();

        for (int i = 1; i <= count; i++) {
            Team team = new Team();
            team.setName((currentTeamCount + i) + "조");
            teamRepository.save(team);
        }
    }

    // 조 삭제
    @Transactional
    public void deleteTeam(Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("없는 조입니다."));

        // 이 조가 가진 빙고판(BoardCell) 먼저 삭제
        boardCellRepository.deleteByTeam(team);

        // 그 다음 부모(조)를 안전하게 삭제
        teamRepository.delete(team);
    }

    // 2. 빙고 미션 25개 일괄 등록 로직
    @Transactional
    public void bulkInsertBingoMissions(List<MissionRequestDto> dtos) {
        List<Mission> existing = missionRepository.findByType(MissionType.BINGO);

        if (existing.size() >= 25) {
            // 이미 25개가 꽉 찼으면 에러를 튕겨냄
            throw new IllegalArgumentException("⛔ 이미 25개의 빙고 미션이 등록되어 있습니다! 내용 수정 기능을 이용해주세요.");
        }

        for (MissionRequestDto dto : dtos) {
            Mission mission = new Mission();
            mission.setContent(dto.getContent());
            mission.setScore(dto.getScore());
            mission.setRevealDate(dto.getRevealDate());

            // 오늘 날짜 기준으로 이미 지났거나 오늘이면 바로 공개(true) 처리
            mission.setRevealed(!dto.getRevealDate().isAfter(java.time.LocalDate.now()));

            // 타입은 빙고용으로 강제 고정
            mission.setType(com.ana.bingo2.entity.MissionType.BINGO);

            // DB에 저장하는 코드 추가
             missionRepository.save(mission);
        }
    }

    // 빙고판 셔플, 배분 로직
    @Transactional
    public void shuffleTeamBoard(Long teamId) {
        com.ana.bingo2.entity.Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("없는 조입니다."));

        List<com.ana.bingo2.entity.Mission> bingoMissions = missionRepository.findByType(com.ana.bingo2.entity.MissionType.BINGO);
        if (bingoMissions.size() < 25) {
            throw new IllegalArgumentException("아직 25개의 미션이 모두 등록되지 않았습니다.");
        }

        // 1. 기존에 이 조가 가지고 있던 빙고판 삭제 (리셋)
        boardCellRepository.deleteByTeam(team);

        // 2. 미션 25개를 섞음
        List<com.ana.bingo2.entity.Mission> shuffled = new java.util.ArrayList<>(bingoMissions);
        java.util.Collections.shuffle(shuffled);

        // 3. 섞인 미션으로 이 조만의 새로운 빙고판 25칸 생성
        List<com.ana.bingo2.entity.BoardCell> newCells = new java.util.ArrayList<>();
        for (int i = 0; i < 25; i++) {
            com.ana.bingo2.entity.BoardCell cell = new com.ana.bingo2.entity.BoardCell();
            cell.setTeam(team);
            cell.setMission(shuffled.get(i));
            cell.setPositionIndex(i);
            cell.setCompleted(false);
            newCells.add(cell);
        }
        boardCellRepository.saveAll(newCells);

        // 4. 조 점수 초기화
        team.setBingoCount(0);
        team.setProgressRate(0);
        team.setTotalScore(0);
    }

    // 미션 수정
    @Transactional
    public void updateMission(Long missionId, com.ana.bingo2.dto.MissionRequestDto dto) {
        com.ana.bingo2.entity.Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("해당 미션이 존재하지 않습니다."));

        mission.setContent(dto.getContent());
        mission.setScore(dto.getScore());
        mission.setRevealDate(dto.getRevealDate());

        // 날짜를 바꿨을 수 있으니 해금 여부 다시 계산!
        mission.setRevealed(!dto.getRevealDate().isAfter(java.time.LocalDate.now()));
    }


    // =======================================
    // 돌발 미션 관리
    // =======================================
    
    // 돌발 미션 추가
    @Transactional
    public void addSuddenMission(MissionRequestDto dto) {
        Mission mission = new Mission();
        mission.setContent(dto.getContent());
        mission.setScore(dto.getScore());
        mission.setType(MissionType.SUDDEN); // 타입 고정
        mission.setOpenDateTime(dto.getOpenDateTime());
        mission.setCloseDateTime(dto.getCloseDateTime());
        mission.setAdminComment(dto.getAdminComment());

        // 돌발 미션은 revealDate를 안 쓰므로 그냥 오늘 날짜로 더미값 세팅, 바로 공개 처리
        mission.setRevealDate(java.time.LocalDate.now());
        mission.setRevealed(true);

        missionRepository.save(mission);
    }

    // 돌발 미션 수정
    @Transactional
    public void updateSuddenMission(Long missionId, MissionRequestDto dto) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("해당 미션이 존재하지 않습니다."));

        int oldScore = mission.getScore();
        int newScore = dto.getScore();

        // 점수가 변경 됐을 때에 점수 수정
        if (oldScore != newScore) {
            int scoreDiff = newScore - oldScore; // 차액 계산 (예: 50 -> 30으로 깎으면 -20)

            // 장부(BonusHistory)에서 이 미션을 클리어한 기록들을 싹 다 가져옴
            List<BonusHistory> histories = bonusHistoryRepository.findByMission(mission);

            for (BonusHistory history : histories) {
                // 1. 장부의 획득 점수 기록 수정
                history.setScore(newScore);

                // 2. 해당 조의 총점 수정 (차액만큼 더하거나 뺌)
                Team team = history.getTeam();
                team.setTotalScore(team.getTotalScore() + scoreDiff);
            }
        }

        // 미션 기본 정보 업데이트
        mission.setContent(dto.getContent());
        mission.setScore(newScore);
        mission.setOpenDateTime(dto.getOpenDateTime());
        mission.setCloseDateTime(dto.getCloseDateTime());
        mission.setAdminComment(dto.getAdminComment());
    }

    // 돌발 미션 삭제(논리적 삭제)
    @Transactional
    public void deleteSuddenMission(Long missionId) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("해당 미션이 존재하지 않습니다."));
        // DB에서 날리지 않고 비활성화만 시킴!
        // 🔥 핵심 추가: 이 미션으로 점수를 받아간 모든 조의 지갑에서 점수 압수!
        List<BonusHistory> histories = bonusHistoryRepository.findByMission(mission);
        for (BonusHistory bh : histories) {
            Team t = bh.getTeam();
            t.setTotalScore(t.getTotalScore() - bh.getScore());
            teamRepository.save(t);
        }
        // 장부에서도 내역 일괄 삭제
        bonusHistoryRepository.deleteAll(histories);

        mission.setActive(false);
        missionRepository.save(mission);
    }

    // 특정 조에 돌발 미션 클리어 처리 및 점수 부여
    @Transactional
    public void grantSuddenMissionScore(Long missionId, Long teamId) {
        com.ana.bingo2.entity.Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("미션이 존재하지 않습니다."));
        com.ana.bingo2.entity.Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("조가 존재하지 않습니다."));

        // 이미 이 조가 깼던 미션인지 중복 검사
        if (bonusHistoryRepository.existsByTeamAndMission(team, mission)) {
            throw new IllegalArgumentException("이 조는 이미 해당 돌발 미션을 클리어했습니다!");
        }

        // 장부(BonusHistory)에 클리어 기록 남기기
        com.ana.bingo2.entity.BonusHistory history = new com.ana.bingo2.entity.BonusHistory();
        history.setTeam(team);
        history.setMission(mission);
        history.setReason("[돌발미션 클리어] " + mission.getContent());
        history.setScore(mission.getScore());
        bonusHistoryRepository.save(history);

        // 해당 조의 총점에 보너스 점수 합산!
        team.setTotalScore(team.getTotalScore() + mission.getScore());
        teamRepository.save(team);
    }

    // 돌발 미션 점수 취소
    @Transactional
    public void cancelSuddenMissionScore(Long missionId, Long teamId) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("미션이 존재하지 않습니다."));
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("조가 존재하지 않습니다."));

        // 장부에서 기록 찾기
        BonusHistory history = bonusHistoryRepository.findByTeamAndMission(team, mission)
                .orElseThrow(() -> new IllegalArgumentException("해당 조의 클리어 기록이 없습니다."));

        if (history != null) {
            // 조의 총점에서 보너스 점수 빼기 (회수)
            team.setTotalScore(team.getTotalScore() - history.getScore());
            teamRepository.save(team);
            // 기록 삭제
            bonusHistoryRepository.delete(history);
        }
    }

    // 돌발 미션 즉시 마감
    @Transactional
    public void closeSuddenMissionEarly(Long missionId) {
        com.ana.bingo2.entity.Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("해당 미션이 존재하지 않습니다."));

        // 마감 시간을 지금 이 순간으로 덮어씌움
        mission.setCloseDateTime(java.time.LocalDateTime.now());
    }
}