package com.ana.bingo2.controller;

import com.ana.bingo2.service.BingoService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final BingoService bingoService;

    // application.yaml에 설정한 비밀번호를 불러옴
    @Value("${admin.password}")
    private String adminPassword;

    // 1. 어드민 로그인 API
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody Map<String, String> request, HttpSession session) {
        String password = request.get("password");

        if (adminPassword.equals(password)) {
            session.setAttribute("isAdmin", true); // 세션 발급
            return ResponseEntity.ok("로그인 성공");
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("비밀번호가 틀렸습니다.");
    }

    // 2. 빙고 칸 완료/취소 토글 API
    @PostMapping("/cells/{cellId}/toggle")
    public ResponseEntity<String> toggleCell(@PathVariable Long cellId, HttpSession session) {
        // [보안] 세션에 어드민 인증 마크가 있는지 확인
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("어드민 권한이 없습니다.");
        }

        // BingoService의 두뇌 로직(상태 변경 + 빙고 줄 계산) 호출
        bingoService.toggleCellStatus(cellId);

        return ResponseEntity.ok("상태 변경 및 계산 완료");
    }
}