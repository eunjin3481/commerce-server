package com.commerce.server.global.config;

import com.commerce.server.global.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 설정 — Stateless JWT 기반 인증을 사용하며 JwtAuthenticationFilter로 토큰 검증
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 보안 필터 체인 구성 — Swagger·인증 엔드포인트는 허용, 나머지는 인증 필요
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // REST API는 stateless이므로 CSRF 토큰 불필요
                .csrf(AbstractHttpConfigurer::disable)
                // JWT 인증 방식 — 서버에 세션을 저장하지 않음
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Swagger, 회원가입/로그인/재발급, HTML 테스트 페이지는 인증 없이 허용
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/api/auth/signup",
                                "/api/auth/login",
                                "/api/auth/reissue",
                                "/*.html"
                        ).permitAll()
                        // 상품 목록/상세 조회는 비로그인 허용
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products",
                                "/api/products/**"
                        ).permitAll()
                        // k6 부하 테스트용 — 인증 없이 동시성 전략 비교 가능
                        .requestMatchers("/api/test/stock/**").permitAll()
                        // 그 외 모든 요청(상품 등록, 로그아웃 등)은 JWT 인증 필요
                        .anyRequest().authenticated()
                )
                // UsernamePasswordAuthenticationFilter 이전에 JWT 필터를 실행해 토큰 기반 인증 처리
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * BCrypt 비밀번호 인코더 빈 등록 — 단방향 해시 + salt로 레인보우 테이블 공격 방어
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt는 strength(cost factor) 기본값 10 — 보안과 성능의 균형점
        return new BCryptPasswordEncoder();
    }
}
