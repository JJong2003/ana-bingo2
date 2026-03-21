package com.ana.bingo2.controller;

import com.ana.bingo2.dto.CellDto;
import com.ana.bingo2.dto.TeamDto;
import com.ana.bingo2.entity.Team;
import com.ana.bingo2.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BingoController {

    private final TeamRepository teamRepository;

    @GetMapping("/teams")
    public List<TeamDto> getAllTeams() {
        List<Team> teams = teamRepository.findAll();

        // Entity -> Dto 변환 로직
        return teams.stream().map(team -> {
            TeamDto teamDto = new TeamDto();
            teamDto.setId(team.getId());
            teamDto.setName(team.getName());
            teamDto.setBingoCount(team.getBingoCount());
            teamDto.setProgressRate(team.getProgressRate());
            teamDto.setTotalScore(team.getTotalScore());

            List<CellDto> cellDtos = team.getCells().stream().map(cell -> {
                CellDto cellDto = new CellDto();
                cellDto.setId(cell.getId());
                cellDto.setPositionIndex(cell.getPositionIndex());
                cellDto.setCompleted(cell.isCompleted());

                // 💡 핵심: 아직 공개 안 된 미션이면 내용을 '?'로 덮어씌워서 보냄
                if (cell.getMission().isRevealed()) {
                    cellDto.setMissionContent(cell.getMission().getContent());
                } else {
                    cellDto.setMissionContent("?");
                }

                return cellDto;
            }).collect(Collectors.toList());

            teamDto.setCells(cellDtos);
            return teamDto;
        }).collect(Collectors.toList());
    }
}