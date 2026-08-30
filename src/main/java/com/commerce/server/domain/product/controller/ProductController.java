package com.commerce.server.domain.product.controller;

import com.commerce.server.domain.product.dto.request.ProductCreateRequest;
import com.commerce.server.domain.product.dto.response.ProductDetailResponse;
import com.commerce.server.domain.product.dto.response.ProductListResponse;
import com.commerce.server.domain.product.service.ProductService;
import com.commerce.server.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 상품 등록, 목록 조회, 상세 조회 API
 */
@Tag(name = "상품")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * 상품 등록
     */
    @Operation(summary = "상품 등록")
    @PostMapping
    public ResponseEntity<ApiResponse<ProductDetailResponse>> create(
            @RequestBody @Valid ProductCreateRequest request)
    {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(productService.create(request)));
    }

    /**
     * 상품 목록 조회
     */
    @Operation(summary = "상품 목록 조회")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductListResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(productService.getAll()));
    }

    /**
     * 상품 상세 조회
     */
    @Operation(summary = "상품 상세 조회")
    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getById(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(productService.getById(productId)));
    }
}
