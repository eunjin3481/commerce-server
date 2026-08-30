package com.commerce.server.domain.product.repository;

import com.commerce.server.domain.product.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 재고 레포지토리
 */
public interface StockRepository extends JpaRepository<Stock, Long> {
}
