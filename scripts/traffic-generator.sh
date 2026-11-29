#!/bin/bash
# ==============================================================================
# CloudCart Synthetic User Traffic Generator for Linux / Bash / CI
# ==============================================================================

BASE_URL="${1:-http://localhost:8081}"
DURATION="${2:-300}" # seconds

echo "=========================================================="
echo " CloudCart Synthetic User Traffic Generator"
echo " Target: $BASE_URL | Duration: ${DURATION}s"
echo "=========================================================="

END_TIME=$((SECONDS + DURATION))
SUCCESS=0
FAILED=0

while [ $SECONDS -lt $END_TIME ]; do
  RAND=$((RANDOM % 100))
  PROD_ID=$(( (RANDOM % 4) + 1 ))
  CUST_ID=$(( (RANDOM % 3) + 1 ))

  if [ $RAND -lt 50 ]; then
    # Product browsing
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/products/$PROD_ID")
  elif [ $RAND -lt 75 ]; then
    # Inventory check
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/inventory/$PROD_ID")
  elif [ $RAND -lt 85 ]; then
    # Customer lookup
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/customers/$CUST_ID")
  else
    # Order creation
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE_URL/api/orders" \
      -H "Content-Type: application/json" \
      -d "{\"customerId\":$CUST_ID,\"items\":[{\"productId\":$PROD_ID,\"quantity\":1}]}")
  fi

  if [ "$HTTP_CODE" -ge 200 ] && [ "$HTTP_CODE" -lt 400 ]; then
    ((SUCCESS++))
    echo "[HTTP $HTTP_CODE] Request OK"
  else
    ((FAILED++))
    echo "[HTTP $HTTP_CODE] Request Failed"
  fi

  sleep 1
done

echo "Traffic generation finished. Success: $SUCCESS, Failed: $FAILED"
