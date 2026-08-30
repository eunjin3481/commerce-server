package com.commerce.server.domain.product.repository;

import com.commerce.server.domain.product.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * 재고 레포지토리
 */
public interface StockRepository extends JpaRepository<Stock, Long> {

    /**
     * 상품 ID 목록으로 재고 일괄 조회 — 주문 취소 시 재고 복원용
     */
    @Query("SELECT s FROM Stock s WHERE s.product.id IN :productIds")
    List<Stock> findByProductIdIn(List<Long> productIds);
}
