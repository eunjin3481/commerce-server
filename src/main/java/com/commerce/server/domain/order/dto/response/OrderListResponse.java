package com.commerce.server.domain.order.dto.response;

import com.commerce.server.domain.order.entity.Order;
import com.commerce.server.domain.order.entity.OrderStatus;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 주문 목록 응답 DTO
 */
@Getter
public class OrderListResponse {

    private final Long id;
    private final int totalPrice;
    private final OrderStatus status;
    private final LocalDateTime createdAt;

    private OrderListResponse(Long id, int totalPrice, OrderStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.totalPrice = totalPrice;
        this.status = status;
        this.createdAt = createdAt;
    }

    /**
     * Order 엔티티로부터 목록 응답 DTO 생성
     * @param order Order 엔티티
     * @return 주문 목록 응답 DTO
     */
    public static OrderListResponse from(Order order) {
        return new OrderListResponse(
                order.getId(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}
