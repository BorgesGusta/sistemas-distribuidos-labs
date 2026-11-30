import http from "k6/http";
import { check } from "k6";

export const options = {
  stages: [
    { duration: "5s", target: 50 },
    { duration: "15s", target: 150 },
    { duration: "5s", target: 0 },
  ],
};

export default function () {
  const id = Math.floor(Math.random() * 5) + 1;
  const res = http.post(`http://localhost:8080/clicks/${id}`);
  check(res, { "status ok": (r) => r.status === 200 || r.status === 202 });
}