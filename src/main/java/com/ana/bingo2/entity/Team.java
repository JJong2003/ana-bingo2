package com.ana.bingo2.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.CascadeType;

@Entity
@Getter @Setter
public class Team {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private int bingoCount = 0;
    private int progressRate = 0;
    private int totalScore = 0; // 미션 점수 + 보너스 점수 합산

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL)
    private List<BoardCell> cells = new ArrayList<>();

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BonusHistory> bonusHistories = new ArrayList<>();
}