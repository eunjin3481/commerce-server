package com.commerce.server.domain.product.dto.response;

import com.commerce.server.domain.product.entity.Product;
import lombok.Getter;

/**
 * 상품 목록 응답 DTO
 */
@Getter
public class ProductListResponse {

    private final Long id;
    private final String name;
    private final int price;
    private final int quantity;

    private ProductListResponse(Long id, String name, int price, int quantity) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
    }

    /**
     * Product 엔티티로부터 목록 응답 DTO 생성
     *
     * @param product Stock이 JOIN FETCH된 Product 엔티티
     * @return 목록 응답 DTO
     */
    public static ProductListResponse from(Product product) {
        return new ProductListResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getStock().getQuantity()
        );
    }
}
