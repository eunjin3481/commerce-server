package com.commerce.server.domain.member.repository;

import com.commerce.server.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 회원 레포지토리 — 이메일 기반 조회 및 중복 확인 쿼리 제공
 */
public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * 이메일 중복 여부 확인 — 회원가입 시 중복 검사용
     */
    boolean existsByEmail(String email);

    /**
     * 이메일로 회원 조회 — 로그인 시 인증 대상 회원 검색용
     */
    Optional<Member> findByEmail(String email);
}
