package com.ana.bingo2.service;

import com.ana.bingo2.entity.BoardCell;
import com.ana.bingo2.entity.Team;
import com.ana.bingo2.repository.BoardCellRepository;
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

    // 1. 빙고 칸 상태 변경 (어드민이 클릭했을 때 호출됨)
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

    // 2. 조의 빙고 달성 줄 개수와 진행률(%), 합산점수를 계산해서 업데이트하는 로직
    private void updateTeamBingoStatus(Team team) {
        // 1) 이 조의 전체 25개 칸을 인덱스(0~24) 순서대로 정렬해서 가져옴
        List<BoardCell> cells = team.getCells();
        cells.sort(Comparator.comparingInt(BoardCell::getPositionIndex));

        // 계산을 편하게 하기 위해 boolean 배열로 변환
        boolean[] board = new boolean[25];
        int completedCount = 0;
        int totalScore = 0;

        for (int i = 0; i < 25; i++) {
            board[i] = cells.get(i).isCompleted();
            if (board[i]) {
                completedCount++;
                totalScore += cells.get(i).getMission().getScore();
            }
        }

        // 2) 전체 진행률 계산 (완료한 칸 수 / 25 * 100)
        int progressRate = (int) Math.round((double) completedCount / 25.0 * 100);
        team.setProgressRate(progressRate);

        // 3) 12줄 빙고 완성 검사 알고리즘 🧮
        int bingoCount = 0;

        // 가로 5줄 검사
        for (int row = 0; row < 5; row++) {
            if (board[row * 5] && board[row * 5 + 1] && board[row * 5 + 2] && board[row * 5 + 3] && board[row * 5 + 4]) {
                bingoCount++;
            }
        }

        // 세로 5줄 검사
        for (int col = 0; col < 5; col++) {
            if (board[col] && board[col + 5] && board[col + 10] && board[col + 15] && board[col + 20]) {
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

        // @Transactional이 걸려있어서 save()를 명시적으로 안 해도 함수가 끝날 때 DB에 자동 반영됨 (Dirty Checking)
        // 💡 보너스 점수 계산 (1빙고 20점, 3빙고 추가 30점)
        int bonusScore = 0;
        if (bingoCount >= 1) {
            bonusScore += 20;
        }
        if (bingoCount >= 3) {
            bonusScore += 30; // 3빙고 달성 시 총 50점 보너스
        }

        // 💡 총점 업데이트 후 저장
        team.setTotalScore(totalScore + bonusScore);
    }
}