package com.ana.bingo2.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter @Setter
public class TeamDto {
    private Long id;
    private String name;
    private int bingoCount;
    private int progressRate;
    private List<CellDto> cells; // 이 조가 가진 25개의 빙고 칸 정보
    private int totalScore;
}