package com.ana.bingo2.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Setter
public class MissionRequestDto {
    private String content;      // 미션 내용
    private int score;           // 점수
    private LocalDate revealDate; // 공개 일자 (YYYY-MM-DD)

    private LocalDateTime openDateTime;
    private LocalDateTime closeDateTime;
    private String adminComment;
}