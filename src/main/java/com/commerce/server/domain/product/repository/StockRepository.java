package com.commerce.server.domain.product.repository;

import com.commerce.server.domain.product.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 재고 레포지토리
 */
public interface StockRepository extends JpaRepository<Stock, Long> {

    /**
     * 상품 ID로 재고 단건 조회
     */
    @Query("SELECT s FROM Stock s WHERE s.product.id = :productId")
    Optional<Stock> findByProductId(@Param("productId") Long productId);

    /**
     * 상품 ID로 재고 단건 조회 (비관적 쓰기 락) — SELECT ... FOR UPDATE
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.product.id = :productId")
    Optional<Stock> findByProductIdWithPessimisticLock(@Param("productId") Long productId);

    /**
     * 상품 ID 목록으로 재고 일괄 조회 — 주문 취소 시 재고 복원용
     */
    @Query("SELECT s FROM Stock s WHERE s.product.id IN :productIds")
    List<Stock> findByProductIdIn(List<Long> productIds);

    /**
     * 재고 절대값 직접 업데이트 — @Version 체크 없이 덮어씀 (갱신 손실 재현용)
     */
    @Modifying
    @Query(value = "UPDATE stock SET quantity = :quantity WHERE product_id = :productId", nativeQuery = true)
    void updateQuantityDirect(@Param("productId") Long productId, @Param("quantity") int quantity);
}
