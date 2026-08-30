package com.commerce.server.domain.order.controller;

import com.commerce.server.domain.order.dto.request.OrderCreateRequest;
import com.commerce.server.domain.order.dto.response.OrderListResponse;
import com.commerce.server.domain.order.dto.response.OrderResponse;
import com.commerce.server.domain.order.service.OrderService;
import com.commerce.server.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 주문 API
 */
@Tag(name = "주문")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * 주문 생성
     */
    @Operation(summary = "주문 생성")
    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> create(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid OrderCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(orderService.create(memberId, request)));
    }

    /**
     * 내 주문 목록 조회
     */
    @Operation(summary = "내 주문 목록 조회")
    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderListResponse>>> getMyOrders(
            @AuthenticationPrincipal Long memberId
    ) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getMyOrders(memberId)));
    }

    /**
     * 주문 상세 조회
     */
    @Operation(summary = "주문 상세 조회")
    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId
    ) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrder(memberId, orderId)));
    }

    /**
     * 주문 취소
     */
    @Operation(summary = "주문 취소")
    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancel(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId
    ) {
        orderService.cancel(memberId, orderId);
        return ResponseEntity.ok(ApiResponse.success());
    }
}
