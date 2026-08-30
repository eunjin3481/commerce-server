package com.commerce.server.domain.order.entity;

import com.commerce.server.global.common.BaseEntity;
import com.commerce.server.global.common.ErrorCode;
import com.commerce.server.global.exception.CustomException;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static lombok.AccessLevel.PROTECTED;

/**
 * 주문 엔티티
 */
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Order extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false)
    private int totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Builder
    private Order(Long memberId, int totalPrice) {
        this.memberId = memberId;
        this.totalPrice = totalPrice;
        this.status = OrderStatus.PENDING;
    }

    /**
     * 주문 취소
     */
    public void cancel() {
        // PENDING 상태가 아니면 ORDER_CANNOT_CANCEL 예외 발생
        if (this.status != OrderStatus.PENDING) {
            throw new CustomException(ErrorCode.ORDER_CANNOT_CANCEL);
        }
        this.status = OrderStatus.CANCELLED;
    }

    /**
     * 주문 상품 추가
     * @param item 추가할 주문 상품
     */
    public void addItem(OrderItem item) {
        this.items.add(item);
    }
}
