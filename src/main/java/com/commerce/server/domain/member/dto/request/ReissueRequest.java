package com.commerce.server.domain.member.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Access Token 재발급 요청 DTO
 */
@Getter
@NoArgsConstructor
public class ReissueRequest {

    @NotBlank
    private String refreshToken;
}
