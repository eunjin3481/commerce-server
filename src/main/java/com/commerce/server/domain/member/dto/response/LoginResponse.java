package com.commerce.server.domain.member.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 로그인 성공 응답 DTO — Access Token + Refresh Token 반환
 */
@Getter
@AllArgsConstructor
public class LoginResponse {

    private String accessToken;
    private String refreshToken;
}
