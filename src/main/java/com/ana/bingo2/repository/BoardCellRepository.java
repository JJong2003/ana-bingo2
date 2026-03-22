package com.ana.bingo2.repository;

import com.ana.bingo2.entity.BoardCell;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface BoardCellRepository extends JpaRepository<BoardCell, Long> {
    @Transactional
    void deleteByTeam(com.ana.bingo2.entity.Team team);
}