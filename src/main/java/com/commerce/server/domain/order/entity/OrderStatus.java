package com.commerce.server.domain.order.entity;

/**
 * 주문 상태
 */
public enum OrderStatus {
    PENDING,    // 주문완료
    PAID,       // 결제완료
    CANCELLED   // 취소
}
