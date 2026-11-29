package com.commerce.server.domain.product.controller;

import com.commerce.server.domain.product.service.StockConcurrencyFacade;
import com.commerce.server.domain.product.service.StockService;
import com.commerce.server.global.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 재고 동시성 제어 전략 테스트 컨트롤러 — k6 부하 테스트 진입점
 */
@Tag(name = "재고 동시성 테스트")
@RestController
@RequestMapping("/api/test/stock")
@RequiredArgsConstructor
public class StockConcurrencyController {

    private final StockConcurrencyFacade stockConcurrencyFacade;
    private final StockService stockService;

    /**
     * 재고 차감 (갱신 손실 재현) — @Version 없이 read-modify-write, 100건 모두 200이지만 오버셀 발생
     */
    @Operation(summary = "재고 차감 (갱신 손실 재현 — 오버셀)")
    @PostMapping("/{productId}/decrease/true-no-lock")
    public ResponseEntity<ApiResponse<Void>> trueNoLock(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockConcurrencyFacade.decreaseTrueNoLock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }

    /**
     * 재고 차감 (락 없음, @Version 있음) — 충돌 시 즉시 실패
     */
    @Operation(summary = "재고 차감 (락 없음, @Version 있음)")
    @PostMapping("/{productId}/decrease/no-lock")
    public ResponseEntity<ApiResponse<Void>> noLock(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockConcurrencyFacade.decreaseNoLock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }

    /**
     * 재고 차감 (낙관적 락 + 재시도)
     */
    @Operation(summary = "재고 차감 (낙관적 락)")
    @PostMapping("/{productId}/decrease/optimistic")
    public ResponseEntity<ApiResponse<Void>> optimistic(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockConcurrencyFacade.decreaseWithOptimisticLock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }

    /**
     * 재고 차감 (비관적 락 — SELECT FOR UPDATE)
     */
    @Operation(summary = "재고 차감 (비관적 락)")
    @PostMapping("/{productId}/decrease/pessimistic")
    public ResponseEntity<ApiResponse<Void>> pessimistic(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockConcurrencyFacade.decreaseWithPessimisticLock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }

    /**
     * 재고 차감 (Redisson 분산락)
     */
    @Operation(summary = "재고 차감 (Redisson 분산락)")
    @PostMapping("/{productId}/decrease/redisson")
    public ResponseEntity<ApiResponse<Void>> redisson(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockConcurrencyFacade.decreaseWithRedissonLock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }

    /**
     * 재고 초기화 — 부하 테스트 전 기준값 세팅용
     */
    @Operation(summary = "재고 초기화 (테스트용)")
    @PostMapping("/{productId}/reset")
    public ResponseEntity<ApiResponse<Void>> reset(
            @PathVariable Long productId,
            @RequestParam int quantity) {
        stockService.reset(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success());
    }
}
