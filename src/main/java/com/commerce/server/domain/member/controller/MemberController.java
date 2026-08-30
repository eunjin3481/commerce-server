package com.commerce.server.domain.member.controller;

import com.commerce.server.domain.member.dto.request.LoginRequest;
import com.commerce.server.domain.member.dto.request.ReissueRequest;
import com.commerce.server.domain.member.dto.request.SignUpRequest;
import com.commerce.server.domain.member.dto.response.LoginResponse;
import com.commerce.server.domain.member.service.MemberService;
import com.commerce.server.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원가입, 로그인, 토큰 재발급, 로그아웃 API — /api/auth/** 는 인증 없이 접근 가능
 */
@Tag(name = "회원")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    /**
     * 회원가입 처리 — 성공 시 201 Created 반환
     */
    @Operation(summary = "회원가입")
    @PostMapping("/signup")
    public ResponseEntity<ApiResponse<Void>> signUp(@RequestBody @Valid SignUpRequest request) {
        memberService.signUp(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success());
    }

    /**
     * 로그인 후 Access Token + Refresh Token 반환
     */
    @Operation(summary = "로그인")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(memberService.login(request)));
    }

    /**
     * Refresh Token으로 Access Token 재발급 — 토큰 rotate 적용
     */
    @Operation(summary = "토큰 재발급")
    @PostMapping("/reissue")
    public ResponseEntity<ApiResponse<LoginResponse>> reissue(@RequestBody @Valid ReissueRequest request) {
        return ResponseEntity.ok(ApiResponse.success(memberService.reissue(request)));
    }

    /**
     * 로그아웃 — DB에서 Refresh Token 삭제
     */
    @Operation(summary = "로그아웃")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal Long memberId) {
        memberService.logout(memberId);
        return ResponseEntity.ok(ApiResponse.success());
    }
}
