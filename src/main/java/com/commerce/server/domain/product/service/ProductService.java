package com.commerce.server.domain.product.service;

import com.commerce.server.domain.product.dto.request.ProductCreateRequest;
import com.commerce.server.domain.product.dto.response.ProductDetailResponse;
import com.commerce.server.domain.product.dto.response.ProductListResponse;
import com.commerce.server.domain.product.entity.Product;
import com.commerce.server.domain.product.entity.Stock;
import com.commerce.server.domain.product.repository.ProductRepository;
import com.commerce.server.domain.product.repository.StockRepository;
import com.commerce.server.global.common.ErrorCode;
import com.commerce.server.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 상품 도메인 서비스
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final StockRepository stockRepository;

    /**
     * 상품 등록
     *
     * @param request 상품명, 가격, 설명, 초기 재고
     * @return 등록된 상품 상세 정보
     */
    @Transactional
    public ProductDetailResponse create(ProductCreateRequest request) {
        // 1. Product 저장
        Product product = Product.builder()
                .name(request.getName())
                .price(request.getPrice())
                .description(request.getDescription())
                .build();
        productRepository.save(product);

        // 2. Stock을 함께 생성
        Stock stock = Stock.builder()
                .product(product)
                .quantity(request.getInitialStock())
                .build();
        stockRepository.save(stock);

        // 저장 직후 1차 캐시에 Stock이 연결되지 않으므로 재조회 없이 직접 조립
        return ProductDetailResponse.of(product, stock.getQuantity());
    }

    /**
     * 상품 목록 조회
     *
     * @return 전체 상품 목록 (재고 포함)
     */
    public List<ProductListResponse> getAll() {
        return productRepository
                .findAllWithStock()
                .stream()
                .map(ProductListResponse::from)
                .toList();
    }

    /**
     * 상품 상세 조회
     *
     * @param productId 상품 ID
     * @return 상품 상세 정보 (재고 포함)
     */
    public ProductDetailResponse getById(Long productId) {
        Product product = productRepository
                .findByIdWithStock(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND)); // 존재하지 않는 상품 ID면 PRODUCT_NOT_FOUND 예외 발생
        return ProductDetailResponse.from(product);
    }
}
