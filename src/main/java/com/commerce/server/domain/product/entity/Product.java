package com.commerce.server.domain.product.entity;

import com.commerce.server.global.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static lombok.AccessLevel.PROTECTED;

/**
 * 상품 엔티티 — 이름, 가격, 설명을 저장하며 재고는 Stock 엔티티로 분리 관리
 */
@Entity
@Table(name = "product")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class Product extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int price;

    @Column(columnDefinition = "TEXT")
    private String description;

    @OneToOne(mappedBy = "product", fetch = FetchType.LAZY)
    private Stock stock;

    @Builder
    private Product(String name, int price, String description) {
        this.name = name;
        this.price = price;
        this.description = description;
    }
}
