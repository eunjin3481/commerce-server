package com.commerce.server.domain.order.service;

import com.commerce.server.domain.order.dto.request.OrderCreateRequest;
import com.commerce.server.domain.order.dto.request.OrderItemRequest;
import com.commerce.server.domain.order.dto.response.OrderListResponse;
import com.commerce.server.domain.order.dto.response.OrderResponse;
import com.commerce.server.domain.order.entity.Order;
import com.commerce.server.domain.order.entity.OrderItem;
import com.commerce.server.domain.order.repository.OrderRepository;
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
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 주문 도메인 서비스
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final StockRepository stockRepository;

    /**
     * 주문 생성
     * @param memberId 주문 회원 ID
     * @param request  주문할 상품 목록 (productId, quantity)
     * @return 생성된 주문 상세 정보
     */
    @Transactional
    public OrderResponse create(Long memberId, OrderCreateRequest request) {
        // productId 오름차순 정렬 — 여러 트랜잭션이 항상 같은 순서로 재고 락을 획득해 데드락 방지
        List<Long> productIds = request
                .getItems().stream()
                .map(OrderItemRequest::getProductId)
                .sorted()
                .toList();

        // 상품 + 재고 일괄 조회 — N+1 방지를 위해 IN 쿼리로 한 번에 조회 후 Map으로 변환
        Map<Long, Product> productMap = productRepository
                .findAllByIdInWithStock(productIds)
                .stream()
                .collect(Collectors.toMap(Product::getId, p -> p));

        // 재고 차감 + 총 금액 계산
        int totalPrice = 0;
        for (OrderItemRequest itemReq : request.getItems()) {
            Product product = productMap.get(itemReq.getProductId());
            if (product == null) throw new CustomException(ErrorCode.PRODUCT_NOT_FOUND);
            product.getStock().decrease(itemReq.getQuantity());
            totalPrice += product.getPrice() * itemReq.getQuantity();
        }

        // Order 저장 — 이후 addItem으로 연결되는 OrderItem은 CascadeType.ALL로 함께 저장
        Order order = Order.builder()
                .memberId(memberId)
                .totalPrice(totalPrice)
                .build();
        orderRepository.save(order);

        // OrderItem 생성 — 주문 시점 가격(price)을 스냅샷으로 저장해 이후 가격 변동에 무관
        for (OrderItemRequest itemReq : request.getItems()) {
            Product product = productMap.get(itemReq.getProductId());
            order.addItem(OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(itemReq.getQuantity())
                    .price(product.getPrice())
                    .build());
        }

        return OrderResponse.from(order);
    }

    /**
     * 내 주문 목록 조회
     * @param memberId 조회 회원 ID
     * @return 주문 목록 (상품 상세 없음)
     */
    public List<OrderListResponse> getMyOrders(Long memberId) {
        return orderRepository.findByMemberIdOrderByCreatedAtDesc(memberId)
                .stream()
                .map(OrderListResponse::from)
                .toList();
    }

    /**
     * 주문 상세 조회
     * @param memberId 조회 회원 ID
     * @param orderId  조회할 주문 ID
     * @return 주문 상세 정보 (상품 목록 포함)
     */
    public OrderResponse getOrder(Long memberId, Long orderId) {
        // 주문 + OrderItem 한 번에 조회 — DISTINCT JOIN FETCH로 N+1 방지
        Order order = orderRepository
                .findByIdWithItems(orderId)
                .orElseThrow(() -> new CustomException(ErrorCode.ORDER_NOT_FOUND));

        // 타인의 주문에 접근하면 404 대신 403 — orderId 노출로 인한 열거 공격 방지
        if (!order.getMemberId().equals(memberId)) {
            throw new CustomException(ErrorCode.ORDER_ACCESS_DENIED);
        }

        return OrderResponse.from(order);
    }

    /**
     * 주문 취소
     * @param memberId 취소 요청 회원 ID
     * @param orderId  취소할 주문 ID
     */
    @Transactional
    public void cancel(Long memberId, Long orderId) {
        // 주문 + OrderItem 한 번에 조회
        Order order = orderRepository
                .findByIdWithItems(orderId)
                .orElseThrow(() -> new CustomException(ErrorCode.ORDER_NOT_FOUND));

        // 타인의 주문 접근 차단
        if (!order.getMemberId().equals(memberId)) {
            throw new CustomException(ErrorCode.ORDER_ACCESS_DENIED);
        }

        // PENDING이 아니면 예외 — PAID 취소는 결제 환불 처리 선행 필요
        order.cancel();

        // productId 오름차순 정렬 — 생성과 취소가 동일한 락 순서를 유지해 데드락 방지
        List<Long> productIds = order
                .getItems().stream()
                .map(item -> item.getProduct().getId())
                .sorted()
                .toList();

        // 재고 일괄 조회 — OrderItem별 개별 조회 시 N+1 발생하므로 IN 쿼리로 한 번에 처리
        Map<Long, Stock> stockMap = stockRepository.findByProductIdIn(productIds)
                .stream().collect(Collectors.toMap(s -> s.getProduct().getId(), s -> s));

        // 각 OrderItem 수량만큼 재고 복원
        order.getItems().forEach(item ->
                stockMap.get(item.getProduct().getId()).increase(item.getQuantity())
        );
    }
}
