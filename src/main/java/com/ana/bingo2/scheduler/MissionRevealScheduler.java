package com.ana.bingo2.scheduler;

import com.ana.bingo2.repository.MissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class MissionRevealScheduler {

    private final MissionRepository missionRepository;

    // 매일 자정(0시 0분 0초)에 실행 (한국 시간 기준)
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Seoul")
    @Transactional
    public void autoRevealMissions() {
        LocalDate today = LocalDate.now();

        // MissionRepository에 만들어둔 커스텀 쿼리 실행
        // (isRevealed가 false이면서, revealDate가 오늘이거나 과거인 미션을 전부 true로 변경)
        int updatedCount = missionRepository.updateRevealedMissions(today);

        if (updatedCount > 0) {
            System.out.println("🔔 [스케줄러] " + today + " 기준 " + updatedCount + "개의 히든 미션이 공개되었습니다!");
        } else {
            System.out.println("💤 [스케줄러] " + today + " 기준 새로 공개될 미션이 없습니다.");
        }
    }

}