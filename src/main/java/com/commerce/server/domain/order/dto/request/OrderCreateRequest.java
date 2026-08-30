package com.commerce.server.domain.order.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 주문 생성 요청 DTO
 */
@Getter
@NoArgsConstructor
public class OrderCreateRequest {

    @NotEmpty(message = "주문 상품은 1개 이상이어야 합니다.")
    @Valid
    private List<OrderItemRequest> items;
}
