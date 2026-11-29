package com.commerce.server.domain.product.service;

import com.commerce.server.domain.product.entity.Stock;
import com.commerce.server.domain.product.repository.StockRepository;
import com.commerce.server.global.common.ErrorCode;
import com.commerce.server.global.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 재고 차감 트랜잭션 서비스 — StockConcurrencyFacade에서 락 전략별로 호출
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockService {

    private final StockRepository stockRepository;

    /**
     * 재고 차감 — 락 없음 / 낙관적 락 / Redisson 공통 사용
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    @Transactional
    public void decrease(Long productId, int quantity) {
        Stock stock = stockRepository.findByProductId(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));
        stock.decrease(quantity);
    }

    /**
     * 재고 차감 — SELECT FOR UPDATE 비관적 쓰기 락
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    @Transactional
    public void decreaseWithPessimisticLock(Long productId, int quantity) {
        Stock stock = stockRepository.findByProductIdWithPessimisticLock(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));
        stock.decrease(quantity);
    }

    /**
     * 재고 차감 — @Version 체크 없는 직접 UPDATE (갱신 손실 재현용)
     * JPA 엔티티를 거치지 않고 native SQL로 절대값을 덮어써서 오버셀이 발생하는 것을 시연
     * @param productId 상품 ID
     * @param quantity  차감 수량
     */
    @Transactional
    public void decreaseTrueNoLock(Long productId, int quantity) {
        Stock stock = stockRepository.findByProductId(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));
        if (stock.getQuantity() < quantity) {
            throw new CustomException(ErrorCode.OUT_OF_STOCK);
        }
        // 두 스레드가 같은 quantity를 읽고 같은 값으로 덮어쓰면 갱신이 사라짐
        stockRepository.updateQuantityDirect(productId, stock.getQuantity() - quantity);
    }

    /**
     * 재고 초기화 — 부하 테스트 전 기준값 세팅
     * @param productId 상품 ID
     * @param quantity  초기화할 수량
     */
    @Transactional
    public void reset(Long productId, int quantity) {
        Stock stock = stockRepository.findByProductId(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND));
        stock.reset(quantity);
    }
}
