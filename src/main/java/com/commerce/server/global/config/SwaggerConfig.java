package com.commerce.server.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger(OpenAPI 3) 설정 — JWT 인증 헤더를 전역으로 등록해 모든 API에서 토큰 테스트 가능
 */
@Configuration
public class SwaggerConfig {

    /**
     * OpenAPI 명세 생성 — Bearer 토큰 인증 방식을 전역 보안 스킴으로 등록
     */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Commerce API")
                        .description("커머스 백엔드 API 문서")
                        .version("v1.0.0"))
                // 모든 API 경로에 JWT 인증 요구사항 적용
                .addSecurityItem(new SecurityRequirement().addList("JWT"))
                .components(new Components()
                        .addSecuritySchemes("JWT", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)     // HTTP 인증 방식 사용
                                .scheme("bearer")                   // Authorization: Bearer <token> 형식
                                .bearerFormat("JWT")));             // Swagger UI에서 토큰 입력란 힌트 표시용
    }
}
