package com.commerce.server.domain.order.dto.response;

import com.commerce.server.domain.order.entity.Order;
import com.commerce.server.domain.order.entity.OrderStatus;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 주문 상세 응답 DTO — 주문 상품 목록 포함
 */
@Getter
public class OrderResponse {

    private final Long id;
    private final int totalPrice;
    private final OrderStatus status;
    private final LocalDateTime createdAt;
    private final List<OrderItemResponse> items;

    private OrderResponse(Long id, int totalPrice, OrderStatus status,
                          LocalDateTime createdAt, List<OrderItemResponse> items) {
        this.id = id;
        this.totalPrice = totalPrice;
        this.status = status;
        this.createdAt = createdAt;
        this.items = items;
    }

    /**
     * Order 엔티티로부터 상세 응답 DTO 생성
     * @param order items·product가 JOIN FETCH된 Order
     * @return 주문 상세 응답 DTO
     */
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getTotalPrice(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList()
        );
    }
}
