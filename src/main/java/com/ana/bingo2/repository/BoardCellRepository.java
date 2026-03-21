package com.ana.bingo2.repository;

import com.ana.bingo2.entity.BoardCell;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardCellRepository extends JpaRepository<BoardCell, Long> {
}