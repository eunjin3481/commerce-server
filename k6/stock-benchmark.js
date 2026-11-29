/**
 * 재고 동시성 전략 비교 부하 테스트
 *
 * 사용법:
 *   k6 run -e PRODUCT_ID=1 -e STRATEGY=no-lock     k6/stock-benchmark.js
 *   k6 run -e PRODUCT_ID=1 -e STRATEGY=optimistic  k6/stock-benchmark.js
 *   k6 run -e PRODUCT_ID=1 -e STRATEGY=pessimistic k6/stock-benchmark.js
 *   k6 run -e PRODUCT_ID=1 -e STRATEGY=redisson    k6/stock-benchmark.js
 *
 * 사전 조건:
 *   - 서버 실행 중 (http://localhost:8080)
 *   - Docker Compose MySQL + Redis 실행 중
 *   - 테스트할 상품 ID 확보 (product.html 또는 Swagger로 등록)
 */

import http from 'k6/http';
import { check } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const BASE_URL = 'http://localhost:8080';
const PRODUCT_ID = __ENV.PRODUCT_ID || '1';
const STRATEGY   = __ENV.STRATEGY   || 'no-lock';

// 테스트 설정: VU 100명이 1개씩 총 100번 차감 → 초기 재고 100이면 최종 재고 0이 정답
// STRATEGY 목록: true-no-lock | no-lock | optimistic | pessimistic | redisson
const INITIAL_STOCK = 100;
const DECREASE_QTY  = 1;

const successRate = new Rate('success_rate');
const reqDuration = new Trend('req_duration', true);

export const options = {
  scenarios: {
    concurrent_decrease: {
      executor: 'shared-iterations',
      vus: 100,
      iterations: 100,
      maxDuration: '60s',
    },
  },
  thresholds: {
    // 성공률 100% 기준 — 락 없음은 실패 가능
    'success_rate': [],
    'http_req_duration': ['p(95)<5000'],
  },
};

/** 각 테스트 실행 전 재고를 INITIAL_STOCK으로 초기화 */
export function setup() {
  const res = http.post(
    `${BASE_URL}/api/test/stock/${PRODUCT_ID}/reset?quantity=${INITIAL_STOCK}`
  );

  const ok = check(res, {
    '재고 초기화 성공 (200)': (r) => r.status === 200,
  });

  if (!ok) {
    console.error(`재고 초기화 실패: ${res.status} ${res.body}`);
  } else {
    console.log(`[${STRATEGY}] 재고 ${INITIAL_STOCK}개로 초기화 완료`);
  }
}

/** 메인 테스트: 전략별 재고 차감 엔드포인트 호출 */
export default function () {
  const url = `${BASE_URL}/api/test/stock/${PRODUCT_ID}/decrease/${STRATEGY}?quantity=${DECREASE_QTY}`;

  const start = Date.now();
  const res = http.post(url);
  reqDuration.add(Date.now() - start);

  const success = check(res, {
    'status 200': (r) => r.status === 200,
  });

  successRate.add(success);
}

/** 테스트 종료 후 최종 재고 확인 */
export function teardown() {
  const res = http.get(`${BASE_URL}/api/products/${PRODUCT_ID}`);

  if (res.status !== 200) {
    console.error(`최종 재고 조회 실패: ${res.status}`);
    return;
  }

  const finalStock = res.json('data.quantity');
  const isCorrect  = finalStock === 0;

  console.log('');
  console.log(`===== [${STRATEGY}] 결과 =====`);
  console.log(`최종 재고: ${finalStock} (예상: 0)`);
  console.log(`데이터 정합성: ${isCorrect ? '✓ 정상' : `✗ 불일치 — 오버셀 또는 누락 (차이: ${finalStock})`}`);
  console.log('================================');
}
