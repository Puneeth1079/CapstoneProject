import http from 'k6/http';
import { check, sleep } from 'k6';

// k6 Load Test Configuration for Progressive Canary Analysis
export const options = {
  stages: [
    { duration: '30s', target: 10 }, // Ramp-up to 10 virtual users
    { duration: '2m', target: 20 },  // Sustained load for metric sampling
    { duration: '30s', target: 0 },  // Ramp-down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'], // 95% of requests must complete below 500ms
    http_req_failed: ['rate<0.02'],   // HTTP error rate must be below 2% (>= 98% success)
  },
};

const BASE_URL = __ENV.TARGET_URL || 'http://localhost:8081';

export default function () {
  // 1. Browse product catalog
  const prodId = Math.floor(Math.random() * 4) + 1;
  const prodRes = http.get(`${BASE_URL}/api/products/${prodId}`);
  check(prodRes, {
    'product fetch status is 200': (r) => r.status === 200,
  });

  // 2. Query product inventory
  const invRes = http.get(`${BASE_URL}/api/inventory/${prodId}`);
  check(invRes, {
    'inventory fetch status is 200': (r) => r.status === 200,
  });

  // 3. Place business order (10% of user sessions)
  if (Math.random() < 0.10) {
    const custId = Math.floor(Math.random() * 3) + 1;
    const payload = JSON.stringify({
      customerId: custId,
      items: [{ productId: prodId, quantity: 1 }],
    });

    const params = {
      headers: { 'Content-Type': 'application/json' },
    };

    const orderRes = http.post(`${BASE_URL}/api/orders`, payload, params);
    check(orderRes, {
      'order placement status is 200': (r) => r.status === 200,
    });
  }

  sleep(1);
}
