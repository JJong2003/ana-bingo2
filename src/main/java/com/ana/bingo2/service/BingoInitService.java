package com.ana.bingo2.service;

import com.ana.bingo2.entity.BoardCell;
import com.ana.bingo2.entity.Mission;
import com.ana.bingo2.entity.Team;
import com.ana.bingo2.repository.BoardCellRepository;
import com.ana.bingo2.repository.MissionRepository;
import com.ana.bingo2.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BingoInitService implements CommandLineRunner {

    private final TeamRepository teamRepository;
    private final MissionRepository missionRepository;
    private final BoardCellRepository boardCellRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // DB에 이미 조 세팅이 되어있다면 초기화 건너뜀 (서버 껐다 켤 때마다 리셋되는 것 방지)
        if (teamRepository.count() > 0) {
            System.out.println("✅ 이미 빙고 데이터가 존재하여 초기화를 건너뜁니다.");
            return;
        }

        List<Mission> allMissions = new ArrayList<>();

        // 1. resources 폴더 안의 txt 파일들을 읽어와서 미션 객체로 변환
        // (현재 날짜가 공개 날짜를 지났으면 true, 아니면 false로 세팅됨)
        allMissions.addAll(loadMissionsFromFile("first.txt", LocalDate.now(), 30));
        allMissions.addAll(loadMissionsFromFile("second.txt", LocalDate.of(2026, 4, 13), 40));
        allMissions.addAll(loadMissionsFromFile("third.txt", LocalDate.of(2026, 5, 4), 40));
        allMissions.addAll(loadMissionsFromFile("fourth.txt", LocalDate.of(2026, 6, 4), 50));

        // 미션이 정확히 25개인지 깐깐하게 체크! (1개라도 비면 빙고판이 안 만들어짐)
        if (allMissions.size() != 25) {
            throw new IllegalStateException("🚨 txt 파일들의 총 미션 개수가 25개가 아닙니다! 현재 개수: " + allMissions.size());
        }

        missionRepository.saveAll(allMissions);

        // 2. 8개 조 만들고 랜덤 빙고판 배정하기
        for (int t = 1; t <= 8; t++) {
            Team team = new Team();
            team.setName(t + "조");
            teamRepository.save(team);

            // 해당 조에 배정할 25개 미션을 복사한 뒤 무작위로 섞음 🎲
            List<Mission> shuffledMissions = new ArrayList<>(allMissions);
            Collections.shuffle(shuffledMissions);

            List<BoardCell> cells = new ArrayList<>();
            for (int pos = 0; pos < 25; pos++) {
                BoardCell cell = new BoardCell();
                cell.setTeam(team);
                cell.setMission(shuffledMissions.get(pos));
                cell.setPositionIndex(pos);
                cells.add(cell);
            }
            boardCellRepository.saveAll(cells);
        }

        System.out.println("🎉 텍스트 파일 연동 및 8개 조 랜덤 빙고판 초기화 완벽 성공!");
    }

    // 텍스트 파일을 읽어서 파싱하는 헬퍼 메서드
    private List<Mission> loadMissionsFromFile(String filename, LocalDate revealDate, int score) throws Exception {
        List<Mission> missions = new ArrayList<>();
        ClassPathResource resource = new ClassPathResource(filename);

        // 파일이 없으면 에러 안 내고 그냥 빈 리스트 반환하게 처리해둠 (테스트할 때 편하라고)
        if (!resource.exists()) {
            System.out.println("⚠️ " + filename + " 파일이 없습니다. 빈 상태로 진행합니다.");
            return missions;
        }

        try (BufferedReader br = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                Mission mission = new Mission();
                mission.setContent(line.trim());
                mission.setRevealDate(revealDate);

                // 공개 날짜가 오늘보다 이전이거나 같으면 공개 처리
                mission.setRevealed(!revealDate.isAfter(LocalDate.now()));

                mission.setScore(score);
                missions.add(mission);
            }
        }
        return missions;
    }
}