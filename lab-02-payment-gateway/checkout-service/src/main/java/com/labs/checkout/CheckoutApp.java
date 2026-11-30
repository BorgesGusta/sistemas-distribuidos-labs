package com.labs.checkout;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.time.Duration;
import java.util.*;

@SpringBootApplication
@RestController
public class CheckoutApp {
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final CircuitBreaker cb;
    private final String antifraudUrl;
    private final boolean cbEnabled;

    public CheckoutApp(StringRedisTemplate redis, ObjectMapper mapper,
                       @Value("${ANTIFRAUD_URL}") String antifraudUrl,
                       @Value("${APP_CIRCUIT_BREAKER_ENABLED:false}") boolean cbEnabled) {
        this.redis = redis; this.mapper = mapper; this.antifraudUrl = antifraudUrl; this.cbEnabled = cbEnabled;
        CircuitBreakerConfig cfg = CircuitBreakerConfig.custom()
            .slidingWindowSize(10).minimumNumberOfCalls(5)
            .failureRateThreshold(50).waitDurationInOpenState(Duration.ofSeconds(10)).build();
        this.cb = CircuitBreakerRegistry.of(cfg).circuitBreaker("antifraud");
    }

    public static void main(String[] args) { SpringApplication.run(CheckoutApp.class, args); }

    @PostMapping("/checkout")
    public Map<String, Object> pay(@RequestHeader(value = "Idempotency-Key", required = false) String idemKey,
                                   @RequestBody Map<String, Object> body) throws Exception {
        if (idemKey != null && !idemKey.isBlank()) {
            String saved = redis.opsForValue().get("idem:" + idemKey);
            if (saved != null) {
                Map<String, Object> cached = mapper.readValue(saved, Map.class);
                cached.put("idempotentReplay", true);
                return cached;
            }
        }

        double amount = Double.parseDouble(body.getOrDefault("amount", "50").toString());
        Map<String, Object> result = cbEnabled ? callWithProtection(amount) : callDirect(amount);

        if (idemKey != null && !idemKey.isBlank()) {
            redis.opsForValue().set("idem:" + idemKey, mapper.writeValueAsString(result), Duration.ofMinutes(10));
        }
        return result;
    }

    private Map<String, Object> callDirect(double amount) {
        RestTemplate rt = buildClient(10000);
        Map res = rt.postForObject(antifraudUrl + "/analyze", Map.of("amount", amount), Map.class);
        return new HashMap<>(Map.of("txId", UUID.randomUUID().toString(), "status", (Boolean) res.get("approved") ? "APPROVED" : "DECLINED", "mode", "DIRECT"));
    }

    private Map<String, Object> callWithProtection(double amount) {
        try {
            return cb.executeSupplier(() -> {
                RestTemplate rt = buildClient(400);
                Map res = rt.postForObject(antifraudUrl + "/analyze", Map.of("amount", amount), Map.class);
                return new HashMap<>(Map.of("txId", UUID.randomUUID().toString(), "status", (Boolean) res.get("approved") ? "APPROVED" : "DECLINED", "mode", "PROTECTED_OK"));
            });
        } catch (Exception e) {
            boolean fallbackApproved = amount <= 100.0;
            return new HashMap<>(Map.of("txId", UUID.randomUUID().toString(), "status", fallbackApproved ? "APPROVED_FALLBACK" : "DECLINED_FALLBACK", "mode", "CIRCUIT_" + cb.getState()));
        }
    }

    private RestTemplate buildClient(int timeoutMs) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(timeoutMs); f.setReadTimeout(timeoutMs);
        return new RestTemplate(f);
    }
}