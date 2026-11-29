package com.commerce.server.domain.product.entity;

import com.commerce.server.global.common.BaseEntity;
import com.commerce.server.global.exception.CustomException;
import com.commerce.server.global.common.ErrorCode;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static lombok.AccessLevel.PROTECTED;

/**
 * 재고 엔티티
 */
@Entity
@Table(name = "stock")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Stock extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Version
    private int version; // 낙관적 락용 버전 필드

    @Builder
    private Stock(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    /**
     * 재고 차감
     * @param amount 차감할 수량
     */
    public void decrease(int amount) {
        // 재고 부족 시 OUT_OF_STOCK 예외 발생
        if (this.quantity < amount) {
            throw new CustomException(ErrorCode.OUT_OF_STOCK);
        }
        this.quantity -= amount;
    }

    /**
     * 재고 복원 — 주문 취소 시 차감했던 수량을 되돌림
     * @param amount 복원할 수량
     */
    public void increase(int amount) {
        this.quantity += amount;
    }

    /**
     * 재고 초기화 — 부하 테스트 전 기준값 세팅용
     * @param quantity 초기화할 수량
     */
    public void reset(int quantity) {
        this.quantity = quantity;
    }
}
