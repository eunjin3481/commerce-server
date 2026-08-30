package com.commerce.server.domain.product.repository;

import com.commerce.server.domain.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * 상품 레포지토리
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * 전체 상품 목록을 Stock과 함께 조회
     */
    @Query("SELECT p FROM Product p JOIN FETCH p.stock")
    List<Product> findAllWithStock();

    /**
     * 상품 단건을 Stock과 함께 조회
     */
    @Query("SELECT p FROM Product p JOIN FETCH p.stock WHERE p.id = :id")
    Optional<Product> findByIdWithStock(Long id);

    /**
     * 상품 ID 목록으로 Stock과 함께 일괄 조회
     */
    @Query("SELECT p FROM Product p JOIN FETCH p.stock WHERE p.id IN :ids")
    List<Product> findAllByIdInWithStock(List<Long> ids);
}
