#!/bin/bash
# 재고 동시성 전략 4가지를 순차 실행하고 결과를 출력하는 벤치마크 스크립트
#
# 사용법:
#   chmod +x k6/run-benchmark.sh
#   PRODUCT_ID=1 ./k6/run-benchmark.sh
#
# 사전 조건:
#   - k6 설치 (brew install k6)
#   - 서버 + Docker Compose 실행 중
#   - PRODUCT_ID에 해당하는 상품 등록 완료

set -e

PRODUCT_ID=${PRODUCT_ID:-1}
SCRIPT="k6/stock-benchmark.js"
RESULTS_DIR="k6/results"

mkdir -p "$RESULTS_DIR"

STRATEGIES=("true-no-lock" "no-lock" "optimistic" "pessimistic" "redisson")

echo "======================================"
echo " 재고 동시성 벤치마크 시작"
echo " PRODUCT_ID: $PRODUCT_ID"
echo " 전략: ${STRATEGIES[*]}"
echo "======================================"
echo ""

for STRATEGY in "${STRATEGIES[@]}"; do
  echo "--------------------------------------"
  echo " 전략: $STRATEGY"
  echo "--------------------------------------"

  k6 run \
    -e PRODUCT_ID="$PRODUCT_ID" \
    -e STRATEGY="$STRATEGY" \
    --summary-export="$RESULTS_DIR/${STRATEGY}.json" \
    "$SCRIPT"

  echo ""
done

echo "======================================"
echo " 벤치마크 완료"
echo " 결과 파일: $RESULTS_DIR/"
echo "======================================"

# 성공률 요약 출력
echo ""
echo "[성공률 요약]"
for STRATEGY in "${STRATEGIES[@]}"; do
  RESULT_FILE="$RESULTS_DIR/${STRATEGY}.json"
  if [ -f "$RESULT_FILE" ]; then
    python3 -c "
import json
with open('$RESULT_FILE') as f:
    d = json.load(f)

status_check = d.get('root_group', {}).get('checks', {}).get('status 200', {})
passes = status_check.get('passes', 0)
fails  = status_check.get('fails', 0)
total  = passes + fails
rate   = passes / total if total > 0 else 0

rd  = d.get('metrics', {}).get('http_req_duration', {})
p95 = rd.get('p(95)', 'N/A')
avg = rd.get('avg', 'N/A')

p95_str = f'{p95:.0f}ms' if isinstance(p95, (int, float)) else p95
avg_str = f'{avg:.0f}ms' if isinstance(avg, (int, float)) else avg

print(f'  $STRATEGY: 성공률={rate:.1%} ({passes}/{total})  avg={avg_str}  p95={p95_str}')
" 2>/dev/null || echo "  $STRATEGY: 파싱 불가"
  fi
done
