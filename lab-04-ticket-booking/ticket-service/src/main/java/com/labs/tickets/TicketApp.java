package com.labs.tickets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.*;

@SpringBootApplication
@RestController
public class TicketApp {
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final boolean lockEnabled;

    public TicketApp(JdbcTemplate jdbc, StringRedisTemplate redis, @Value("${APP_LOCK_ENABLED:false}") boolean lockEnabled) {
        this.jdbc = jdbc; this.redis = redis; this.lockEnabled = lockEnabled;
    }

    public static void main(String[] args) { SpringApplication.run(TicketApp.class, args); }

    @PostMapping("/events/{id}/book")
    public ResponseEntity<Map<String, Object>> book(@PathVariable int id) throws Exception {
        if (!lockEnabled) return processBooking(id);

        String lockKey = "lock:event:" + id;
        String token = UUID.randomUUID().toString();
        long deadline = System.currentTimeMillis() + 3000;

        while (System.currentTimeMillis() < deadline) {
            Boolean ok = redis.opsForValue().setIfAbsent(lockKey, token, Duration.ofSeconds(3));
            if (Boolean.TRUE.equals(ok)) {
                try {
                    return processBooking(id);
                } finally {
                    String lua = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";
                    redis.execute(new DefaultRedisScript<>(lua, Long.class), List.of(lockKey), token);
                }
            }
            Thread.sleep(15);
        }
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("status", "LOCK_TIMEOUT"));
    }

    private ResponseEntity<Map<String, Object>> processBooking(int id) throws Exception {
        Integer available = jdbc.queryForObject("SELECT available_tickets FROM events WHERE id = ?", Integer.class, id);
        if (available == null || available <= 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("status", "SOLD_OUT"));
        }
        Thread.sleep(25); // Simula latência de validação/reserva entre leitura e escrita
        jdbc.update("UPDATE events SET available_tickets = ? WHERE id = ?", available - 1, id);
        return ResponseEntity.ok(Map.of("status", "BOOKED", "remaining", available - 1));
    }

    @GetMapping("/events/{id}")
    public Map<String, Object> status(@PathVariable int id) {
        return jdbc.queryForMap("SELECT * FROM events WHERE id = ?", id);
    }

    @PostMapping("/events/{id}/reset")
    public Map<String, Object> reset(@PathVariable int id) {
        jdbc.update("UPDATE events SET available_tickets = 10 WHERE id = ?", id);
        return Map.of("reset", true, "available_tickets", 10);
    }
}