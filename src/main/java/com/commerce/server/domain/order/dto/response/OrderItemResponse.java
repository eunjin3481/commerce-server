package com.commerce.server.domain.order.dto.response;

import com.commerce.server.domain.order.entity.OrderItem;
import lombok.Getter;

/**
 * 주문 상품 응답 DTO
 */
@Getter
public class OrderItemResponse {

    private final Long productId;
    private final String productName;
    private final int quantity;
    private final int price;

    private OrderItemResponse(Long productId, String productName, int quantity, int price) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.price = price;
    }

    /**
     * OrderItem 엔티티로부터 응답 DTO 생성
     * @param item Product가 JOIN FETCH된 OrderItem
     * @return 주문 상품 응답 DTO
     */
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getPrice()
        );
    }
}
