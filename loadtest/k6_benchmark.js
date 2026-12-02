import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 50,
  duration: '15s',
};

export default function () {
  const res = http.get('http://host.docker.internal:8080/api/resource', {
    headers: {
      'X-Client-Id': `client-${__VU % 10}`,
      'X-Plan-Tier': 'pro',
    },
  });

  check(res, {
    'status is 200 or 429': (r) => r.status === 200 || r.status === 429,
    'has rate limit headers': (r) => r.headers['X-Ratelimit-Limit'] !== undefined,
  });
}