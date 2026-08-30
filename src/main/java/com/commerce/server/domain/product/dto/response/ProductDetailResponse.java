package com.commerce.server.domain.product.dto.response;

import com.commerce.server.domain.product.entity.Product;
import lombok.Getter;

/**
 * 상품 상세 응답 DTO
 */
@Getter
public class ProductDetailResponse {

    private final Long id;
    private final String name;
    private final int price;
    private final String description;
    private final int quantity;

    private ProductDetailResponse(Long id, String name, int price, String description, int quantity) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.description = description;
        this.quantity = quantity;
    }

    /**
     * Product 엔티티로부터 상세 응답 DTO 생성
     *
     * @param product Stock이 JOIN FETCH된 Product 엔티티
     * @return 상세 응답 DTO
     */
    public static ProductDetailResponse from(Product product) {
        return new ProductDetailResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                product.getStock().getQuantity()
        );
    }

    /**
     * 등록 직후 응답 생성
     *
     * @param product  저장된 Product 엔티티
     * @param quantity 저장된 재고 수량
     * @return 상세 응답 DTO
     */
    public static ProductDetailResponse of(Product product, int quantity) {
        return new ProductDetailResponse(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getDescription(),
                quantity
        );
    }
}
