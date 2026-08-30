package com.commerce.server.domain.order.repository;

import com.commerce.server.domain.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * 주문 레포지토리
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * 회원의 주문 목록을 최신순으로 조회
     */
    List<Order> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    /**
     * 주문 단건을 OrderItem·Product와 함께 조회 — 상세 조회 및 취소 시 사용
     */
    @Query("SELECT DISTINCT o FROM Order o JOIN FETCH o.items i JOIN FETCH i.product WHERE o.id = :id")
    Optional<Order> findByIdWithItems(Long id);
}
