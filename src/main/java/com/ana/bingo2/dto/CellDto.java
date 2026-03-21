package com.ana.bingo2.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CellDto {
    private Long id;
    private int positionIndex;
    private boolean isCompleted;
    private String missionContent; // 프론트에 보낼 최종 미션 텍스트 (공개/비공개 처리됨)
}