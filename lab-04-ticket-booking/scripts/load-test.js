import http from "k6/http";
import { Counter } from "k6/metrics";

const booked = new Counter("tickets_booked");
const soldOut = new Counter("tickets_sold_out");

export const options = {
  scenarios: {
    flash_sale: {
      executor: "shared-iterations",
      vus: 100,
      iterations: 200,
      maxDuration: "15s",
    },
  },
};

export default function () {
  const res = http.post("http://localhost:8080/events/1/book");
  if (res.status === 200) booked.add(1);
  if (res.status === 409) soldOut.add(1);
}