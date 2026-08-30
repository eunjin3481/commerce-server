package com.commerce.server.domain.member.repository;

import com.commerce.server.domain.member.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Refresh Token 레포지토리 — 회원 ID 및 토큰 값 기반 조회/삭제 쿼리 제공
 */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * 회원 ID로 Refresh Token 조회 — 로그인 시 기존 토큰 존재 여부 확인용
     */
    Optional<RefreshToken> findByMemberId(Long memberId);

    /**
     * 토큰 값으로 Refresh Token 조회 — 재발급 시 유효성 검증용
     */
    Optional<RefreshToken> findByToken(String token);

    /**
     * 회원 ID로 Refresh Token 삭제 — 로그아웃 시 토큰 무효화용
     */
    void deleteByMemberId(Long memberId);
}
