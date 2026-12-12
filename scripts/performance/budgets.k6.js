import http from 'k6/http';
import { check } from 'k6';

if (!__ENV.API_TOKEN) {
  throw new Error('Missing API_TOKEN; use the PowerShell benchmark runner.');
}

export const options = {
  scenarios: {
    authenticated_budgets: {
      executor: 'constant-arrival-rate',
      rate: 200,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 80,
      maxVUs: 240,
      gracefulStop: '5s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{endpoint:budgets}': ['p(95)<300'],
    checks: ['rate>0.99'],
    dropped_iterations: ['count==0'],
  },
};

export default function () {
  const baseUrl = __ENV.BASE_URL || 'http://host.docker.internal:8080';
  const response = http.get(`${baseUrl}/api/v1/budgets?page=0&size=10`, {
    headers: { Authorization: `Bearer ${__ENV.API_TOKEN}` },
    tags: { endpoint: 'budgets' },
    timeout: '5s',
  });
  check(response, { 'GET /budgets returned HTTP 200': (r) => r.status === 200 });
}
