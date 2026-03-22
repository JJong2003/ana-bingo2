package com.ana.bingo2.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
public class Mission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int score;
    private String content;
    private boolean isRevealed = false;
    private LocalDate revealDate;

    @Enumerated(EnumType.STRING)
    private MissionType type = MissionType.BINGO; // 기본값은 빙고 미션으로 설정

    private LocalDateTime openDateTime;  // 돌발 미션 시작 시간
    private LocalDateTime closeDateTime; // 돌발 미션 마감 시간
    @Column(length = 500)
    private String adminComment;         // 운영진 코멘트 (예: 심사기준, 힌트 등)
    private boolean isActive = true;
}