package com.ana.bingo2.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
public class BonusHistory {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 점수를 받은 조 (N:1 관계)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    // 어떤 미션을 클리어한 것인지 기록하기 위함
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mission_id")
    private Mission mission;

    private String reason; // 점수 부여 사유 (예: "노래방 1등", "지각 패널티")

    private int score; // 부여된 점수 (양수/음수 모두 가능)

    private LocalDateTime createdAt = LocalDateTime.now(); // 점수를 준 시간
}