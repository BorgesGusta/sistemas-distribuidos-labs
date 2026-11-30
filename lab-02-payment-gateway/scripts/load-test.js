import http from "k6/http";
import { check } from "k6";

export const options = {
  stages: [
    { duration: "5s", target: 30 },
    { duration: "15s", target: 60 },
    { duration: "5s", target: 0 },
  ],
};

export default function () {
  const payload = JSON.stringify({ amount: 45.0, userId: "user_123" });
  const res = http.post("http://localhost:8080/checkout", payload, {
    headers: { "Content-Type": "application/json" },
  });
  check(res, { "status 200": (r) => r.status === 200 });
}