import http from 'k6/http';
import { check } from 'k6';
export const options = {
  stages: [
    { duration: '5s', target: 50 },
    { duration: '20s', target: 150 },
    { duration: '5s', target: 0 },
  ],
};
const categories = ['tech', 'gaming', 'finance', 'fashion', 'sports'];
export default function () {
  const category = categories[Math.floor(Math.random() * categories.length)];
  const res = http.get(`http://localhost:8080/ads?category=${category}`);
  check(res, { 'status 200': (r) => r.status === 200 });
}
