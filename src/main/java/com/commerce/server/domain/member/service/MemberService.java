package com.commerce.server.domain.member.service;

import com.commerce.server.domain.member.dto.request.LoginRequest;
import com.commerce.server.domain.member.dto.request.ReissueRequest;
import com.commerce.server.domain.member.dto.request.SignUpRequest;
import com.commerce.server.domain.member.dto.response.LoginResponse;
import com.commerce.server.domain.member.entity.Member;
import com.commerce.server.domain.member.entity.RefreshToken;
import com.commerce.server.domain.member.repository.MemberRepository;
import com.commerce.server.domain.member.repository.RefreshTokenRepository;
import com.commerce.server.global.common.ErrorCode;
import com.commerce.server.global.exception.CustomException;
import com.commerce.server.global.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 회원 도메인 서비스 — 회원가입, 로그인, 토큰 재발급, 로그아웃 처리
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    /**
     * 회원가입 처리 — 이메일 중복 시 DUPLICATE_EMAIL 예외 발생
     */
    @Transactional
    public void signUp(SignUpRequest request) {
        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
        }
        Member member = Member.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .build();
        memberRepository.save(member);
    }

    /**
     * 로그인 후 Access Token + Refresh Token 반환 — 이메일/비밀번호 불일치 시 INVALID_CREDENTIALS 예외 발생
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        Member member = memberRepository.findByEmail(request.getEmail())
                // 이메일 미존재와 비밀번호 오류를 동일한 예외로 처리해 계정 열거 공격 방지
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_CREDENTIALS);
        }

        String accessToken = jwtUtil.generateToken(member.getId(), member.getEmail());
        String refreshTokenValue = issueRefreshToken(member.getId());

        return new LoginResponse(accessToken, refreshTokenValue);
    }

    /**
     * Refresh Token으로 Access Token 재발급 — 토큰 rotate 적용
     */
    @Transactional
    public LoginResponse reissue(ReissueRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new CustomException(ErrorCode.INVALID_REFRESH_TOKEN));

        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            throw new CustomException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        Member member = memberRepository.findById(refreshToken.getMemberId())
                .orElseThrow(() -> new CustomException(ErrorCode.MEMBER_NOT_FOUND));

        String newAccessToken = jwtUtil.generateToken(member.getId(), member.getEmail());
        String newRefreshTokenValue = UUID.randomUUID().toString();
        LocalDateTime newExpiresAt = LocalDateTime.now().plusSeconds(refreshExpiration / 1000);

        // 기존 레코드를 교체해 동시에 두 개의 유효 토큰이 존재하지 않도록 함
        refreshToken.rotate(newRefreshTokenValue, newExpiresAt);

        return new LoginResponse(newAccessToken, newRefreshTokenValue);
    }

    /**
     * 로그아웃 — DB에서 Refresh Token 삭제
     */
    @Transactional
    public void logout(Long memberId) {
        refreshTokenRepository.deleteByMemberId(memberId);
    }

    /**
     * Refresh Token 발급 또는 교체 — 로그인 시 기존 토큰이 있으면 rotate, 없으면 신규 생성
     */
    private String issueRefreshToken(Long memberId) {
        String tokenValue = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(refreshExpiration / 1000);

        refreshTokenRepository.findByMemberId(memberId).ifPresentOrElse(
                existing -> existing.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.builder()
                        .memberId(memberId)
                        .token(tokenValue)
                        .expiresAt(expiresAt)
                        .build())
        );
        return tokenValue;
    }
}
