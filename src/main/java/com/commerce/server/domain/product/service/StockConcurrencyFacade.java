package com.commerce.server.domain.product.service;

import com.commerce.server.global.common.ErrorCode;
import com.commerce.server.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 재고 동시성 제어 Facade — 락 전략별 진입점. StockService의 @Transactional 메서드를 외부에서 감싸 락 범위를 트랜잭션 밖으로 분리
 */
@Component
@RequiredArgsConstructor
public class StockConcurrencyFacade {

    private static final int OPTIMISTIC_MAX_RETRY = 50;
    private static final long OPTIMISTIC_RETRY_DELAY_MS = 50;

    private final StockService stockService;
    private final RedissonClient redissonClient;

    /**
     * 재고 차감 — 갱신 손실(Lost Update) 재현용
     * @Version 없이 read-modify-write를 수행해 100건 모두 HTTP 200이지만 오버셀이 발생하는 것을 시연
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    public void decreaseTrueNoLock(Long productId, int quantity) {
        stockService.decreaseTrueNoLock(productId, quantity);
    }

    /**
     * 재고 차감 — 락 없음 (@Version 있음, 재시도 없음 — 충돌 즉시 실패)
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    public void decreaseNoLock(Long productId, int quantity) {
        stockService.decrease(productId, quantity);
    }

    /**
     * 재고 차감 — 낙관적 락 + 재시도
     * 충돌 시 50ms 대기 후 재시도, 최대 50회 초과 시 STOCK_CONFLICT 예외
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    public void decreaseWithOptimisticLock(Long productId, int quantity) {
        for (int attempt = 0; attempt < OPTIMISTIC_MAX_RETRY; attempt++) {
            try {
                stockService.decrease(productId, quantity);
                return;
            } catch (OptimisticLockingFailureException e) {
                // 충돌 시 잠시 대기 후 재시도 — 재시도 없이 즉시 실패하면 낙관적 락의 의미가 없음
                try {
                    Thread.sleep(OPTIMISTIC_RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new CustomException(ErrorCode.STOCK_CONFLICT);
                }
            }
        }
        throw new CustomException(ErrorCode.STOCK_CONFLICT);
    }

    /**
     * 재고 차감 — 비관적 락 (SELECT FOR UPDATE)
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    public void decreaseWithPessimisticLock(Long productId, int quantity) {
        stockService.decreaseWithPessimisticLock(productId, quantity);
    }

    /**
     * 재고 차감 — Redisson 분산락
     * 락을 트랜잭션 밖에서 획득해 커밋 전 락 해제 문제를 방지
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    public void decreaseWithRedissonLock(Long productId, int quantity) {
        RLock lock = redissonClient.getLock("stock:lock:" + productId);
        try {
            // waitTime 5초, leaseTime 3초 — 데드락 방지를 위해 자동 만료 시간 지정
            if (!lock.tryLock(5, 3, TimeUnit.SECONDS)) {
                throw new CustomException(ErrorCode.STOCK_LOCK_FAILED);
            }
            // 락 획득 후 트랜잭션 시작 — 커밋 완료 후 finally에서 락 해제
            stockService.decrease(productId, quantity);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CustomException(ErrorCode.STOCK_LOCK_FAILED);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
